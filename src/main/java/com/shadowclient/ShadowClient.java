package com.shadowclient;

import com.shadowclient.compat.CompatibilityManager;
import com.shadowclient.config.ShadowConfig;
import com.shadowclient.discord.DiscordPresence;
import com.shadowclient.hud.ShadowHud;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.runtime.ShadowRuntime;
import com.shadowclient.screen.ShadowClientSettingsScreen;
import com.shadowclient.screen.ShadowHomeScreen;
import com.shadowclient.screen.ShadowHudEditorScreen;
import com.shadowclient.screen.ShadowModuleSettingsScreen;
import com.shadowclient.screen.ShadowModulesScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ShadowClient implements ClientModInitializer {
    public static final String MOD_ID = "shadowclient";
    public static final String VERSION = "0.6.0";
    public static KeyBinding OPEN_MENU_KEY;
    public static KeyBinding ZOOM_KEY;

    private static final KeyBinding.Category SHADOW_CATEGORY =
            KeyBinding.Category.create(Identifier.of(MOD_ID, "category"));

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        CompatibilityManager.init();
        ShadowConfig.load();
        ShadowHud.init();
        DiscordPresence.init();

        OPEN_MENU_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shadowclient.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                SHADOW_CATEGORY
        ));

        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shadowclient.zoom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                SHADOW_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU_KEY.wasPressed()) {
                if (client.currentScreen instanceof ShadowModulesScreen
                        || client.currentScreen instanceof ShadowModuleSettingsScreen
                        || client.currentScreen instanceof ShadowClientSettingsScreen
                        || client.currentScreen instanceof ShadowHudEditorScreen) {
                    client.setScreen(null);
                } else if (client.world != null) {
                    client.setScreen(new ShadowModulesScreen());
                }
            }

            ShadowRuntime.tick(client);
            DiscordPresence.tick(client);

            if (client.world != null) {
                ShadowHomeScreen.clearVanillaTitleAllowance();
            }

            boolean exactVanillaTitle = client.currentScreen != null
                    && client.currentScreen.getClass() == TitleScreen.class;
            if (client.world == null
                    && exactVanillaTitle
                    && !ShadowHomeScreen.isVanillaTitleAllowed()
                    && ModuleManager.enabled("custom_home")
                    && CompatibilityManager.useCustomHome()) {
                client.setScreen(new ShadowHomeScreen());
            }
        });
    }
}
