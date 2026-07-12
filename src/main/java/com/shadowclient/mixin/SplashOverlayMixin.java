package com.shadowclient.mixin;

import com.shadowclient.compat.CompatibilityManager;
import com.shadowclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Phase 1 loading screen using the same approved grey-glass visual language as
 * the home screen. It fully covers the vanilla overlay at TAIL and never calls
 * the framebuffer blur API, so it cannot trigger the duplicate-blur crash.
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    private static final int DESIGN_W = 1536;
    private static final int DESIGN_H = 864;

    private static final Identifier BACKGROUND = loading("background.png");
    private static final Identifier OVERLAY = loading("blueprint_overlay.png");
    private static final Identifier PROGRESS_FILL = loading("blueprint_progress_fill.png");
    private static final Identifier STATUS_PREPARING = loading("blueprint_status_preparing.png");
    private static final Identifier STATUS_RESOURCES = loading("blueprint_status_resources.png");
    private static final Identifier STATUS_FINALIZING = loading("blueprint_status_finalizing.png");
    private static final Identifier DIGITS_WHITE = loading("digits_white.png");

    private static final int DIGIT_ATLAS_W = 672;
    private static final int DIGIT_ATLAS_H = 64;
    private static final int DIGIT_CELL_W = 48;
    private static final String DIGIT_CHARS = "0123456789-ms%";

    @Shadow private float progress;

    @Inject(method = "render", at = @At("TAIL"))
    private void shadowclient$renderLoading(
            DrawContext context,
            int mouseX,
            int mouseY,
            float deltaTicks,
            CallbackInfo ci
    ) {
        ModuleManager.init();
        if (!ModuleManager.enabled("custom_loading") || !CompatibilityManager.useCustomLoading()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        float scale = Math.min(width / (float) DESIGN_W, height / (float) DESIGN_H);
        int offsetX = Math.round((width - DESIGN_W * scale) / 2.0F);
        int offsetY = Math.round((height - DESIGN_H * scale) / 2.0F);

        drawFullScreenTexture(context, BACKGROUND, width, height, DESIGN_W, DESIGN_H);
        drawDesignTexture(
                context,
                OVERLAY,
                0,
                0,
                DESIGN_W,
                DESIGN_H,
                DESIGN_W,
                DESIGN_H,
                scale,
                offsetX,
                offsetY
        );

        float safeProgress = Math.max(0.0F, Math.min(1.0F, progress));
        Identifier status = safeProgress < 0.34F
                ? STATUS_PREPARING
                : safeProgress < 0.84F ? STATUS_RESOURCES : STATUS_FINALIZING;

        drawDesignTexture(
                context,
                status,
                548,
                451,
                440,
                42,
                440,
                42,
                scale,
                offsetX,
                offsetY
        );

        int filledDesignW = Math.max(0, Math.min(380, Math.round(380.0F * safeProgress)));
        if (filledDesignW > 0) {
            drawDesignTextureRegion(
                    context,
                    PROGRESS_FILL,
                    578,
                    496,
                    filledDesignW,
                    16,
                    0,
                    0,
                    filledDesignW,
                    16,
                    380,
                    16,
                    scale,
                    offsetX,
                    offsetY
            );
        }

        drawAtlasTextCentered(
                context,
                Math.round(safeProgress * 100.0F) + "%",
                768,
                527,
                DIGITS_WHITE,
                scale,
                offsetX,
                offsetY
        );
    }

    private static void drawAtlasTextCentered(
            DrawContext context,
            String value,
            int designCenterX,
            int designTop,
            Identifier atlas,
            float scale,
            int offsetX,
            int offsetY
    ) {
        int glyphW = 10;
        int glyphH = 14;
        int advance = 8;
        int totalW = value.isEmpty() ? 0 : (value.length() - 1) * advance + glyphW;
        int startX = designCenterX - totalW / 2;

        for (int i = 0; i < value.length(); i++) {
            int index = DIGIT_CHARS.indexOf(value.charAt(i));
            if (index < 0) {
                continue;
            }
            drawDesignTextureRegion(
                    context,
                    atlas,
                    startX + i * advance,
                    designTop,
                    glyphW,
                    glyphH,
                    index * DIGIT_CELL_W,
                    0,
                    DIGIT_CELL_W,
                    DIGIT_ATLAS_H,
                    DIGIT_ATLAS_W,
                    DIGIT_ATLAS_H,
                    scale,
                    offsetX,
                    offsetY
            );
        }
    }

    private static void drawFullScreenTexture(
            DrawContext context,
            Identifier texture,
            int width,
            int height,
            int textureW,
            int textureH
    ) {
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                0,
                0,
                0.0F,
                0.0F,
                width,
                height,
                textureW,
                textureH,
                textureW,
                textureH
        );
    }

    private static void drawDesignTexture(
            DrawContext context,
            Identifier texture,
            int designX,
            int designY,
            int designW,
            int designH,
            int textureW,
            int textureH,
            float scale,
            int offsetX,
            int offsetY
    ) {
        int x = offsetX + Math.round(designX * scale);
        int y = offsetY + Math.round(designY * scale);
        int w = Math.max(1, Math.round(designW * scale));
        int h = Math.max(1, Math.round(designH * scale));

        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                0.0F,
                0.0F,
                w,
                h,
                textureW,
                textureH,
                textureW,
                textureH
        );
    }

    private static void drawDesignTextureRegion(
            DrawContext context,
            Identifier texture,
            int designX,
            int designY,
            int designW,
            int designH,
            int u,
            int v,
            int regionW,
            int regionH,
            int textureW,
            int textureH,
            float scale,
            int offsetX,
            int offsetY
    ) {
        int x = offsetX + Math.round(designX * scale);
        int y = offsetY + Math.round(designY * scale);
        int w = Math.max(1, Math.round(designW * scale));
        int h = Math.max(1, Math.round(designH * scale));

        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                u,
                v,
                w,
                h,
                regionW,
                regionH,
                textureW,
                textureH
        );
    }

    private static Identifier loading(String path) {
        return Identifier.of("shadowclient", "textures/gui/loading/" + path);
    }
}
