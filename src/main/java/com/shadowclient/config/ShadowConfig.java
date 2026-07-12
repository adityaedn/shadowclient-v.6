package com.shadowclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.shadowclient.hud.HudLayoutManager;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;
import com.shadowclient.setting.ModuleSettings;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ShadowConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("shadowclient.json");

    private ShadowConfig() { }

    public static synchronized void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }

        try {
            JsonObject root = GSON.fromJson(Files.readString(CONFIG_PATH, StandardCharsets.UTF_8), JsonObject.class);
            if (root == null) return;

            if (root.has("modules") && root.get("modules").isJsonObject()) {
                JsonObject modules = root.getAsJsonObject("modules");
                for (ShadowModule module : ModuleManager.modules()) {
                    if (modules.has(module.id()) && modules.get(module.id()).isJsonPrimitive()) {
                        module.setEnabled(modules.get(module.id()).getAsBoolean());
                    }
                }
            }

            if (root.has("settings") && root.get("settings").isJsonObject()) {
                ModuleSettings.loadJson(root.getAsJsonObject("settings"));
            }
            if (root.has("hudLayout") && root.get("hudLayout").isJsonObject()) {
                HudLayoutManager.loadJson(root.getAsJsonObject("hudLayout"));
            }
        } catch (Exception ignored) {
            // Keep defaults when a config is malformed instead of crashing Minecraft.
        }
    }

    public static synchronized void save() {
        JsonObject modules = new JsonObject();
        for (ShadowModule module : ModuleManager.modules()) {
            modules.addProperty(module.id(), module.enabled());
        }

        JsonObject root = new JsonObject();
        root.addProperty("version", 2);
        root.add("modules", modules);
        root.add("settings", ModuleSettings.toJson());
        root.add("hudLayout", HudLayoutManager.toJson());

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Config failure must never take down the game.
        }
    }
}
