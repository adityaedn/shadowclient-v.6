package com.shadowclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Persistent per-module settings used by dedicated module settings screens.
 * Values are intentionally small and renderer-independent so Shadow can run
 * without Sodium, Iris, YACL, Cloth Config, or any other optional mod.
 */
public final class ModuleSettings {
    private static final Map<String, Settings> VALUES = new HashMap<>();

    private ModuleSettings() { }

    public static Settings get(String id) {
        return VALUES.computeIfAbsent(id, ignored -> defaults(id));
    }

    public static float hudScale(String id) {
        return get(id).hudScale;
    }

    public static void setHudScale(String id, float value) {
        get(id).hudScale = clamp(value, 0.65F, 1.75F);
    }

    public static boolean hudBackground(String id) {
        return get(id).hudBackground;
    }

    public static void setHudBackground(String id, boolean value) {
        get(id).hudBackground = value;
    }

    public static boolean hudShadow(String id) {
        return get(id).hudShadow;
    }

    public static void setHudShadow(String id, boolean value) {
        get(id).hudShadow = value;
    }

    public static int zoomFov() {
        return get("zoom").zoomFov;
    }

    public static void setZoomFov(int value) {
        get("zoom").zoomFov = Math.max(10, Math.min(60, value));
    }

    public static int fpsCap() {
        return get("fps_cap_120").fpsCap;
    }

    public static void setFpsCap(int value) {
        get("fps_cap_120").fpsCap = Math.max(30, Math.min(360, value));
    }

    public static int renderDistance() {
        return get("render_distance_8").renderDistance;
    }

    public static void setRenderDistance(int value) {
        get("render_distance_8").renderDistance = Math.max(2, Math.min(32, value));
    }

    public static int simulationDistance() {
        return get("simulation_distance_5").simulationDistance;
    }

    public static void setSimulationDistance(int value) {
        get("simulation_distance_5").simulationDistance = Math.max(2, Math.min(16, value));
    }

    public static JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (Map.Entry<String, Settings> entry : VALUES.entrySet()) {
            Settings value = entry.getValue();
            JsonObject json = new JsonObject();
            json.addProperty("hudScale", value.hudScale);
            json.addProperty("hudBackground", value.hudBackground);
            json.addProperty("hudShadow", value.hudShadow);
            json.addProperty("zoomFov", value.zoomFov);
            json.addProperty("fpsCap", value.fpsCap);
            json.addProperty("renderDistance", value.renderDistance);
            json.addProperty("simulationDistance", value.simulationDistance);
            root.add(entry.getKey(), json);
        }
        return root;
    }

    public static void loadJson(JsonObject root) {
        if (root == null) return;
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            JsonObject json = entry.getValue().getAsJsonObject();
            Settings value = get(entry.getKey());
            try {
                if (json.has("hudScale")) value.hudScale = clamp(json.get("hudScale").getAsFloat(), 0.65F, 1.75F);
                if (json.has("hudBackground")) value.hudBackground = json.get("hudBackground").getAsBoolean();
                if (json.has("hudShadow")) value.hudShadow = json.get("hudShadow").getAsBoolean();
                if (json.has("zoomFov")) value.zoomFov = Math.max(10, Math.min(60, json.get("zoomFov").getAsInt()));
                if (json.has("fpsCap")) value.fpsCap = Math.max(30, Math.min(360, json.get("fpsCap").getAsInt()));
                if (json.has("renderDistance")) value.renderDistance = Math.max(2, Math.min(32, json.get("renderDistance").getAsInt()));
                if (json.has("simulationDistance")) value.simulationDistance = Math.max(2, Math.min(16, json.get("simulationDistance").getAsInt()));
            } catch (RuntimeException ignored) {
                // A malformed setting must never prevent Minecraft from opening.
            }
        }
    }

    private static Settings defaults(String id) {
        Settings value = new Settings();
        value.hudScale = id.equals("keystrokes") ? 0.90F : 1.0F;
        value.hudBackground = true;
        value.hudShadow = true;
        value.zoomFov = 30;
        value.fpsCap = 120;
        value.renderDistance = 8;
        value.simulationDistance = 5;
        return value;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static final class Settings {
        private float hudScale;
        private boolean hudBackground;
        private boolean hudShadow;
        private int zoomFov;
        private int fpsCap;
        private int renderDistance;
        private int simulationDistance;

        private Settings() { }
    }
}
