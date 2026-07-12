package com.shadowclient.screen;

import com.shadowclient.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;

/**
 * Low-overhead grey liquid-glass renderer.
 *
 * v0.5.4 rendered every rounded corner one scanline at a time and requested a
 * framebuffer blur from multiple screens. On low-end Intel graphics that made
 * the menu fall to single-digit FPS and could collide with Minecraft's own blur
 * pass. v0.5.5 uses a small, fixed number of rectangles and never owns a blur
 * pass. The title screen gets its blurred look from a pre-blurred texture.
 */
final class GlassUi {
    private GlassUi() { }

    /** Kept only for source compatibility. Shadow no longer requests blur. */
    static void safeBlur(DrawContext context) {
        // Intentionally empty. Calling DrawContext#applyBlur from a Screen can
        // throw "Can only blur once per frame" when another overlay owns it.
    }

    static void rounded(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r <= 1) {
            context.fill(x, y, x + w, y + h, color);
            return;
        }

        int half = Math.max(1, r / 2);
        int quarter = Math.max(1, r / 4);

        // Five bands approximate a smooth rounded rectangle while keeping the
        // draw-call count constant instead of scaling with height.
        context.fill(x + r, y, x + w - r, y + h, color);
        context.fill(x, y + r, x + w, y + h - r, color);
        context.fill(x + half, y + quarter, x + w - half, y + h - quarter, color);
        context.fill(x + quarter, y + half, x + w - quarter, y + h - half, color);
    }

    static void roundedGradient(
            DrawContext context,
            int x,
            int y,
            int w,
            int h,
            int radius,
            int topColor,
            int bottomColor
    ) {
        if (w <= 0 || h <= 0) return;
        rounded(context, x, y, w, h, radius, bottomColor);
        int topH = Math.max(2, h / 2);
        rounded(context, x, y, w, topH + Math.min(radius, 3), radius, topColor);
    }

    static void panel(DrawContext context, int x, int y, int w, int h, int radius, boolean strong) {
        if (lowPower()) {
            rounded(context, x, y, w, h, radius, strong ? 0xD014181C : 0xB8171B1F);
            stroke(context, x, y, w, h, radius, strong ? 0x3AFFFFFF : 0x28FFFFFF);
            return;
        }
        // Soft compact shadow, not the bright chrome border from v0.5.4.
        rounded(context, x - 2, y + 3, w + 4, h + 2, radius + 2,
                strong ? 0x52000000 : 0x38000000);
        roundedGradient(context, x, y, w, h, radius,
                strong ? 0x6A31363B : 0x49373C41,
                strong ? 0xB114181C : 0x8E171B1F);
        rounded(context, x + 1, y + 1, w - 2, Math.max(3, h / 4),
                Math.max(2, radius - 1), strong ? 0x12FFFFFF : 0x0CFFFFFF);
        stroke(context, x, y, w, h, radius, strong ? 0x48FFFFFF : 0x31FFFFFF);
        topLine(context, x, y, w, radius, strong ? 0x50FFFFFF : 0x36FFFFFF);
    }

    static void button(
            DrawContext context,
            int x,
            int y,
            int w,
            int h,
            int radius,
            boolean hovered,
            boolean active
    ) {
        if (lowPower()) {
            int color = active ? (hovered ? 0xD15A6268 : 0xC84A5157)
                    : (hovered ? 0xC33B4248 : 0xAE292F34);
            rounded(context, x, y, w, h, radius, color);
            stroke(context, x, y, w, h, radius,
                    active ? 0x62FFFFFF : hovered ? 0x4AFFFFFF : 0x2CFFFFFF);
            return;
        }
        rounded(context, x - 1, y + 2, w + 2, h + 1, radius + 1,
                hovered ? 0x48000000 : 0x32000000);

        int top;
        int bottom;
        if (active) {
            top = hovered ? 0x9B70777D : 0x87646B71;
            bottom = hovered ? 0x9B3A4147 : 0x8732393F;
        } else {
            top = hovered ? 0x835D646A : 0x6651585E;
            bottom = hovered ? 0x7A30363C : 0x5D252B30;
        }
        roundedGradient(context, x, y, w, h, radius, top, bottom);
        rounded(context, x + 2, y + 1, w - 4, Math.max(2, h / 4),
                Math.max(2, radius - 2), hovered ? 0x22FFFFFF : 0x16FFFFFF);
        stroke(context, x, y, w, h, radius,
                active ? 0x73FFFFFF : hovered ? 0x62FFFFFF : 0x3CFFFFFF);
        topLine(context, x, y, w, radius, hovered ? 0x6CFFFFFF : 0x42FFFFFF);
    }

    static void card(DrawContext context, int x, int y, int w, int h, int radius, boolean hovered) {
        if (lowPower()) {
            rounded(context, x, y, w, h, radius, hovered ? 0xCE252B30 : 0xB91B2024);
            stroke(context, x, y, w, h, radius, hovered ? 0x46FFFFFF : 0x28FFFFFF);
            return;
        }
        rounded(context, x - 1, y + 2, w + 2, h + 1, radius + 1, 0x30000000);
        roundedGradient(context, x, y, w, h, radius,
                hovered ? 0x72383E44 : 0x5831373C,
                hovered ? 0x8F1C2126 : 0x77191E22);
        rounded(context, x + 2, y + 1, w - 4, Math.max(3, h / 5),
                Math.max(2, radius - 2), hovered ? 0x18FFFFFF : 0x0EFFFFFF);
        stroke(context, x, y, w, h, radius, hovered ? 0x52FFFFFF : 0x2EFFFFFF);
        topLine(context, x, y, w, radius, hovered ? 0x56FFFFFF : 0x32FFFFFF);
    }

    static void iconWell(DrawContext context, int x, int y, int size, boolean hovered) {
        if (lowPower()) {
            rounded(context, x, y, size, size, size / 2, hovered ? 0x3AFFFFFF : 0x20FFFFFF);
            stroke(context, x, y, size, size, size / 2, hovered ? 0x52FFFFFF : 0x32FFFFFF);
            return;
        }
        roundedGradient(context, x, y, size, size, size / 2,
                hovered ? 0x52FFFFFF : 0x2EFFFFFF,
                hovered ? 0x1CFFFFFF : 0x0AFFFFFF);
        stroke(context, x, y, size, size, size / 2,
                hovered ? 0x68FFFFFF : 0x3AFFFFFF);
    }

    static void toggle(DrawContext context, int x, int y, int w, int h, boolean enabled, boolean hovered) {
        int radius = h / 2;
        roundedGradient(context, x, y, w, h, radius,
                enabled ? (hovered ? 0xD967B574 : 0xC558A565)
                        : (hovered ? 0x78575D62 : 0x62484E53),
                enabled ? (hovered ? 0xC3418B4E : 0xB83B8047)
                        : (hovered ? 0x6C3C4247 : 0x58353A3F));
        stroke(context, x, y, w, h, radius,
                enabled ? 0x75E2F5E6 : hovered ? 0x5CFFFFFF : 0x36FFFFFF);

        int knob = h - 4;
        int knobX = enabled ? x + w - knob - 2 : x + 2;
        roundedGradient(context, knobX, y + 2, knob, knob, knob / 2,
                0xFFFFFFFF, 0xFFD8DDE0);
    }

    static void chip(DrawContext context, int x, int y, int w, int h, int color) {
        rounded(context, x, y, w, h, h / 2, color);
        stroke(context, x, y, w, h, h / 2, 0x2FFFFFFF);
    }

    static void stroke(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        if (w < 3 || h < 3) return;
        int r = Math.max(1, Math.min(radius, Math.min(w, h) / 2));
        int inset = Math.max(1, r / 2);
        context.fill(x + inset, y, x + w - inset, y + 1, color);
        context.fill(x + inset, y + h - 1, x + w - inset, y + h, color);
        context.fill(x, y + inset, x + 1, y + h - inset, color);
        context.fill(x + w - 1, y + inset, x + w, y + h - inset, color);
        // Small corner bridges keep the outline visually continuous.
        context.fill(x + 1, y + inset / 2, x + inset, y + inset / 2 + 1, color);
        context.fill(x + w - inset, y + inset / 2, x + w - 1, y + inset / 2 + 1, color);
        context.fill(x + 1, y + h - inset / 2 - 1, x + inset, y + h - inset / 2, color);
        context.fill(x + w - inset, y + h - inset / 2 - 1, x + w - 1, y + h - inset / 2, color);
    }

    static void shadow(DrawContext context, int x, int y, int w, int h, int radius, int strength) {
        int alpha = Math.max(20, Math.min(75, 20 + strength * 7));
        rounded(context, x - 2, y + 3, w + 4, h + 2, radius + 2, alpha << 24);
    }

    static void vignette(DrawContext context, int width, int height) {
        int edge = Math.max(18, Math.min(70, width / 12));
        for (int i = 0; i < 6; i++) {
            int x = i * edge / 6;
            int a = 24 - i * 3;
            int color = a << 24;
            context.fill(x, 0, x + edge / 6 + 1, height, color);
            context.fill(width - x - edge / 6 - 1, 0, width - x, height, color);
        }
    }

    private static boolean lowPower() {
        return ModuleManager.enabledRaw("low_power_ui");
    }

    private static void topLine(DrawContext context, int x, int y, int w, int radius, int color) {
        int inset = Math.max(3, radius);
        if (w > inset * 2) context.fill(x + inset, y + 1, x + w - inset, y + 2, color);
    }
}
