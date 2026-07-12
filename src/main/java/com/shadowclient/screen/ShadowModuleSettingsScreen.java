package com.shadowclient.screen;

import com.shadowclient.config.ShadowConfig;
import com.shadowclient.hud.HudLayoutManager;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;
import com.shadowclient.setting.ModuleSettings;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Dedicated settings page opened by each module's Options button. */
public final class ShadowModuleSettingsScreen extends Screen {
    private static final int PANEL_W = 430;
    private static final int PANEL_H = 284;

    private final Screen parent;
    private final ShadowModule module;
    private final List<ActionBounds> actions = new ArrayList<>();

    public ShadowModuleSettingsScreen(Screen parent, ShadowModule module) {
        super(Text.literal(module.name() + " Settings"));
        this.parent = parent;
        this.module = module;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, width, height, 0x72000000);
        int x = (width - Math.min(PANEL_W, width - 20)) / 2;
        int y = (height - Math.min(PANEL_H, height - 20)) / 2;
        int w = Math.min(PANEL_W, width - 20);
        int h = Math.min(PANEL_H, height - 20);
        actions.clear();

        GlassUi.panel(context, x, y, w, h, 16, true);
        context.drawTextWithShadow(textRenderer, "MOD SETTINGS", x + 18, y + 15, 0xFFB9C0C5);
        context.drawTextWithShadow(textRenderer, module.name(), x + 18, y + 33, 0xFFFFFFFF);
        context.drawText(textRenderer, fit(module.description(), w - 36), x + 18, y + 51, 0xFFA6AEB4, false);

        int closeX = x + w - 29;
        boolean closeHover = inside(mouseX, mouseY, closeX, y + 13, 18, 18);
        if (closeHover) GlassUi.button(context, closeX, y + 13, 18, 18, 9, true, false);
        context.drawCenteredTextWithShadow(textRenderer, "×", closeX + 9, y + 18, 0xFFE9ECEE);
        actions.add(new ActionBounds(Action.CLOSE, closeX, y + 13, 18, 18));

        int rowX = x + 18;
        int rowW = w - 36;
        int rowY = y + 76;
        row(context, mouseX, mouseY, rowX, rowY, rowW, "Enabled", module.enabled() ? "ON" : "OFF", Action.TOGGLE);
        rowY += 31;

        if (HudLayoutManager.isHudModule(module.id())) {
            int percent = Math.round(ModuleSettings.hudScale(module.id()) * 100.0F);
            valueRow(context, mouseX, mouseY, rowX, rowY, rowW, "HUD Scale", percent + "%", Action.SCALE_DOWN, Action.SCALE_UP);
            rowY += 31;
            row(context, mouseX, mouseY, rowX, rowY, rowW, "Glass Background",
                    ModuleSettings.hudBackground(module.id()) ? "ON" : "OFF", Action.BACKGROUND);
            rowY += 31;
            row(context, mouseX, mouseY, rowX, rowY, rowW, "Text Shadow",
                    ModuleSettings.hudShadow(module.id()) ? "ON" : "OFF", Action.SHADOW);
            rowY += 31;
            buttonRow(context, mouseX, mouseY, rowX, rowY, rowW, "Open HUD Editor", Action.HUD_EDITOR);
        } else if (module.id().equals("zoom")) {
            valueRow(context, mouseX, mouseY, rowX, rowY, rowW, "Zoom FOV",
                    Integer.toString(ModuleSettings.zoomFov()), Action.VALUE_DOWN, Action.VALUE_UP);
        } else if (module.id().equals("fps_cap_120")) {
            valueRow(context, mouseX, mouseY, rowX, rowY, rowW, "FPS Cap",
                    Integer.toString(ModuleSettings.fpsCap()), Action.VALUE_DOWN, Action.VALUE_UP);
        } else if (module.id().equals("render_distance_8")) {
            valueRow(context, mouseX, mouseY, rowX, rowY, rowW, "Render Distance",
                    ModuleSettings.renderDistance() + " chunks", Action.VALUE_DOWN, Action.VALUE_UP);
        } else if (module.id().equals("simulation_distance_5")) {
            valueRow(context, mouseX, mouseY, rowX, rowY, rowW, "Simulation Distance",
                    ModuleSettings.simulationDistance() + " chunks", Action.VALUE_DOWN, Action.VALUE_UP);
        } else {
            GlassUi.panel(context, rowX, rowY, rowW, 74, 12, false);
            context.drawTextWithShadow(textRenderer, "This module has its own page", rowX + 12, rowY + 13, 0xFFE8EBED);
            context.drawText(textRenderer, "It uses a safe internal implementation and does not", rowX + 12, rowY + 32, 0xFF9BA3A9, false);
            context.drawText(textRenderer, "require another mod. No extra tuning is needed.", rowX + 12, rowY + 46, 0xFF9BA3A9, false);
        }

        context.drawCenteredTextWithShadow(textRenderer,
                "Changes save automatically", x + w / 2, y + h - 19, 0xFF7F898F);
    }

    private void row(DrawContext context, int mouseX, int mouseY, int x, int y, int w,
                     String label, String value, Action action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, 25);
        GlassUi.button(context, x, y, w, 25, 12, hovered, value.equals("ON"));
        context.drawTextWithShadow(textRenderer, label, x + 11, y + 8, 0xFFE7EAEC);
        int color = value.equals("ON") ? 0xFF79D585 : 0xFFB6BDC2;
        context.drawTextWithShadow(textRenderer, value, x + w - textRenderer.getWidth(value) - 12, y + 8, color);
        actions.add(new ActionBounds(action, x, y, w, 25));
    }

    private void valueRow(DrawContext context, int mouseX, int mouseY, int x, int y, int w,
                          String label, String value, Action minus, Action plus) {
        GlassUi.panel(context, x, y, w, 25, 12, false);
        context.drawTextWithShadow(textRenderer, label, x + 11, y + 8, 0xFFE7EAEC);
        int minusX = x + w - 91;
        int plusX = x + w - 25;
        drawMiniButton(context, mouseX, mouseY, minusX, y + 3, 20, 19, "−", minus);
        drawMiniButton(context, mouseX, mouseY, plusX, y + 3, 20, 19, "+", plus);
        context.drawCenteredTextWithShadow(textRenderer, value, x + w - 58, y + 8, 0xFFCED3D7);
    }

    private void buttonRow(DrawContext context, int mouseX, int mouseY, int x, int y, int w,
                           String label, Action action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, 25);
        GlassUi.button(context, x, y, w, 25, 12, hovered, false);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 8, 0xFFE8EBED);
        actions.add(new ActionBounds(action, x, y, w, 25));
    }

    private void drawMiniButton(DrawContext context, int mouseX, int mouseY, int x, int y, int w, int h,
                                String label, Action action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        GlassUi.button(context, x, y, w, h, 9, hovered, false);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 5, 0xFFFFFFFF);
        actions.add(new ActionBounds(action, x, y, w, h));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        for (ActionBounds bounds : actions) {
            if (!inside(mouseX, mouseY, bounds.x, bounds.y, bounds.w, bounds.h)) continue;
            perform(bounds.action);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void perform(Action action) {
        switch (action) {
            case CLOSE -> close();
            case TOGGLE -> {
                ModuleManager.toggle(module);
                ShadowConfig.save();
            }
            case SCALE_DOWN -> {
                ModuleSettings.setHudScale(module.id(), ModuleSettings.hudScale(module.id()) - 0.05F);
                ShadowConfig.save();
            }
            case SCALE_UP -> {
                ModuleSettings.setHudScale(module.id(), ModuleSettings.hudScale(module.id()) + 0.05F);
                ShadowConfig.save();
            }
            case BACKGROUND -> {
                ModuleSettings.setHudBackground(module.id(), !ModuleSettings.hudBackground(module.id()));
                ShadowConfig.save();
            }
            case SHADOW -> {
                ModuleSettings.setHudShadow(module.id(), !ModuleSettings.hudShadow(module.id()));
                ShadowConfig.save();
            }
            case HUD_EDITOR -> {
                if (client != null) client.setScreen(new ShadowHudEditorScreen(this, module.id()));
            }
            case VALUE_DOWN -> changeValue(-1);
            case VALUE_UP -> changeValue(1);
        }
    }

    private void changeValue(int direction) {
        if (module.id().equals("zoom")) ModuleSettings.setZoomFov(ModuleSettings.zoomFov() + direction * 5);
        else if (module.id().equals("fps_cap_120")) ModuleSettings.setFpsCap(ModuleSettings.fpsCap() + direction * 10);
        else if (module.id().equals("render_distance_8")) ModuleSettings.setRenderDistance(ModuleSettings.renderDistance() + direction);
        else if (module.id().equals("simulation_distance_5")) ModuleSettings.setSimulationDistance(ModuleSettings.simulationDistance() + direction);
        ShadowConfig.save();
    }

    @Override
    public void close() {
        ShadowConfig.save();
        if (client != null) client.setScreen(parent);
    }

    private String fit(String text, int maxWidth) {
        if (textRenderer.getWidth(text) <= maxWidth) return text;
        String value = text;
        while (!value.isEmpty() && textRenderer.getWidth(value + "...") > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "...";
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private enum Action {
        CLOSE, TOGGLE, SCALE_DOWN, SCALE_UP, BACKGROUND, SHADOW,
        HUD_EDITOR, VALUE_DOWN, VALUE_UP
    }

    private record ActionBounds(Action action, int x, int y, int w, int h) { }
}
