package com.shadowclient.discord;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.shadowclient.ShadowClient;
import com.shadowclient.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Minimal Discord IPC client for Windows. It does not send account data,
 * server IPs or chat. A Discord application ID must be placed in
 * config/shadowclient-discord.txt before the module can connect.
 */
public final class DiscordPresence {
    private static final Gson GSON = new Gson();
    private static final Path APP_ID_FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadowclient-discord.txt");
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);
    private static final long START_EPOCH = Instant.now().getEpochSecond();

    private static volatile String details = "In Menus";
    private static volatile String state = "Shadow Client " + ShadowClient.VERSION;
    private static volatile boolean updateRequested;
    private static volatile boolean desiredEnabled;
    private static volatile String appId;
    private static Thread worker;

    private DiscordPresence() {}

    public static void init() {
        ensureConfigFile();
        appId = readApplicationId();
    }

    public static void tick(MinecraftClient client) {
        desiredEnabled = ModuleManager.enabled("discord_rpc");
        if (!desiredEnabled) {
            stop();
            return;
        }

        if (appId == null || appId.isBlank()) {
            appId = readApplicationId();
            if (appId == null || appId.isBlank()) return;
        }

        String newDetails;
        String newState;
        if (client.world == null) {
            newDetails = "In Menus";
            newState = "Minecraft 1.21.11";
        } else if (client.isInSingleplayer()) {
            newDetails = "Playing Singleplayer";
            newState = "Shadow Client " + ShadowClient.VERSION;
        } else {
            newDetails = "Playing Multiplayer";
            newState = "Server address hidden";
        }

        if (!newDetails.equals(details) || !newState.equals(state)) {
            details = newDetails;
            state = newState;
            updateRequested = true;
        }

        startWorker();
    }

    public static boolean configured() {
        return appId != null && !appId.isBlank();
    }

    private static void startWorker() {
        if (RUNNING.getAndSet(true)) return;
        worker = new Thread(DiscordPresence::runLoop, "Shadow-Discord-RPC");
        worker.setDaemon(true);
        worker.start();
    }

    private static void runLoop() {
        while (RUNNING.get()) {
            if (!isWindows()) {
                RUNNING.set(false);
                return;
            }

            try (RandomAccessFile pipe = openPipe()) {
                sendHandshake(pipe);
                readFrame(pipe); // READY or error response
                sendActivity(pipe);
                updateRequested = false;

                while (RUNNING.get() && desiredEnabled) {
                    if (updateRequested) {
                        sendActivity(pipe);
                        updateRequested = false;
                    }
                    sleep(1500L);
                }
            } catch (Exception ignored) {
                sleep(8000L);
            }
        }
    }

    private static RandomAccessFile openPipe() throws IOException {
        IOException last = null;
        for (int i = 0; i < 10; i++) {
            try {
                return new RandomAccessFile("\\\\?\\pipe\\discord-ipc-" + i, "rw");
            } catch (IOException exception) {
                last = exception;
            }
        }
        throw last == null ? new IOException("Discord IPC pipe not found") : last;
    }

    private static void sendHandshake(RandomAccessFile pipe) throws IOException {
        JsonObject payload = new JsonObject();
        payload.addProperty("v", 1);
        payload.addProperty("client_id", appId);
        writeFrame(pipe, 0, payload.toString());
    }

    private static void sendActivity(RandomAccessFile pipe) throws IOException {
        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", START_EPOCH);

        JsonObject activity = new JsonObject();
        activity.addProperty("details", details);
        activity.addProperty("state", state);
        activity.add("timestamps", timestamps);

        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);

        JsonObject payload = new JsonObject();
        payload.addProperty("cmd", "SET_ACTIVITY");
        payload.add("args", args);
        payload.addProperty("nonce", UUID.randomUUID().toString());

        writeFrame(pipe, 1, GSON.toJson(payload));
    }

    private static void writeFrame(RandomAccessFile pipe, int opcode, String json) throws IOException {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(opcode);
        header.putInt(data.length);
        pipe.write(header.array());
        pipe.write(data);
    }

    private static String readFrame(RandomAccessFile pipe) throws IOException {
        byte[] headerBytes = new byte[8];
        try {
            pipe.readFully(headerBytes);
        } catch (EOFException exception) {
            throw new IOException("Discord closed the IPC pipe", exception);
        }
        ByteBuffer header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN);
        header.getInt();
        int length = header.getInt();
        if (length < 0 || length > 1_048_576) throw new IOException("Invalid Discord frame length");
        byte[] payload = new byte[length];
        pipe.readFully(payload);
        return new String(payload, StandardCharsets.UTF_8);
    }

    private static void ensureConfigFile() {
        if (Files.exists(APP_ID_FILE)) return;
        try {
            Files.createDirectories(APP_ID_FILE.getParent());
            Files.writeString(APP_ID_FILE,
                    "# Paste the numeric Application ID from the Discord Developer Portal below.\n"
                            + "PASTE_DISCORD_APPLICATION_ID_HERE\n",
                    StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static String readApplicationId() {
        try {
            for (String line : Files.readAllLines(APP_ID_FILE, StandardCharsets.UTF_8)) {
                String value = line.trim();
                if (value.matches("[0-9]{15,22}")) return value;
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    public static void stop() {
        desiredEnabled = false;
        RUNNING.set(false);
        Thread thread = worker;
        if (thread != null) thread.interrupt();
        worker = null;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
