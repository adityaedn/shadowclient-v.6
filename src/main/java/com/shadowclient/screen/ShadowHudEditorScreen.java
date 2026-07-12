package com.shadowclient.screen;

import com.shadowclient.config.ShadowConfig;
import com.shadowclient.hud.HudLayoutManager;
import com.shadowclient.hud.ShadowHud;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;
import com.shadowclient.setting.ModuleSettings;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Drag-and-drop editor for every Shadow HUD element. */
public final class ShadowHudEditorScreen extends Screen {
    private final Screen parent;
    private String selectedId;
    private String draggingId;
    private int dragOffsetX;
    private int dragOffsetY;
    private final List<ElementBounds> bounds = new ArrayList<>();

    public ShadowHudEditorScreen(Screen parent) {
        this(parent, "fps");
    }

    public ShadowHudEditorScreen(Screen parent, String selectedId) {
        super(Text.literal("HUD Editor"));
        this.parent = parent;
        this.selectedId = selectedId;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, width, height, 0x4A000000);
        context.fill(width / 2, 42, width / 2 + 1, height - 18, 0x26FFFFFF);
        context.fill(10, height / 2, width - 10, height / 2 + 1, 0x26FFFFFF);

        updateDragging(mouseX, mouseY);
        drawToolbar(context, mouseX, mouseY);
        drawHudElements(context, mouseX, mouseY);
        drawHelp(context);
    }

    private void drawToolbar(DrawContext context, int mouseX, int mouseY) {
        int x = 10;
        int y = 8;
        int w = width - 20;
        GlassUi.panel(context, x, y, w, 30, 14, true);
        context.drawTextWithShadow(textRenderer, "HUD EDITOR", x + 12, y + 11, 0xFFFFFFFF);

        ShadowModule selected = ModuleManager.get(selectedId);
        String selectedName = selected == null ? "Select an element" : selected.name();
        context.drawCenteredTextWithShadow(textRenderer, selectedName, width / 2, y + 11, 0xFFC8CED2);

        int doneX = x + w - 50;
        int resetAllX = doneX - 67;
        int resetX = resetAllX - 61;
        int toggleX = resetX - 58;
        drawToolbarButton(context, mouseX, mouseY, toggleX, y + 5, 52, 20,
                selected != null && selected.enabled() ? "Disable" : "Enable");
        drawToolbarButton(context, mouseX, mouseY, resetX, y + 5, 55, 20, "Reset");
        drawToolbarButton(context, mouseX, mouseY, resetAllX, y + 5, 61, 20, "Reset All");
        drawToolbarButton(context, mouseX, mouseY, doneX, y + 5, 43, 20, "Done");
    }

    private void drawToolbarButton(DrawContext context, int mouseX, int mouseY,
                                   int x, int y, int w, int h, String text) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        GlassUi.button(context, x, y, w, h, 10, hovered, false);
        context.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 6, 0xFFE8EBED);
    }

    private void drawHudElements(DrawContext context, int mouseX, int mouseY) {
        bounds.clear();
        for (ShadowModule module : HudLayoutManager.hudModules()) {
            String id = module.id();
            float scale = ModuleSettings.hudScale(id);
            int baseW = ShadowHud.previewBaseWidth(id, textRenderer);
            int baseH = ShadowHud.previewBaseHeight(id);
            int drawW = Math.max(1, Math.round(baseW * scale));
            int drawH = Math.max(1, Math.round(baseH * scale));
            int x = HudLayoutManager.x(id, width, drawW);
            int y = HudLayoutManager.y(id, height, drawH);
            if (y < 44) y = 44;

            boolean selected = id.equals(selectedId);
            boolean hovered = inside(mouseX, mouseY, x, y, drawW, drawH);
            int alpha = module.enabled() ? 0xD0 : 0x78;

            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x, y);
            context.getMatrices().scale(scale, scale);
            int background = (alpha << 24) | 0x0013171B;
            GlassUi.rounded(context, 0, 0, baseW, baseH, 6, background);
            GlassUi.stroke(context, 0, 0, baseW, baseH, 6,
                    selected ? 0xFF81D98C : hovered ? 0xBFFFFFFF : 0x5AFFFFFF);
            drawPreviewContent(context, id, baseW, baseH, module.enabled());
            context.getMatrices().popMatrix();

            if (selected) {
                context.drawTextWithShadow(textRenderer,
                        Math.round(scale * 100.0F) + "%", x, y + drawH + 3, 0xFF82D98E);
            }
            bounds.add(new ElementBounds(id, x, y, drawW, drawH));
        }
    }

    private void drawPreviewContent(DrawContext context, String id, int w, int h, boolean enabled) {
        int color = enabled ? 0xFFF0F2F3 : 0xFF9AA2A8;
        if (id.equals("keystrokes")) {
            context.drawCenteredTextWithShadow(textRenderer, "W", w / 2, 8, color);
            context.drawCenteredTextWithShadow(textRenderer, "A  S  D", w / 2, 28, color);
            context.drawCenteredTextWithShadow(textRenderer, "SPACE", w / 2, 50, color);
            context.drawCenteredTextWithShadow(textRenderer, "L 8    R 5", w / 2, 70, color);
        } else if (id.equals("armor")) {
            context.drawCenteredTextWithShadow(textRenderer, "◇ ◇ ◇ ◇", w / 2, 10, color);
        } else if (id.equals("potions")) {
            context.drawTextWithShadow(textRenderer, "Speed II  01:24", 6, 5, color);
            context.drawTextWithShadow(textRenderer, "Strength  00:42", 6, 18, color);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, ShadowHud.previewText(id), w / 2,
                    Math.max(3, (h - 8) / 2), color);
        }
    }

    private void drawHelp(DrawContext context) {
        String help = "Drag to move • Select an element to enable, reset, or edit scale in its module settings";
        context.drawCenteredTextWithShadow(textRenderer, help, width / 2, height - 13, 0xFFB2B9BE);
    }

    private void updateDragging(int mouseX, int mouseY) {
        if (draggingId == null || client == null) return;
        long handle = client.getWindow().getHandle();
        if (GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            draggingId = null;
            ShadowConfig.save();
            return;
        }
        int baseW = ShadowHud.previewBaseWidth(draggingId, textRenderer);
        int baseH = ShadowHud.previewBaseHeight(draggingId);
        float scale = ModuleSettings.hudScale(draggingId);
        int drawW = Math.round(baseW * scale);
        int drawH = Math.round(baseH * scale);
        HudLayoutManager.setPixels(draggingId, mouseX - dragOffsetX, mouseY - dragOffsetY,
                width, height, drawW, drawH);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int mx = (int) click.x();
        int my = (int) click.y();
        int x = 10;
        int y = 8;
        int w = width - 20;
        int doneX = x + w - 50;
        int resetAllX = doneX - 67;
        int resetX = resetAllX - 61;
        int toggleX = resetX - 58;

        if (inside(mx, my, doneX, y + 5, 43, 20)) {
            close();
            return true;
        }
        if (inside(mx, my, resetAllX, y + 5, 61, 20)) {
            HudLayoutManager.resetAll();
            ShadowConfig.save();
            return true;
        }
        if (inside(mx, my, resetX, y + 5, 55, 20) && selectedId != null) {
            HudLayoutManager.reset(selectedId);
            ShadowConfig.save();
            return true;
        }
        if (inside(mx, my, toggleX, y + 5, 52, 20) && selectedId != null) {
            ShadowModule selected = ModuleManager.get(selectedId);
            if (selected != null) {
                ModuleManager.toggle(selected);
                ShadowConfig.save();
            }
            return true;
        }

        List<ElementBounds> reverse = new ArrayList<>(bounds);
        Collections.reverse(reverse);
        for (ElementBounds element : reverse) {
            if (!inside(mx, my, element.x, element.y, element.w, element.h)) continue;
            selectedId = element.id;
            draggingId = element.id;
            dragOffsetX = mx - element.x;
            dragOffsetY = my - element.y;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void close() {
        ShadowConfig.save();
        if (client != null) client.setScreen(parent);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private record ElementBounds(String id, int x, int y, int w, int h) { }
}
