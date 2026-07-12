package com.shadowclient.module;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Registry and safety gate for every Shadow module. */
public final class ModuleManager {
    private static final List<ShadowModule> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static synchronized void init() {
        if (!MODULES.isEmpty()) return;

        // HUD: read-only client information. These never alter packets or reach.
        safe("fps", "FPS", ModuleCategory.HUD, "Current frames per second.", true);
        safe("ping", "Ping", ModuleCategory.HUD, "Latency refreshed every two seconds.", true);
        safe("coordinates", "Coordinates", ModuleCategory.HUD, "Current XYZ position.", false);
        safe("clock", "Clock", ModuleCategory.HUD, "Local system time.", false);
        safe("cps", "CPS", ModuleCategory.HUD, "Local left and right clicks per second.", false);
        safe("keystrokes", "Keystrokes", ModuleCategory.HUD, "WASD, jump and mouse input overlay.", false);
        safe("armor", "Armor Status", ModuleCategory.HUD, "Armor icons and remaining durability.", false);
        safe("potions", "Potion Effects", ModuleCategory.HUD, "Active effects and duration.", false);
        safe("direction", "Direction", ModuleCategory.HUD, "Cardinal direction and yaw.", false);
        safe("speed", "Speed", ModuleCategory.HUD, "Horizontal movement speed.", false);
        safe("memory", "Memory", ModuleCategory.HUD, "Used Java memory.", false);
        safe("server_info", "Server", ModuleCategory.HUD, "Current server or singleplayer.", false);
        safe("player_count", "Player Count", ModuleCategory.HUD, "Players in the tab list.", false);
        safe("stopwatch", "Session Timer", ModuleCategory.HUD, "Time in the current world.", false);
        safe("item_durability", "Item Durability", ModuleCategory.HUD, "Held-item durability.", false);
        safe("health", "Health", ModuleCategory.HUD, "Current and maximum health.", false);
        safe("hunger", "Hunger", ModuleCategory.HUD, "Current hunger level.", false);
        safe("held_item", "Held Item", ModuleCategory.HUD, "Main-hand item name.", false);
        safe("chunk", "Chunk Position", ModuleCategory.HUD, "Current chunk coordinates.", false);
        safe("day_counter", "Day Counter", ModuleCategory.HUD, "Current Minecraft day.", false);
        safe("target_info", "Target Info", ModuleCategory.HUD, "Local targeted entity and measured distance.", false);

        // Visuals. Caution means a server may have a stricter rule even though Shadow sends no extra packets.
        safe("menu_blur", "Menu Blur", ModuleCategory.VISUALS, "Uses Minecraft's built-in menu blur.", false);
        caution("fullbright", "Fullbright", ModuleCategory.VISUALS, "Maximum vanilla brightness. Check server rules.", false);
        caution("crosshair", "Crosshair", ModuleCategory.VISUALS, "Minimal custom crosshair overlay.", false);
        caution("time_changer", "Daylight", ModuleCategory.VISUALS, "Client-side midday sky only.", false);
        caution("clear_weather", "Clear Weather", ModuleCategory.VISUALS, "Hides rain and thunder locally.", false);
        safe("hide_vignette", "No Vignette", ModuleCategory.VISUALS, "Disables the dark screen-edge vignette.", false);
        safe("no_glint", "No Enchant Glint", ModuleCategory.VISUALS, "Turns enchantment glint strength to zero.", false);
        safe("low_darkness", "Low Darkness Effect", ModuleCategory.VISUALS, "Reduces the darkness overlay.", false);
        safe("custom_home", "Custom Home", ModuleCategory.VISUALS, "Uses the polished Shadow home screen.", true);
        safe("custom_loading", "Custom Loading", ModuleCategory.VISUALS, "Uses the Shadow resource-loading overlay.", true);

        // Renderer-heavy features are delegated to dedicated mods to avoid duplicate render mixins.
        external("motion_blur", "Motion Blur", ModuleCategory.VISUALS,
                "Uses AFKZ Motion Blur when installed; Shadow does not stack a second shader hook.", ModuleRisk.CAUTION);
        external("hit_color", "Hit Color", ModuleCategory.VISUALS,
                "Not injected to avoid entity-renderer conflicts and server-rule confusion.", ModuleRisk.CAUTION);
        external("saturation", "Saturation", ModuleCategory.VISUALS,
                "Not injected to avoid Iris/Sodium shader conflicts.", ModuleRisk.CAUTION);

        // PvP information only. No reach extension, hitbox change, aim assistance or packet modification.
        caution("reach", "Reach Display", ModuleCategory.PVP, "Measures the last local hit distance; never changes reach.", false);
        caution("combo", "Combo Counter", ModuleCategory.PVP, "Local target-click streak.", false);
        external("tier_tagger", "TierTagger", ModuleCategory.PVP,
                "Uses the separate TierTagger mod when detected instead of duplicating network calls.", ModuleRisk.CAUTION);

        // Utility.
        safe("safe_mode", "Multiplayer Safe Mode", ModuleCategory.UTILITY,
                "Blocks every rules-sensitive module while connected to multiplayer.", true);
        safe("discord_rpc", "Discord Presence", ModuleCategory.UTILITY,
                "Shows menu/singleplayer/multiplayer status after an app ID is configured.", false);
        caution("toggle_sprint", "Toggle Sprint", ModuleCategory.UTILITY, "Keeps sprint active while moving forward.", false);
        caution("zoom", "Zoom", ModuleCategory.UTILITY, "Hold C for a temporary FOV zoom.", false);
        blocked("free_look", "Freelook", ModuleCategory.UTILITY,
                "Omitted: perspective-changing camera mods are disallowed on some servers.");
        blocked("auto_gg", "Auto GG", ModuleCategory.UTILITY,
                "Omitted: chat automation can violate server rules and is not implemented.");
        external("scrollable_tooltips", "Scrollable Tooltips", ModuleCategory.UTILITY,
                "Delegated to a dedicated tooltip mod to avoid broad screen mixins.", ModuleRisk.SAFE);

        // Performance: reversible vanilla option changes. No game-logic or packet changes.
        safe("fast_menu", "Static Menu", ModuleCategory.PERFORMANCE, "Stops panorama movement behind menus.", true);
        safe("low_power_ui", "Low Power UI", ModuleCategory.PERFORMANCE, "Uses flatter Shadow panels and fewer effects.", false);
        safe("reduced_particles", "Minimal Particles", ModuleCategory.PERFORMANCE, "Forces minimal particles.", false);
        safe("fast_graphics", "Fast Graphics", ModuleCategory.PERFORMANCE, "Uses Minecraft's Fast graphics preset.", false);
        safe("no_entity_shadows", "No Entity Shadows", ModuleCategory.PERFORMANCE, "Disables entity shadows.", false);
        safe("no_view_bobbing", "No View Bobbing", ModuleCategory.PERFORMANCE, "Disables view bobbing.", false);
        safe("no_clouds", "No Clouds", ModuleCategory.PERFORMANCE, "Disables cloud rendering.", false);
        safe("disable_vsync", "VSync Off", ModuleCategory.PERFORMANCE, "Disables VSync.", false);
        safe("zero_biome_blend", "Biome Blend 0", ModuleCategory.PERFORMANCE, "Uses zero biome-blend radius.", false);
        safe("low_distortion", "Low Distortion", ModuleCategory.PERFORMANCE, "Sets distortion effects to zero.", false);
        safe("low_fov_effects", "Low FOV Effects", ModuleCategory.PERFORMANCE, "Sets dynamic FOV effects to zero.", false);
        safe("no_damage_tilt", "No Damage Tilt", ModuleCategory.PERFORMANCE, "Sets damage tilt to zero.", false);
        safe("low_entity_distance", "60% Entity Distance", ModuleCategory.PERFORMANCE, "Reduces entity render-distance scaling.", false);
        safe("fps_cap_120", "120 FPS Cap", ModuleCategory.PERFORMANCE, "Avoids wasting CPU/GPU work above 120 FPS.", false);
        safe("render_distance_8", "8 Chunk Distance", ModuleCategory.PERFORMANCE, "Sets render distance to eight chunks.", false);
        safe("simulation_distance_5", "5 Simulation Distance", ModuleCategory.PERFORMANCE, "Sets simulation distance to five chunks.", false);
        safe("no_ambient_occlusion", "No Smooth Lighting", ModuleCategory.PERFORMANCE, "Disables ambient occlusion.", false);
        safe("fast_leaves", "Fast Leaves", ModuleCategory.PERFORMANCE, "Uses cutout/fast leaves.", false);
        safe("no_chunk_fade", "No Chunk Fade", ModuleCategory.PERFORMANCE, "Removes chunk fade animation.", false);
        safe("mipmap_0", "Mipmap 0", ModuleCategory.PERFORMANCE, "Disables mipmaps for lower texture cost.", false);
        safe("anisotropy_1", "Anisotropy 1x", ModuleCategory.PERFORMANCE, "Uses minimum anisotropic filtering.", false);
        safe("no_vignette_perf", "No Vignette", ModuleCategory.PERFORMANCE, "Disables vignette rendering.", false);
        safe("no_glint_perf", "No Glint", ModuleCategory.PERFORMANCE, "Disables enchantment glint animation.", false);
        safe("basic_transparency", "Basic Transparency", ModuleCategory.PERFORMANCE,
                "Disables Minecraft's improved transparency option.", false);
        safe("max_fps_preset", "Maximum FPS Preset", ModuleCategory.PERFORMANCE,
                "One-click preset containing only reversible vanilla graphics options.", false);

        external("smart_animations", "Smart Animations", ModuleCategory.PERFORMANCE,
                "Delegated to Sodium/ImmediatelyFast to prevent renderer conflicts.", ModuleRisk.SAFE);
    }

    private static void safe(String id, String name, ModuleCategory category, String description, boolean enabled) {
        add(id, name, category, description, enabled, true, ModuleRisk.SAFE);
    }

    private static void caution(String id, String name, ModuleCategory category, String description, boolean enabled) {
        add(id, name, category, description, enabled, true, ModuleRisk.CAUTION);
    }

    private static void blocked(String id, String name, ModuleCategory category, String description) {
        add(id, name, category, description, false, false, ModuleRisk.BLOCKED_MULTIPLAYER);
    }

    private static void external(String id, String name, ModuleCategory category, String description, ModuleRisk risk) {
        add(id, name, category, description, false, false, risk);
    }

    private static void add(
            String id,
            String name,
            ModuleCategory category,
            String description,
            boolean enabled,
            boolean implemented,
            ModuleRisk risk
    ) {
        MODULES.add(new ShadowModule(id, name, category, description, enabled, implemented, risk));
    }

    public static List<ShadowModule> modules() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<ShadowModule> byCategory(ModuleCategory category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static List<ShadowModule> search(ModuleCategory category, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return MODULES.stream()
                .filter(module -> module.category() == category)
                .filter(module -> normalized.isEmpty()
                        || module.name().toLowerCase(Locale.ROOT).contains(normalized)
                        || module.description().toLowerCase(Locale.ROOT).contains(normalized))
                .toList();
    }

    public static ShadowModule get(String id) {
        return MODULES.stream().filter(module -> module.id().equals(id)).findFirst().orElse(null);
    }

    public static boolean enabled(String id) {
        ShadowModule module = get(id);
        if (module == null || !module.enabled()) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        boolean multiplayer = client != null && client.world != null && !client.isInSingleplayer();
        if (multiplayer && enabledRaw("safe_mode") && module.risk() != ModuleRisk.SAFE) return false;
        return true;
    }

    public static boolean enabledRaw(String id) {
        ShadowModule module = get(id);
        return module != null && module.enabled();
    }

    public static boolean canToggleOn(ShadowModule module) {
        if (module == null || !module.implemented()) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        boolean multiplayer = client != null && client.world != null && !client.isInSingleplayer();
        return !(multiplayer && enabledRaw("safe_mode") && module.risk() != ModuleRisk.SAFE);
    }

    public static boolean toggle(ShadowModule module) {
        if (module == null || !module.implemented()) return false;
        if (!module.enabled() && !canToggleOn(module)) return false;
        if (module.id().equals("max_fps_preset")) {
            setPerformancePreset(!module.enabled());
            return true;
        }
        module.toggle();
        return true;
    }

    public static void setPerformancePreset(boolean enabled) {
        String[] preset = {
                "reduced_particles", "fast_graphics", "no_entity_shadows", "no_view_bobbing",
                "no_clouds", "disable_vsync", "zero_biome_blend", "low_distortion",
                "low_fov_effects", "no_damage_tilt", "low_entity_distance", "fps_cap_120",
                "render_distance_8", "simulation_distance_5", "no_ambient_occlusion",
                "fast_leaves", "no_chunk_fade", "mipmap_0", "anisotropy_1",
                "no_vignette_perf", "no_glint_perf", "basic_transparency", "low_power_ui"
        };
        for (String id : preset) {
            ShadowModule module = get(id);
            if (module != null) module.setEnabled(enabled);
        }
        ShadowModule presetModule = get("max_fps_preset");
        if (presetModule != null) presetModule.setEnabled(enabled);
    }
}
