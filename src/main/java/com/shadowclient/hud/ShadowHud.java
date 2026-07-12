package com.shadowclient.hud;

import com.shadowclient.module.ModuleManager;
import com.shadowclient.runtime.ShadowRuntime;
import com.shadowclient.screen.ShadowHudEditorScreen;
import com.shadowclient.setting.ModuleSettings;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Independent, movable HUD elements backed by HudLayoutManager. */
public final class ShadowHud {
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");
    private static int cachedPing = -1;
    private static long nextPingRefresh;

    private ShadowHud() { }

    public static void init() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden
                || client.currentScreen instanceof ShadowHudEditorScreen) return;

        renderTextModules(context, client);
        if (ModuleManager.enabled("keystrokes")) renderKeystrokes(context, client);
        if (ModuleManager.enabled("armor")) renderArmor(context, client);
        if (ModuleManager.enabled("potions")) renderPotions(context, client);
        if (ModuleManager.enabled("crosshair")) renderCrosshair(context, client);
        if (ModuleManager.enabled("target_info")) renderTargetInfo(context, client);
    }

    private static void renderTextModules(DrawContext context, MinecraftClient client) {
        updatePing(client);
        for (String id : List.of(
                "fps", "ping", "cps", "reach", "combo", "coordinates", "clock",
                "direction", "speed", "memory", "server_info", "player_count",
                "stopwatch", "item_durability", "health", "hunger", "held_item",
                "chunk", "day_counter")) {
            if (!ModuleManager.enabled(id)) continue;
            String text = liveText(id, client);
            if (text != null && !text.isBlank()) drawTextElement(context, id, text, client);
        }
    }

    private static String liveText(String id, MinecraftClient client) {
        return switch (id) {
            case "fps" -> "FPS  " + client.getCurrentFps();
            case "ping" -> "PING  " + (cachedPing < 0 ? "--" : cachedPing + "ms");
            case "cps" -> "CPS  " + ShadowRuntime.leftCps() + " | " + ShadowRuntime.rightCps();
            case "reach" -> {
                double reach = ShadowRuntime.lastReach();
                yield reach < 0 ? "REACH  --" : String.format(Locale.ROOT, "REACH  %.2fb", reach);
            }
            case "combo" -> "COMBO  " + ShadowRuntime.combo();
            case "coordinates" -> String.format(Locale.ROOT, "XYZ  %.0f %.0f %.0f",
                    client.player.getX(), client.player.getY(), client.player.getZ());
            case "clock" -> LocalTime.now().format(CLOCK_FORMAT);
            case "direction" -> {
                float yaw = MathHelper.wrapDegrees(client.player.getYaw());
                String direction = client.player.getHorizontalFacing().asString().toUpperCase(Locale.ROOT);
                yield String.format(Locale.ROOT, "%s  %.0f°", direction, yaw);
            }
            case "speed" -> {
                Vec3d velocity = client.player.getVelocity();
                double blocksPerSecond = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
                yield String.format(Locale.ROOT, "SPEED  %.2f b/s", blocksPerSecond);
            }
            case "memory" -> {
                Runtime runtime = Runtime.getRuntime();
                long used = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576L;
                long max = runtime.maxMemory() / 1_048_576L;
                yield "MEM  " + used + " / " + max + " MB";
            }
            case "server_info" -> {
                String server = "Singleplayer";
                if (!client.isInSingleplayer() && client.getCurrentServerEntry() != null) {
                    server = client.getCurrentServerEntry().address;
                }
                yield "SERVER  " + server;
            }
            case "player_count" -> {
                int players = client.getNetworkHandler() == null ? 1 : client.getNetworkHandler().getPlayerList().size();
                yield "PLAYERS  " + players;
            }
            case "stopwatch" -> "SESSION  " + formatClock(ShadowRuntime.sessionSeconds());
            case "item_durability" -> {
                ItemStack held = client.player.getMainHandStack();
                if (held.isEmpty() || !held.isDamageable()) yield "DURABILITY  N/A";
                yield "DURABILITY  " + (held.getMaxDamage() - held.getDamage()) + " / " + held.getMaxDamage();
            }
            case "health" -> String.format(Locale.ROOT, "HEALTH  %.1f / %.1f",
                    client.player.getHealth(), client.player.getMaxHealth());
            case "hunger" -> "HUNGER  " + client.player.getHungerManager().getFoodLevel() + " / 20";
            case "held_item" -> {
                ItemStack held = client.player.getMainHandStack();
                yield "ITEM  " + (held.isEmpty() ? "Empty" : held.getName().getString());
            }
            case "chunk" -> "CHUNK  " + Math.floorDiv(client.player.getBlockX(), 16)
                    + "  " + Math.floorDiv(client.player.getBlockZ(), 16);
            case "day_counter" -> "DAY  " + (Math.floorDiv(client.world.getTimeOfDay(), 24000L) + 1L);
            default -> null;
        };
    }

    private static void drawTextElement(DrawContext context, String id, String text, MinecraftClient client) {
        float scale = ModuleSettings.hudScale(id);
        int baseW = client.textRenderer.getWidth(text) + 10;
        int baseH = 14;
        int scaledW = Math.max(1, Math.round(baseW * scale));
        int scaledH = Math.max(1, Math.round(baseH * scale));
        int x = HudLayoutManager.x(id, context.getScaledWindowWidth(), scaledW);
        int y = HudLayoutManager.y(id, context.getScaledWindowHeight(), scaledH);

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
        if (ModuleSettings.hudBackground(id)) {
            context.fill(0, 0, baseW, baseH, 0xB0101114);
            context.fill(0, 0, 2, baseH, 0xFF8E8F96);
        }
        context.drawText(client.textRenderer, text, 6, 3, 0xFFF0F0F0, ModuleSettings.hudShadow(id));
        context.getMatrices().popMatrix();
    }

    private static void renderKeystrokes(DrawContext context, MinecraftClient client) {
        String id = "keystrokes";
        float scale = ModuleSettings.hudScale(id);
        int baseW = 72;
        int baseH = 91;
        int x = HudLayoutManager.x(id, context.getScaledWindowWidth(), Math.round(baseW * scale));
        int y = HudLayoutManager.y(id, context.getScaledWindowHeight(), Math.round(baseH * scale));

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
        int key = 22;
        int gap = 3;
        drawKey(context, "W", key + gap, 0, key, key, client.options.forwardKey.isPressed());
        drawKey(context, "A", 0, key + gap, key, key, client.options.leftKey.isPressed());
        drawKey(context, "S", key + gap, key + gap, key, key, client.options.backKey.isPressed());
        drawKey(context, "D", (key + gap) * 2, key + gap, key, key, client.options.rightKey.isPressed());
        drawKey(context, "SPACE", 0, (key + gap) * 2, key * 3 + gap * 2, 16, client.options.jumpKey.isPressed());
        drawKey(context, "L " + ShadowRuntime.leftCps(), 0, (key + gap) * 2 + 19, 34, 16, client.options.attackKey.isPressed());
        drawKey(context, "R " + ShadowRuntime.rightCps(), 37, (key + gap) * 2 + 19, 34, 16, client.options.useKey.isPressed());
        context.getMatrices().popMatrix();
    }

    private static void drawKey(DrawContext context, String label, int x, int y, int w, int h, boolean pressed) {
        MinecraftClient client = MinecraftClient.getInstance();
        int background = pressed ? 0xDDE6E7EA : 0xB015171B;
        int foreground = pressed ? 0xFF16181D : 0xFFE6E7EA;
        context.fill(x, y, x + w, y + h, background);
        context.drawStrokedRectangle(x, y, w, h, pressed ? 0xFFF2F2F2 : 0xFF55575E);
        int tx = x + (w - client.textRenderer.getWidth(label)) / 2;
        int ty = y + (h - 8) / 2;
        context.drawText(client.textRenderer, label, tx, ty, foreground, ModuleSettings.hudShadow("keystrokes"));
    }

    private static void renderArmor(DrawContext context, MinecraftClient client) {
        String id = "armor";
        float scale = ModuleSettings.hudScale(id);
        int baseW = 80;
        int baseH = 30;
        int x = HudLayoutManager.x(id, context.getScaledWindowWidth(), Math.round(baseW * scale));
        int y = HudLayoutManager.y(id, context.getScaledWindowHeight(), Math.round(baseH * scale));
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
        if (ModuleSettings.hudBackground(id)) context.fill(0, 0, baseW, baseH, 0xA8101114);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = client.player.getEquippedStack(slots[i]);
            int itemX = 3 + i * 19;
            if (!stack.isEmpty()) {
                context.drawItem(stack, itemX, 3, 0);
                context.drawStackOverlay(client.textRenderer, stack, itemX, 3);
                if (stack.isDamageable()) {
                    int left = Math.max(0, stack.getMaxDamage() - stack.getDamage());
                    int pct = stack.getMaxDamage() <= 0 ? 0 : Math.round(left * 100.0F / stack.getMaxDamage());
                    String text = Integer.toString(pct);
                    context.drawText(client.textRenderer, text,
                            itemX + 8 - client.textRenderer.getWidth(text) / 2, 20,
                            0xFFE8E8E8, ModuleSettings.hudShadow(id));
                }
            }
        }
        context.getMatrices().popMatrix();
    }

    private static void renderPotions(DrawContext context, MinecraftClient client) {
        String id = "potions";
        List<String> lines = new ArrayList<>();
        int maxW = 60;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            String name = Text.translatable(effect.getTranslationKey()).getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            String duration = effect.isInfinite() ? "∞" : formatClock(Math.max(0, effect.getDuration() / 20L));
            String line = name + "  " + duration;
            lines.add(line);
            maxW = Math.max(maxW, client.textRenderer.getWidth(line) + 10);
        }
        if (lines.isEmpty()) return;

        float scale = ModuleSettings.hudScale(id);
        int baseH = lines.size() * 17 - 3;
        int x = HudLayoutManager.x(id, context.getScaledWindowWidth(), Math.round(maxW * scale));
        int y = HudLayoutManager.y(id, context.getScaledWindowHeight(), Math.round(baseH * scale));

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
        int lineY = 0;
        for (String line : lines) {
            if (ModuleSettings.hudBackground(id)) context.fill(0, lineY, maxW, lineY + 14, 0xB0101114);
            context.fill(maxW - 2, lineY, maxW, lineY + 14, 0xFF8E8F96);
            context.drawText(client.textRenderer, line, 5, lineY + 3, 0xFFF0F0F0, ModuleSettings.hudShadow(id));
            lineY += 17;
        }
        context.getMatrices().popMatrix();
    }

    private static void renderCrosshair(DrawContext context, MinecraftClient client) {
        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;
        int color = 0xFFE7E7EA;
        context.fill(centerX - 6, centerY, centerX - 2, centerY + 1, color);
        context.fill(centerX + 3, centerY, centerX + 7, centerY + 1, color);
        context.fill(centerX, centerY - 6, centerX + 1, centerY - 2, color);
        context.fill(centerX, centerY + 3, centerX + 1, centerY + 7, color);
    }

    private static void renderTargetInfo(DrawContext context, MinecraftClient client) {
        double reach = ShadowRuntime.lastReach();
        if (reach < 0.0) return;
        String id = "target_info";
        String line = String.format(Locale.ROOT, "%s  %.2fb", ShadowRuntime.lastTargetName(), reach);
        float scale = ModuleSettings.hudScale(id);
        int baseW = client.textRenderer.getWidth(line) + 18;
        int baseH = 18;
        int x = HudLayoutManager.x(id, context.getScaledWindowWidth(), Math.round(baseW * scale));
        int y = HudLayoutManager.y(id, context.getScaledWindowHeight(), Math.round(baseH * scale));

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
        if (ModuleSettings.hudBackground(id)) context.fill(0, 0, baseW, baseH, 0xC5101114);
        context.drawStrokedRectangle(0, 0, baseW, baseH, 0xFF5A5C63);
        context.drawCenteredTextWithShadow(client.textRenderer, line, baseW / 2, 5, 0xFFF2F2F2);
        context.getMatrices().popMatrix();
    }

    public static String previewText(String id) {
        return switch (id) {
            case "fps" -> "FPS  144";
            case "ping" -> "PING  42ms";
            case "coordinates" -> "XYZ  128 64 -32";
            case "clock" -> "08:42 PM";
            case "cps" -> "CPS  8 | 5";
            case "keystrokes" -> "WASD + CPS";
            case "armor" -> "Armor Status";
            case "potions" -> "Speed II  01:24";
            case "direction" -> "NORTH  0°";
            case "speed" -> "SPEED  5.61 b/s";
            case "memory" -> "MEM  912 / 2048 MB";
            case "server_info" -> "SERVER  play.example.net";
            case "player_count" -> "PLAYERS  24";
            case "stopwatch" -> "SESSION  12:34";
            case "item_durability" -> "DURABILITY  1420 / 1561";
            case "health" -> "HEALTH  20.0 / 20.0";
            case "hunger" -> "HUNGER  20 / 20";
            case "held_item" -> "ITEM  Diamond Sword";
            case "chunk" -> "CHUNK  8  -2";
            case "day_counter" -> "DAY  12";
            case "target_info" -> "Target  2.84b";
            case "reach" -> "REACH  2.84b";
            case "combo" -> "COMBO  4";
            default -> id.toUpperCase(Locale.ROOT);
        };
    }

    public static int previewBaseWidth(String id, TextRenderer renderer) {
        return switch (id) {
            case "keystrokes" -> 72;
            case "armor" -> 80;
            case "potions" -> 120;
            case "target_info" -> renderer.getWidth(previewText(id)) + 18;
            default -> renderer.getWidth(previewText(id)) + 10;
        };
    }

    public static int previewBaseHeight(String id) {
        return switch (id) {
            case "keystrokes" -> 91;
            case "armor" -> 30;
            case "potions" -> 31;
            case "target_info" -> 18;
            default -> 14;
        };
    }

    private static String formatClock(long seconds) {
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long secs = seconds % 60L;
        return hours > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
                : String.format(Locale.ROOT, "%02d:%02d", minutes, secs);
    }

    private static void updatePing(MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (now < nextPingRefresh) return;
        nextPingRefresh = now + 2000L;

        cachedPing = -1;
        if (client.getNetworkHandler() == null || client.player == null) return;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        if (entry != null) cachedPing = entry.getLatency();
    }
}
