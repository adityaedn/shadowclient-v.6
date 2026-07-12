package com.shadowclient.screen;

import com.shadowclient.config.ShadowConfig;
import com.shadowclient.hud.HudLayoutManager;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Real client-settings page opened from the MODS header. */
public final class ShadowClientSettingsScreen extends Screen {
    private static final int PANEL_W = 380;
    private static final int PANEL_H = 258;

    private final Screen parent;
    private final List<ActionBounds> actions = new ArrayList<>();

    public ShadowClientSettingsScreen(Screen parent) {
        super(Text.literal("Client Settings"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, width, height, 0x68000000);
        int w = Math.min(PANEL_W, width - 20);
        int h = Math.min(PANEL_H, height - 20);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        actions.clear();

        GlassUi.panel(context, x, y, w, h, 16, true);
        context.drawTextWithShadow(textRenderer, "CLIENT SETTINGS", x + 18, y + 15, 0xFFFFFFFF);
        context.drawText(textRenderer, "Global Shadow Client controls", x + 18, y + 31, 0xFF9EA6AC, false);

        int closeX = x + w - 29;
        boolean closeHover = inside(mouseX, mouseY, closeX, y + 13, 18, 18);
        if (closeHover) GlassUi.button(context, closeX, y + 13, 18, 18, 9, true, false);
        context.drawCenteredTextWithShadow(textRenderer, "×", closeX + 9, y + 18, 0xFFE9ECEE);
        actions.add(new ActionBounds(Action.CLOSE, closeX, y + 13, 18, 18));

        int rowX = x + 18;
        int rowW = w - 36;
        int rowY = y + 57;
        toggleRow(context, mouseX, mouseY, rowX, rowY, rowW,
                "Multiplayer Safe Mode", enabled("safe_mode"), Action.SAFE_MODE);
        rowY += 32;
        toggleRow(context, mouseX, mouseY, rowX, rowY, rowW,
                "Low Power UI", enabled("low_power_ui"), Action.LOW_POWER_UI);
        rowY += 32;
        toggleRow(context, mouseX, mouseY, rowX, rowY, rowW,
                "Discord Presence", enabled("discord_rpc"), Action.DISCORD_RPC);
        rowY += 37;
        buttonRow(context, mouseX, mouseY, rowX, rowY, rowW, "Open HUD Editor", Action.HUD_EDITOR);
        rowY += 30;
        buttonRow(context, mouseX, mouseY, rowX, rowY, rowW, "Reset HUD Layout", Action.RESET_HUD);

        context.drawCenteredTextWithShadow(textRenderer, "Changes save automatically",
                x + w / 2, y + h - 18, 0xFF7F898F);
    }

    private void toggleRow(DrawContext context, int mouseX, int mouseY, int x, int y, int w,
                           String label, boolean enabled, Action action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, 26);
        GlassUi.panel(context, x, y, w, 26, 12, false);
        if (hovered) GlassUi.stroke(context, x, y, w, 26, 12, 0x78FFFFFF);
        context.drawTextWithShadow(textRenderer, label, x + 11, y + 8, 0xFFE7EAEC);
        GlassUi.toggle(context, x + w - 35, y + 7, 26, 12, enabled, hovered);
        actions.add(new ActionBounds(action, x, y, w, 26));
    }

    private void buttonRow(DrawContext context, int mouseX, int mouseY, int x, int y, int w,
                           String label, Action action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, 25);
        GlassUi.button(context, x, y, w, 25, 12, hovered, false);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 8, 0xFFE8EBED);
        actions.add(new ActionBounds(action, x, y, w, 25));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int mx = (int) click.x();
        int my = (int) click.y();
        for (ActionBounds bounds : actions) {
            if (!inside(mx, my, bounds.x(), bounds.y(), bounds.w(), bounds.h())) continue;
            perform(bounds.action());
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void perform(Action action) {
        switch (action) {
            case CLOSE -> close();
            case SAFE_MODE -> toggle("safe_mode");
            case LOW_POWER_UI -> toggle("low_power_ui");
            case DISCORD_RPC -> toggle("discord_rpc");
            case HUD_EDITOR -> {
                if (client != null) client.setScreen(new ShadowHudEditorScreen(this));
            }
            case RESET_HUD -> {
                HudLayoutManager.resetAll();
                ShadowConfig.save();
            }
        }
    }

    private static boolean enabled(String id) {
        ShadowModule module = ModuleManager.get(id);
        return module != null && module.enabled();
    }

    private static void toggle(String id) {
        ShadowModule module = ModuleManager.get(id);
        if (module != null) ModuleManager.toggle(module);
        ShadowConfig.save();
    }

    @Override
    public void close() {
        ShadowConfig.save();
        if (client != null) client.setScreen(parent);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private enum Action {
        CLOSE, SAFE_MODE, LOW_POWER_UI, DISCORD_RPC, HUD_EDITOR, RESET_HUD
    }

    private record ActionBounds(Action action, int x, int y, int w, int h) { }
}
