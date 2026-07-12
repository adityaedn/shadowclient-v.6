package com.shadowclient.screen;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Blueprint-matched home screen with lightweight hover and visibility animations.
 *
 * The background remains completely sharp. Interactive controls are rendered as
 * separate textures, allowing them to fade and slide without any framebuffer
 * blur, shader pass, or per-frame image processing.
 */
public final class ShadowHomeScreen extends Screen {
    private static final int DESIGN_W = 1536;
    private static final int DESIGN_H = 864;

    private static final Identifier BACKGROUND = gui("home_background.png");
    private static final Identifier STATIC_OVERLAY = home("blueprint_static_overlay.png");
    private static final Identifier VERSION_LABEL = home("version.png");

    private static final int HOVER_FRAME_COUNT = 9;
    private static final Identifier[] HOVER_MAIN_FRAMES = hoverFrames("main");
    private static final Identifier[] HOVER_UTILITY_FRAMES = hoverFrames("utility");

    private static final Identifier STORE_TOAST = home("toast_store.png");
    private static final Identifier INFO_TOAST = home("toast_info.png");

    private static final Identifier TOGGLE_VISIBLE = home("visibility_visible.png");
    private static final Identifier TOGGLE_VISIBLE_HOVER = home("visibility_visible_hover.png");
    private static final Identifier TOGGLE_HIDDEN = home("visibility_hidden.png");
    private static final Identifier TOGGLE_HIDDEN_HOVER = home("visibility_hidden_hover.png");

    private static final int TOGGLE_X = 24;
    private static final int TOGGLE_Y = 24;
    private static final int TOGGLE_W = 60;
    private static final int TOGGLE_H = 50;
    private static final int TOGGLE_TEXTURE_W = 96;
    private static final int TOGGLE_TEXTURE_H = 80;

    private static final float CONTROLS_SHOW_SPEED = 7.2F;
    private static final float CONTROLS_HIDE_SPEED = 6.4F;
    private static final float TOGGLE_HOVER_SPEED = 8.5F;

    private static boolean vanillaTitleAllowed;
    private static boolean rememberedControlsVisible = true;

    private final List<HomeButton> mainButtons = new ArrayList<>();
    private final List<HomeButton> utilityButtons = new ArrayList<>();

    private float uiScale;
    private int uiOffsetX;
    private int uiOffsetY;
    private Toast toast = Toast.NONE;
    private long toastUntilMs;
    private long lastAnimationNanos;

    private boolean controlsVisible = rememberedControlsVisible;
    private float controlsVisibility = controlsVisible ? 1.0F : 0.0F;
    private float toggleHoverAnimation;
    private Supplier<SkinTextures> accountSkinSupplier;

    public ShadowHomeScreen() {
        super(Text.literal("Shadow Client"));
    }

    public static boolean isVanillaTitleAllowed() {
        return vanillaTitleAllowed;
    }

    public static void clearVanillaTitleAllowance() {
        vanillaTitleAllowed = false;
    }

    @Override
    protected void init() {
        uiScale = Math.min(width / (float) DESIGN_W, height / (float) DESIGN_H);
        uiOffsetX = Math.round((width - DESIGN_W * uiScale) / 2.0F);
        uiOffsetY = Math.round((height - DESIGN_H * uiScale) / 2.0F);

        accountSkinSupplier = client == null
                ? null
                : client.getSkinProvider().supplySkinTextures(client.getGameProfile(), true);

        mainButtons.clear();
        utilityButtons.clear();

        mainButtons.add(new HomeButton(
                563, 329, 409, 52,
                home("runtime_singleplayer.png"), 409, 52,
                HOVER_MAIN_FRAMES, 409, 52,
                Action.SINGLEPLAYER
        ));
        mainButtons.add(new HomeButton(
                563, 385, 409, 52,
                home("runtime_multiplayer.png"), 409, 52,
                HOVER_MAIN_FRAMES, 409, 52,
                Action.MULTIPLAYER
        ));
        mainButtons.add(new HomeButton(
                563, 441, 409, 52,
                home("runtime_store.png"), 409, 52,
                HOVER_MAIN_FRAMES, 409, 52,
                Action.STORE
        ));
        mainButtons.add(new HomeButton(
                563, 497, 409, 52,
                home("runtime_options.png"), 409, 52,
                HOVER_MAIN_FRAMES, 409, 52,
                Action.SETTINGS
        ));

        utilityButtons.add(new HomeButton(
                587, 555, 59, 50,
                home("runtime_discord.png"), 59, 50,
                HOVER_UTILITY_FRAMES, 59, 50,
                Action.INFO
        ));
        utilityButtons.add(new HomeButton(
                662, 555, 59, 50,
                home("runtime_website.png"), 59, 50,
                HOVER_UTILITY_FRAMES, 59, 50,
                Action.INFO
        ));
        utilityButtons.add(new HomeButton(
                737, 555, 59, 50,
                home("runtime_github.png"), 59, 50,
                HOVER_UTILITY_FRAMES, 59, 50,
                Action.INFO
        ));
        utilityButtons.add(new HomeButton(
                812, 555, 59, 50,
                home("runtime_settings.png"), 59, 50,
                HOVER_UTILITY_FRAMES, 59, 50,
                Action.INFO
        ));
        utilityButtons.add(new HomeButton(
                887, 555, 59, 50,
                home("runtime_info.png"), 59, 50,
                HOVER_UTILITY_FRAMES, 59, 50,
                Action.INFO
        ));

        lastAnimationNanos = System.nanoTime();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        drawFullScreenTexture(context, BACKGROUND, DESIGN_W, DESIGN_H);
        drawDesignTexture(context, STATIC_OVERLAY, 0, 0, DESIGN_W, DESIGN_H, DESIGN_W, DESIGN_H);
        drawDesignTexture(context, VERSION_LABEL, 698, 301, 140, 32, 140, 32);

        float animationDelta = animationDeltaSeconds();
        updateControlsVisibility(animationDelta);
        drawHomeControls(context, mouseX, mouseY, animationDelta);

        drawLiveAccount(context);
        drawToast(context);
        drawVisibilityToggle(context, mouseX, mouseY, animationDelta);
    }

    private void updateControlsVisibility(float deltaSeconds) {
        float target = controlsVisible ? 1.0F : 0.0F;
        float speed = controlsVisible ? CONTROLS_SHOW_SPEED : CONTROLS_HIDE_SPEED;
        controlsVisibility = approach(controlsVisibility, target, deltaSeconds * speed);
        if (Math.abs(target - controlsVisibility) < 0.002F) {
            controlsVisibility = target;
        }
    }

    private void drawHomeControls(
            DrawContext context,
            int mouseX,
            int mouseY,
            float deltaSeconds
    ) {
        float visibility = eased(controlsVisibility);
        if (visibility <= 0.002F) {
            for (HomeButton button : mainButtons) {
                button.updateAnimation(false, deltaSeconds);
            }
            for (HomeButton button : utilityButtons) {
                button.updateAnimation(false, deltaSeconds);
            }
            return;
        }

        boolean allowHover = controlsVisible && controlsVisibility >= 0.92F;
        int mainSlideY = Math.round((1.0F - visibility) * 14.0F);
        int utilitySlideY = Math.round((1.0F - visibility) * 10.0F);

        for (HomeButton button : mainButtons) {
            drawAnimatedButton(
                    context,
                    button,
                    mouseX,
                    mouseY,
                    deltaSeconds,
                    allowHover,
                    visibility,
                    mainSlideY
            );
        }

        for (HomeButton button : utilityButtons) {
            drawAnimatedButton(
                    context,
                    button,
                    mouseX,
                    mouseY,
                    deltaSeconds,
                    allowHover,
                    visibility,
                    utilitySlideY
            );
        }
    }

    private void drawAnimatedButton(
            DrawContext context,
            HomeButton button,
            int mouseX,
            int mouseY,
            float deltaSeconds,
            boolean allowHover,
            float visibility,
            int slideY
    ) {
        boolean hovered = allowHover
                && button.contains(mouseX, mouseY, uiScale, uiOffsetX, uiOffsetY, slideY);
        button.updateAnimation(hovered, deltaSeconds);

        drawDesignTextureAlphaFull(
                context,
                button.baseTexture(),
                button.x(),
                button.y() + slideY,
                button.w(),
                button.h(),
                button.baseTextureW(),
                button.baseTextureH(),
                visibility
        );

        int frame = Math.min(
                HOVER_FRAME_COUNT - 1,
                Math.max(0, Math.round(button.easedAnimation() * (HOVER_FRAME_COUNT - 1)))
        );
        if (frame == 0) {
            return;
        }

        drawDesignTextureAlphaFull(
                context,
                button.hoverFrames()[frame],
                button.x(),
                button.y() + slideY,
                button.w(),
                button.h(),
                button.hoverTextureW(),
                button.hoverTextureH(),
                visibility
        );
    }

    private void drawVisibilityToggle(
            DrawContext context,
            int mouseX,
            int mouseY,
            float deltaSeconds
    ) {
        boolean hovered = toggleContains(mouseX, mouseY);
        toggleHoverAnimation = approach(
                toggleHoverAnimation,
                hovered ? 1.0F : 0.0F,
                deltaSeconds * TOGGLE_HOVER_SPEED
        );

        Identifier base = controlsVisible ? TOGGLE_VISIBLE : TOGGLE_HIDDEN;
        Identifier hover = controlsVisible ? TOGGLE_VISIBLE_HOVER : TOGGLE_HIDDEN_HOVER;

        drawDesignTextureAlphaFull(
                context,
                base,
                TOGGLE_X,
                TOGGLE_Y,
                TOGGLE_W,
                TOGGLE_H,
                TOGGLE_TEXTURE_W,
                TOGGLE_TEXTURE_H,
                1.0F
        );

        float hoverAlpha = eased(toggleHoverAnimation);
        if (hoverAlpha > 0.002F) {
            drawDesignTextureAlphaFull(
                    context,
                    hover,
                    TOGGLE_X,
                    TOGGLE_Y,
                    TOGGLE_W,
                    TOGGLE_H,
                    TOGGLE_TEXTURE_W,
                    TOGGLE_TEXTURE_H,
                    hoverAlpha
            );
        }
    }

    private float animationDeltaSeconds() {
        long now = System.nanoTime();
        if (lastAnimationNanos == 0L) {
            lastAnimationNanos = now;
            return 0.0F;
        }
        float seconds = Math.min(0.05F, (now - lastAnimationNanos) / 1_000_000_000.0F);
        lastAnimationNanos = now;
        return Math.max(0.0F, seconds);
    }

    private static float approach(float current, float target, float amount) {
        float clamped = Math.max(0.0F, Math.min(1.0F, amount));
        return current + (target - current) * clamped;
    }

    private static float eased(float value) {
        float p = Math.max(0.0F, Math.min(1.0F, value));
        return p * p * (3.0F - 2.0F * p);
    }

    private void drawLiveAccount(DrawContext context) {
        if (client == null) return;
        String username = client.getSession().getUsername();
        if (username == null || username.isBlank()) username = "Player";

        int designX = 20;
        int designY = 798;
        int designH = 48;
        int designW = Math.max(154, Math.min(238, 58 + textRenderer.getWidth(username) * 2));
        int x = uiOffsetX + Math.round(designX * uiScale);
        int y = uiOffsetY + Math.round(designY * uiScale);
        int w = Math.max(1, Math.round(designW * uiScale));
        int h = Math.max(1, Math.round(designH * uiScale));
        int radius = Math.max(5, Math.round(18 * uiScale));
        GlassUi.panel(context, x, y, w, h, radius, false);

        int iconSize = Math.max(12, Math.round(24 * uiScale));
        int iconX = x + Math.max(7, Math.round(12 * uiScale));
        int iconY = y + (h - iconSize) / 2;
        GlassUi.iconWell(context, iconX, iconY, iconSize, false);
        boolean skinDrawn = false;
        if (accountSkinSupplier != null) {
            try {
                SkinTextures textures = accountSkinSupplier.get();
                if (textures != null) {
                    int faceInset = Math.max(2, Math.round(3 * uiScale));
                    PlayerSkinDrawer.draw(context, textures,
                            iconX + faceInset, iconY + faceInset,
                            Math.max(8, iconSize - faceInset * 2));
                    skinDrawn = true;
                }
            } catch (RuntimeException ignored) {
                // The account name still renders if skin loading is unavailable.
            }
        }
        if (!skinDrawn) {
            int head = Math.max(4, iconSize / 4);
            int cx = iconX + iconSize / 2;
            int cy = iconY + iconSize / 2;
            GlassUi.rounded(context, cx - head / 2, cy - head, head, head, head / 2, 0xFFE8ECEF);
            GlassUi.rounded(context, cx - head, cy + 1, head * 2, Math.max(3, head - 1), head / 2, 0xFFE8ECEF);
        }

        int textX = iconX + iconSize + Math.max(6, Math.round(9 * uiScale));
        int textY = y + (h - 8) / 2;
        context.drawTextWithShadow(textRenderer, username, textX, textY, 0xFFF1F3F4);
    }

    private void drawToast(DrawContext context) {
        if (toast == Toast.NONE || System.currentTimeMillis() >= toastUntilMs) {
            toast = Toast.NONE;
            return;
        }
        if (controlsVisibility < 0.55F) {
            return;
        }

        if (toast == Toast.STORE) {
            drawDesignTexture(context, STORE_TOAST, 603, 642, 330, 44, 660, 88);
        } else {
            drawDesignTexture(context, INFO_TOAST, 563, 642, 410, 44, 820, 88);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() != 0) {
            return false;
        }

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();

        if (toggleContains(mouseX, mouseY)) {
            controlsVisible = !controlsVisible;
            rememberedControlsVisible = controlsVisible;
            toast = Toast.NONE;
            return true;
        }

        if (!controlsVisible || controlsVisibility < 0.92F) {
            return false;
        }

        for (HomeButton button : mainButtons) {
            if (button.contains(mouseX, mouseY, uiScale, uiOffsetX, uiOffsetY, 0)) {
                perform(button.action());
                return true;
            }
        }
        for (HomeButton button : utilityButtons) {
            if (button.contains(mouseX, mouseY, uiScale, uiOffsetX, uiOffsetY, 0)) {
                perform(button.action());
                return true;
            }
        }
        return false;
    }

    private boolean toggleContains(int mouseX, int mouseY) {
        int left = uiOffsetX + Math.round(TOGGLE_X * uiScale);
        int top = uiOffsetY + Math.round(TOGGLE_Y * uiScale);
        int right = uiOffsetX + Math.round((TOGGLE_X + TOGGLE_W) * uiScale);
        int bottom = uiOffsetY + Math.round((TOGGLE_Y + TOGGLE_H) * uiScale);
        return mouseX >= left && mouseX < right && mouseY >= top && mouseY < bottom;
    }

    private void perform(Action action) {
        if (client == null) {
            return;
        }

        switch (action) {
            case SINGLEPLAYER -> client.setScreen(new SelectWorldScreen(this));
            case MULTIPLAYER -> client.setScreen(new MultiplayerScreen(this));
            case SETTINGS -> client.setScreen(new OptionsScreen(this, client.options));
            case STORE -> showToast(Toast.STORE);
            case INFO -> showToast(Toast.INFO);
        }
    }

    private void showToast(Toast next) {
        toast = next;
        toastUntilMs = System.currentTimeMillis() + 2800L;
    }

    private void drawFullScreenTexture(
            DrawContext context,
            Identifier texture,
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

    private void drawDesignTexture(
            DrawContext context,
            Identifier texture,
            int designX,
            int designY,
            int designW,
            int designH,
            int textureW,
            int textureH
    ) {
        int x = uiOffsetX + Math.round(designX * uiScale);
        int y = uiOffsetY + Math.round(designY * uiScale);
        int w = Math.max(1, Math.round(designW * uiScale));
        int h = Math.max(1, Math.round(designH * uiScale));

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

    private void drawDesignTextureAlphaFull(
            DrawContext context,
            Identifier texture,
            int designX,
            int designY,
            int designW,
            int designH,
            int textureW,
            int textureH,
            float alpha
    ) {
        int x = uiOffsetX + Math.round(designX * uiScale);
        int y = uiOffsetY + Math.round(designY * uiScale);
        int w = Math.max(1, Math.round(designW * uiScale));
        int h = Math.max(1, Math.round(designH * uiScale));
        int alphaByte = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        int color = (alphaByte << 24) | 0x00FFFFFF;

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
                textureH,
                color
        );
    }

    private void drawDesignTextureRegion(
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
            int textureH
    ) {
        int x = uiOffsetX + Math.round(designX * uiScale);
        int y = uiOffsetY + Math.round(designY * uiScale);
        int w = Math.max(1, Math.round(designW * uiScale));
        int h = Math.max(1, Math.round(designH * uiScale));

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

    private static Identifier[] hoverFrames(String group) {
        Identifier[] frames = new Identifier[HOVER_FRAME_COUNT];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = home("hover/" + group + "/frame_" + i + ".png");
        }
        return frames;
    }

    private static Identifier gui(String path) {
        return Identifier.of("shadowclient", "textures/gui/" + path);
    }

    private static Identifier home(String path) {
        return Identifier.of("shadowclient", "textures/gui/home/" + path);
    }

    private enum Action {
        SINGLEPLAYER,
        MULTIPLAYER,
        STORE,
        SETTINGS,
        INFO
    }

    private enum Toast {
        NONE,
        STORE,
        INFO
    }

    private static final class HomeButton {
        private static final float HOVER_IN_SPEED = 7.5F;
        private static final float HOVER_OUT_SPEED = 6.0F;

        private final int x;
        private final int y;
        private final int w;
        private final int h;
        private final Identifier baseTexture;
        private final int baseTextureW;
        private final int baseTextureH;
        private final Identifier[] hoverFrames;
        private final int hoverTextureW;
        private final int hoverTextureH;
        private final Action action;
        private float animation;

        HomeButton(
                int x,
                int y,
                int w,
                int h,
                Identifier baseTexture,
                int baseTextureW,
                int baseTextureH,
                Identifier[] hoverFrames,
                int hoverTextureW,
                int hoverTextureH,
                Action action
        ) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.baseTexture = baseTexture;
            this.baseTextureW = baseTextureW;
            this.baseTextureH = baseTextureH;
            this.hoverFrames = hoverFrames;
            this.hoverTextureW = hoverTextureW;
            this.hoverTextureH = hoverTextureH;
            this.action = action;
        }

        void updateAnimation(boolean hovered, float deltaSeconds) {
            float target = hovered ? 1.0F : 0.0F;
            float speed = hovered ? HOVER_IN_SPEED : HOVER_OUT_SPEED;
            animation = approach(animation, target, deltaSeconds * speed);
            if (Math.abs(target - animation) < 0.002F) {
                animation = target;
            }
        }

        float easedAnimation() {
            return eased(animation);
        }

        boolean contains(
                int mouseX,
                int mouseY,
                float scale,
                int offsetX,
                int offsetY,
                int slideY
        ) {
            int left = offsetX + Math.round(x * scale);
            int top = offsetY + Math.round((y + slideY) * scale);
            int right = offsetX + Math.round((x + w) * scale);
            int bottom = offsetY + Math.round((y + slideY + h) * scale);
            return mouseX >= left && mouseX < right && mouseY >= top && mouseY < bottom;
        }

        int x() { return x; }
        int y() { return y; }
        int w() { return w; }
        int h() { return h; }
        Identifier baseTexture() { return baseTexture; }
        int baseTextureW() { return baseTextureW; }
        int baseTextureH() { return baseTextureH; }
        Identifier[] hoverFrames() { return hoverFrames; }
        int hoverTextureW() { return hoverTextureW; }
        int hoverTextureH() { return hoverTextureH; }
        Action action() { return action; }
    }
}
