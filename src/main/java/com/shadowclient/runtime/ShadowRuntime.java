package com.shadowclient.runtime;

import com.shadowclient.ShadowClient;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.setting.ModuleSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** Lightweight client-side runtime data and reversible vanilla option tweaks. */
public final class ShadowRuntime {
    private static final long CPS_WINDOW_MS = 1000L;
    private static final long COMBO_TIMEOUT_MS = 2200L;
    private static final long REACH_VISIBLE_MS = 3500L;

    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();

    private static boolean attackHeld;
    private static boolean useHeld;
    private static long worldJoinedAt;
    private static double lastReach = -1.0;
    private static long lastReachAt;
    private static String lastTargetName = "None";
    private static int combo;
    private static long lastComboAt;

    private static final OptionState<Double> GAMMA = new OptionState<>();
    private static final OptionState<Integer> MENU_BLUR = new OptionState<>();
    private static final OptionState<Double> PANORAMA_SPEED = new OptionState<>();
    private static final OptionState<ParticlesMode> PARTICLES = new OptionState<>();
    private static final OptionState<Boolean> ENTITY_SHADOWS = new OptionState<>();
    private static final OptionState<Boolean> VIEW_BOBBING = new OptionState<>();
    private static final OptionState<Boolean> VSYNC = new OptionState<>();
    private static final OptionState<CloudRenderMode> CLOUDS = new OptionState<>();
    private static final OptionState<Integer> BIOME_BLEND = new OptionState<>();
    private static final OptionState<Double> DISTORTION = new OptionState<>();
    private static final OptionState<Double> FOV_EFFECTS = new OptionState<>();
    private static final OptionState<Double> DARKNESS = new OptionState<>();
    private static final OptionState<Double> DAMAGE_TILT = new OptionState<>();
    private static final OptionState<Double> ENTITY_DISTANCE = new OptionState<>();
    private static final OptionState<Integer> MAX_FPS = new OptionState<>();
    private static final OptionState<Boolean> IMPROVED_TRANSPARENCY = new OptionState<>();
    private static final OptionState<Integer> VIEW_DISTANCE = new OptionState<>();
    private static final OptionState<Integer> SIMULATION_DISTANCE = new OptionState<>();
    private static final OptionState<Boolean> AMBIENT_OCCLUSION = new OptionState<>();
    private static final OptionState<Boolean> CUTOUT_LEAVES = new OptionState<>();
    private static final OptionState<Double> CHUNK_FADE = new OptionState<>();
    private static final OptionState<Integer> MIPMAPS = new OptionState<>();
    private static final OptionState<Integer> ANISOTROPY = new OptionState<>();
    private static final OptionState<Boolean> VIGNETTE = new OptionState<>();
    private static final OptionState<Double> GLINT_STRENGTH = new OptionState<>();
    private static final OptionState<Integer> FOV = new OptionState<>();

    private static GraphicsMode oldGraphicsMode;
    private static boolean fastGraphicsApplied;
    private static ClientWorld visualWorld;
    private static long previousTimeOfDay;
    private static float previousRain;
    private static float previousThunder;
    private static boolean daylightApplied;
    private static boolean clearWeatherApplied;

    private ShadowRuntime() {}

    public static void tick(MinecraftClient client) {
        long now = System.currentTimeMillis();

        applyVisualModules(client);
        applyPerformanceModules(client);

        if (client.player == null || client.world == null) {
            attackHeld = false;
            useHeld = false;
            LEFT_CLICKS.clear();
            RIGHT_CLICKS.clear();
            worldJoinedAt = 0L;
            combo = 0;
            FOV.restore(client.options.getFov());
            resetWorldVisualState();
            return;
        }

        if (worldJoinedAt == 0L) worldJoinedAt = now;
        applyWorldVisualModules(client);

        boolean attackNow = client.options.attackKey.isPressed();
        boolean useNow = client.options.useKey.isPressed();

        if (attackNow && !attackHeld) {
            LEFT_CLICKS.addLast(now);
            sampleTarget(client, now);
        }
        if (useNow && !useHeld) RIGHT_CLICKS.addLast(now);

        attackHeld = attackNow;
        useHeld = useNow;
        trimClicks(LEFT_CLICKS, now);
        trimClicks(RIGHT_CLICKS, now);

        if (now - lastComboAt > COMBO_TIMEOUT_MS) combo = 0;

        applyMovementModules(client);
    }

    private static void applyMovementModules(MinecraftClient client) {
        if (ModuleManager.enabled("toggle_sprint")
                && client.options.forwardKey.isPressed()
                && !client.player.isSneaking()
                && !client.player.horizontalCollision) {
            client.player.setSprinting(true);
        }

        boolean zooming = ModuleManager.enabled("zoom")
                && ShadowClient.ZOOM_KEY != null
                && ShadowClient.ZOOM_KEY.isPressed();
        FOV.sync(zooming, client.options.getFov(), ModuleSettings.zoomFov());
    }

    private static void applyVisualModules(MinecraftClient client) {
        GameOptions options = client.options;
        GAMMA.sync(ModuleManager.enabled("fullbright"), options.getGamma(), 1.0D);
        MENU_BLUR.sync(ModuleManager.enabled("menu_blur"), options.getMenuBackgroundBlurriness(), 3);
        DARKNESS.sync(ModuleManager.enabled("low_darkness"), options.getDarknessEffectScale(), 0.0D);
        VIGNETTE.sync(
                ModuleManager.enabled("hide_vignette") || ModuleManager.enabled("no_vignette_perf"),
                options.getVignette(),
                false
        );
        GLINT_STRENGTH.sync(
                ModuleManager.enabled("no_glint") || ModuleManager.enabled("no_glint_perf"),
                options.getGlintStrength(),
                0.0D
        );
    }

    private static void applyPerformanceModules(MinecraftClient client) {
        GameOptions options = client.options;

        PANORAMA_SPEED.sync(ModuleManager.enabled("fast_menu"), options.getPanoramaSpeed(), 0.0D);
        PARTICLES.sync(ModuleManager.enabled("reduced_particles"), options.getParticles(), ParticlesMode.MINIMAL);
        ENTITY_SHADOWS.sync(ModuleManager.enabled("no_entity_shadows"), options.getEntityShadows(), false);
        VIEW_BOBBING.sync(ModuleManager.enabled("no_view_bobbing"), options.getBobView(), false);
        VSYNC.sync(ModuleManager.enabled("disable_vsync"), options.getEnableVsync(), false);
        CLOUDS.sync(ModuleManager.enabled("no_clouds"), options.getCloudRenderMode(), CloudRenderMode.OFF);
        BIOME_BLEND.sync(ModuleManager.enabled("zero_biome_blend"), options.getBiomeBlendRadius(), 0);
        DISTORTION.sync(ModuleManager.enabled("low_distortion"), options.getDistortionEffectScale(), 0.0D);
        FOV_EFFECTS.sync(ModuleManager.enabled("low_fov_effects"), options.getFovEffectScale(), 0.0D);
        DAMAGE_TILT.sync(ModuleManager.enabled("no_damage_tilt"), options.getDamageTiltStrength(), 0.0D);
        ENTITY_DISTANCE.sync(ModuleManager.enabled("low_entity_distance"), options.getEntityDistanceScaling(), 0.60D);
        MAX_FPS.sync(ModuleManager.enabled("fps_cap_120"), options.getMaxFps(), ModuleSettings.fpsCap());
        VIEW_DISTANCE.sync(ModuleManager.enabled("render_distance_8"), options.getViewDistance(), ModuleSettings.renderDistance());
        SIMULATION_DISTANCE.sync(ModuleManager.enabled("simulation_distance_5"), options.getSimulationDistance(), ModuleSettings.simulationDistance());
        AMBIENT_OCCLUSION.sync(ModuleManager.enabled("no_ambient_occlusion"), options.getAo(), false);
        CUTOUT_LEAVES.sync(ModuleManager.enabled("fast_leaves"), options.getCutoutLeaves(), false);
        CHUNK_FADE.sync(ModuleManager.enabled("no_chunk_fade"), options.getChunkFade(), 0.0D);
        MIPMAPS.sync(ModuleManager.enabled("mipmap_0"), options.getMipmapLevels(), 0);
        ANISOTROPY.sync(ModuleManager.enabled("anisotropy_1"), options.getMaxAnisotropy(), 1);
        IMPROVED_TRANSPARENCY.sync(
                ModuleManager.enabled("basic_transparency"), options.getImprovedTransparency(), false
        );

        boolean enableFast = ModuleManager.enabled("fast_graphics");
        if (enableFast && !fastGraphicsApplied) {
            oldGraphicsMode = options.getPreset().getValue();
            options.applyGraphicsMode(GraphicsMode.FAST);
            fastGraphicsApplied = true;
        } else if (!enableFast && fastGraphicsApplied) {
            if (oldGraphicsMode != null) options.applyGraphicsMode(oldGraphicsMode);
            fastGraphicsApplied = false;
            oldGraphicsMode = null;
        }
    }

    private static void applyWorldVisualModules(MinecraftClient client) {
        if (client.world == null) {
            resetWorldVisualState();
            return;
        }

        if (visualWorld != client.world) {
            visualWorld = client.world;
            daylightApplied = false;
            clearWeatherApplied = false;
        }

        if (ModuleManager.enabled("time_changer")) {
            if (!daylightApplied) {
                previousTimeOfDay = client.world.getTimeOfDay();
                daylightApplied = true;
            }
            if (client.world.getLevelProperties() instanceof ClientWorld.Properties properties) {
                properties.setTimeOfDay(6000L);
            }
        } else if (daylightApplied) {
            if (client.world.getLevelProperties() instanceof ClientWorld.Properties properties) {
                properties.setTimeOfDay(previousTimeOfDay);
            }
            daylightApplied = false;
        }

        if (ModuleManager.enabled("clear_weather")) {
            if (!clearWeatherApplied) {
                previousRain = client.world.getRainGradient(1.0F);
                previousThunder = client.world.getThunderGradient(1.0F);
                clearWeatherApplied = true;
            }
            client.world.setRainGradient(0.0F);
            client.world.setThunderGradient(0.0F);
        } else if (clearWeatherApplied) {
            client.world.setRainGradient(previousRain);
            client.world.setThunderGradient(previousThunder);
            clearWeatherApplied = false;
        }
    }

    private static void resetWorldVisualState() {
        visualWorld = null;
        daylightApplied = false;
        clearWeatherApplied = false;
    }

    private static void sampleTarget(MinecraftClient client, long now) {
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity living) || living == client.player || !living.isAlive()) return;

        Vec3d eye = client.player.getEyePos();
        Box box = living.getBoundingBox();
        Vec3d closest = new Vec3d(
                MathHelper.clamp(eye.x, box.minX, box.maxX),
                MathHelper.clamp(eye.y, box.minY, box.maxY),
                MathHelper.clamp(eye.z, box.minZ, box.maxZ)
        );

        lastReach = eye.distanceTo(closest);
        lastReachAt = now;
        lastTargetName = living.getName().getString();

        if (now - lastComboAt > COMBO_TIMEOUT_MS) combo = 0;
        combo++;
        lastComboAt = now;
    }

    private static void trimClicks(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > CPS_WINDOW_MS) clicks.removeFirst();
    }

    public static int leftCps() {
        trimClicks(LEFT_CLICKS, System.currentTimeMillis());
        return LEFT_CLICKS.size();
    }

    public static int rightCps() {
        trimClicks(RIGHT_CLICKS, System.currentTimeMillis());
        return RIGHT_CLICKS.size();
    }

    public static double lastReach() {
        return System.currentTimeMillis() - lastReachAt <= REACH_VISIBLE_MS ? lastReach : -1.0;
    }

    public static String lastTargetName() {
        return lastTargetName;
    }

    public static int combo() {
        return System.currentTimeMillis() - lastComboAt <= COMBO_TIMEOUT_MS ? combo : 0;
    }

    public static long sessionSeconds() {
        if (worldJoinedAt == 0L) return 0L;
        return Math.max(0L, (System.currentTimeMillis() - worldJoinedAt) / 1000L);
    }

    private static final class OptionState<T> {
        private boolean applied;
        private T previous;

        void sync(boolean enabled, SimpleOption<T> option, T target) {
            if (enabled) {
                if (!applied) {
                    previous = option.getValue();
                    applied = true;
                }
                if (!Objects.equals(option.getValue(), target)) option.setValue(target);
            } else {
                restore(option);
            }
        }

        void restore(SimpleOption<T> option) {
            if (!applied) return;
            if (previous != null && !Objects.equals(option.getValue(), previous)) option.setValue(previous);
            previous = null;
            applied = false;
        }
    }
}
