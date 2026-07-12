package com.shadowclient.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.shadowclient.module.ModuleCategory;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stores normalized, resolution-independent HUD positions. */
public final class HudLayoutManager {
    private static final Map<String, Position> POSITIONS = new HashMap<>();

    private HudLayoutManager() { }

    public static List<ShadowModule> hudModules() {
        List<ShadowModule> result = new ArrayList<>();
        for (ShadowModule module : ModuleManager.modules()) {
            if (!module.implemented()) continue;
            if (module.category() == ModuleCategory.HUD
                    || module.id().equals("reach")
                    || module.id().equals("combo")) {
                result.add(module);
            }
        }
        return result;
    }

    public static boolean isHudModule(String id) {
        ShadowModule module = ModuleManager.get(id);
        return module != null && module.implemented()
                && (module.category() == ModuleCategory.HUD
                || id.equals("reach") || id.equals("combo"));
    }

    public static int x(String id, int screenW, int elementW) {
        Position position = get(id);
        return clamp(Math.round(position.x * Math.max(0, screenW - elementW)), 0, Math.max(0, screenW - elementW));
    }

    public static int y(String id, int screenH, int elementH) {
        Position position = get(id);
        return clamp(Math.round(position.y * Math.max(0, screenH - elementH)), 0, Math.max(0, screenH - elementH));
    }

    public static void setPixels(String id, int x, int y, int screenW, int screenH, int elementW, int elementH) {
        int maxX = Math.max(1, screenW - elementW);
        int maxY = Math.max(1, screenH - elementH);
        Position position = get(id);
        position.x = clamp01(x / (float) maxX);
        position.y = clamp01(y / (float) maxY);
    }

    public static void reset(String id) {
        POSITIONS.put(id, defaultPosition(id));
    }

    public static void resetAll() {
        POSITIONS.clear();
        for (ShadowModule module : hudModules()) {
            POSITIONS.put(module.id(), defaultPosition(module.id()));
        }
    }

    public static JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (ShadowModule module : hudModules()) {
            Position position = get(module.id());
            JsonObject json = new JsonObject();
            json.addProperty("x", position.x);
            json.addProperty("y", position.y);
            root.add(module.id(), json);
        }
        return root;
    }

    public static void loadJson(JsonObject root) {
        if (root == null) return;
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            JsonObject json = entry.getValue().getAsJsonObject();
            try {
                float x = json.has("x") ? json.get("x").getAsFloat() : defaultPosition(entry.getKey()).x;
                float y = json.has("y") ? json.get("y").getAsFloat() : defaultPosition(entry.getKey()).y;
                POSITIONS.put(entry.getKey(), new Position(clamp01(x), clamp01(y)));
            } catch (RuntimeException ignored) {
                // Ignore only the damaged element and keep its default position.
            }
        }
    }

    private static Position get(String id) {
        return POSITIONS.computeIfAbsent(id, HudLayoutManager::defaultPosition);
    }

    private static Position defaultPosition(String id) {
        return switch (id) {
            case "fps" -> new Position(0.012F, 0.020F);
            case "ping" -> new Position(0.012F, 0.075F);
            case "coordinates" -> new Position(0.012F, 0.130F);
            case "clock" -> new Position(0.865F, 0.020F);
            case "cps" -> new Position(0.012F, 0.810F);
            case "keystrokes" -> new Position(0.012F, 0.650F);
            case "armor" -> new Position(0.620F, 0.875F);
            case "potions" -> new Position(0.800F, 0.105F);
            case "direction" -> new Position(0.430F, 0.020F);
            case "speed" -> new Position(0.012F, 0.185F);
            case "memory" -> new Position(0.012F, 0.240F);
            case "server_info" -> new Position(0.012F, 0.295F);
            case "player_count" -> new Position(0.012F, 0.350F);
            case "stopwatch" -> new Position(0.012F, 0.405F);
            case "item_durability" -> new Position(0.012F, 0.460F);
            case "health" -> new Position(0.865F, 0.185F);
            case "hunger" -> new Position(0.865F, 0.240F);
            case "held_item" -> new Position(0.420F, 0.875F);
            case "chunk" -> new Position(0.012F, 0.515F);
            case "day_counter" -> new Position(0.865F, 0.295F);
            case "target_info" -> new Position(0.420F, 0.105F);
            case "reach" -> new Position(0.865F, 0.350F);
            case "combo" -> new Position(0.865F, 0.405F);
            default -> new Position(0.04F, 0.04F);
        };
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class Position {
        private float x;
        private float y;

        private Position(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }
}
