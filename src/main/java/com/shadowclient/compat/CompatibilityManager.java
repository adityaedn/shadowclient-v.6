package com.shadowclient.compat;

import net.fabricmc.loader.api.FabricLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Conservative compatibility guard. Shadow detects common client mods and
 * avoids taking over screens or renderer features already owned elsewhere.
 */
public final class CompatibilityManager {
    private static final List<String> DETECTED = new ArrayList<>();
    private static boolean titleScreenOwnedElsewhere;
    private static boolean loadingScreenOwnedElsewhere;
    private static boolean externalMotionBlur;
    private static boolean externalTierTagger;
    private static boolean rendererOptimizationPresent;
    private static boolean initialized;

    private CompatibilityManager() {}

    public static synchronized void init() {
        if (initialized) return;
        DETECTED.clear();
        FabricLoader loader = FabricLoader.getInstance();

        // Performance/rendering ecosystem.
        detect(loader, "sodium", "Sodium");
        detect(loader, "sodium-extra", "Sodium Extra");
        detect(loader, "reeses-sodium-options", "Reese's Sodium Options");
        detect(loader, "lithium", "Lithium");
        detect(loader, "modernfix", "ModernFix");
        detect(loader, "immediatelyfast", "ImmediatelyFast");
        detect(loader, "entityculling", "EntityCulling");
        detect(loader, "moreculling", "MoreCulling");
        detect(loader, "ferritecore", "FerriteCore");
        detect(loader, "c2me", "C2ME");
        detect(loader, "iris", "Iris");
        detect(loader, "indium", "Indium");
        detect(loader, "nvidium", "Nvidium");
        detect(loader, "dynamic_fps", "Dynamic FPS");

        // UI and feature integrations.
        detect(loader, "modmenu", "Mod Menu");
        detect(loader, "betterf3", "BetterF3");
        detect(loader, "tier-tagger", "TierTagger");
        detect(loader, "afkzmotionblur", "AFKZ Motion Blur");
        detect(loader, "zoomify", "Zoomify");
        detect(loader, "ok_zoomer", "Ok Zoomer");
        detect(loader, "fancymenu", "FancyMenu");
        detect(loader, "custommainmenu", "Custom Main Menu");
        detect(loader, "loadingscreentweaks", "Loading Screen Tweaks");
        detect(loader, "replaymod", "Replay Mod");
        detect(loader, "continuity", "Continuity");
        detect(loader, "lambdynlights", "LambDynamicLights");
        detect(loader, "entity_texture_features", "Entity Texture Features");
        detect(loader, "entity_model_features", "Entity Model Features");
        detect(loader, "fabricskyboxes", "FabricSkyBoxes");

        titleScreenOwnedElsewhere = loader.isModLoaded("fancymenu")
                || loader.isModLoaded("custommainmenu");
        loadingScreenOwnedElsewhere = loader.isModLoaded("fancymenu")
                || loader.isModLoaded("loadingscreentweaks");
        externalMotionBlur = loader.isModLoaded("afkzmotionblur");
        externalTierTagger = loader.isModLoaded("tier-tagger");
        rendererOptimizationPresent = loader.isModLoaded("sodium")
                || loader.isModLoaded("immediatelyfast")
                || loader.isModLoaded("entityculling")
                || loader.isModLoaded("moreculling");
        initialized = true;
    }

    private static void ensureInitialized() {
        if (!initialized) init();
    }

    private static void detect(FabricLoader loader, String id, String name) {
        if (loader.isModLoaded(id)) DETECTED.add(name);
    }

    public static boolean useCustomHome() {
        ensureInitialized();
        return !titleScreenOwnedElsewhere;
    }

    public static boolean useCustomLoading() {
        ensureInitialized();
        return !loadingScreenOwnedElsewhere;
    }

    public static boolean hasExternalMotionBlur() {
        ensureInitialized();
        return externalMotionBlur;
    }

    public static boolean hasExternalTierTagger() {
        ensureInitialized();
        return externalTierTagger;
    }

    public static boolean hasRendererOptimization() {
        ensureInitialized();
        return rendererOptimizationPresent;
    }

    public static List<String> detectedMods() {
        ensureInitialized();
        return Collections.unmodifiableList(DETECTED);
    }

    public static String summary() {
        ensureInitialized();
        if (DETECTED.isEmpty()) return "No known integration mods detected";
        return String.join(", ", DETECTED);
    }
}
