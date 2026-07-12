package com.shadowclient.screen;

import com.shadowclient.config.ShadowConfig;
import com.shadowclient.module.ModuleCategory;
import com.shadowclient.module.ModuleManager;
import com.shadowclient.module.ShadowModule;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Compact Lunar-inspired MODS menu. Every visible card is internally implemented. */
public final class ShadowModulesScreen extends Screen {
    private static final Identifier BACKGROUND = Identifier.of("shadowclient", "textures/gui/home_background.png");
    private static final Identifier LOGO = Identifier.of("shadowclient", "textures/gui/logo.png");
    private static final Identifier ICONS = Identifier.of("shadowclient", "textures/gui/icons.png");

    private static final int PANEL_W = 460;
    private static final int PANEL_H = 270;
    private static final int HEADER_H = 40;
    private static final int FOOTER_H = 28;
    private static final int SIDEBAR_W = 104;
    private static final int CARD_GAP = 6;

    private static final Set<String> MOVEMENT_IDS = Set.of("toggle_sprint", "zoom", "speed", "direction");
    private static final Set<String> WORLD_IDS = Set.of("time_changer", "clear_weather", "day_counter", "chunk", "coordinates");

    private final Screen parent;
    private Filter selectedFilter;
    private String search = "";
    private int page;
    private TextFieldWidget searchBox;
    private ShadowModule hoveredModule;

    private final List<ClickRegion> clickRegions = new ArrayList<>();
    private final List<CardRegion> cardRegions = new ArrayList<>();

    public ShadowModulesScreen() {
        this(null, Filter.ALL);
    }

    public ShadowModulesScreen(Screen parent) {
        this(parent, Filter.ALL);
    }

    public ShadowModulesScreen(ModuleCategory category) {
        this(null, Filter.fromCategory(category));
    }

    private ShadowModulesScreen(Screen parent, Filter filter) {
        super(Text.literal("MODS"));
        this.parent = parent;
        this.selectedFilter = filter;
    }

    @Override
    protected void init() {
        int x = panelX();
        int y = panelY();
        int panelW = panelWidth();
        searchBox = new TextFieldWidget(textRenderer, x + panelW - 111, y + 13, 77, 15, Text.literal("Search modules"));
        searchBox.setPlaceholder(Text.literal("Search modules..."));
        searchBox.setDrawsBackground(false);
        searchBox.setTextShadow(true);
        searchBox.setMaxLength(40);
        searchBox.setText(search);
        searchBox.setChangedListener(value -> {
            search = value;
            page = 0;
        });
        addDrawableChild(searchBox);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        int x = panelX();
        int y = panelY();
        clickRegions.clear();
        cardRegions.clear();
        hoveredModule = null;

        if (client != null && client.world == null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, 0.0F, 0.0F,
                    width, height, 1536, 864, 1536, 864);
            context.fill(0, 0, width, height, 0x4A000000);
        } else {
            context.fill(0, 0, width, height, 0x3A000000);
        }

        GlassUi.panel(context, x, y, panelWidth(), panelHeight(), 15, true);
        drawHeader(context, mouseX, mouseY, x, y);
        drawSidebar(context, mouseX, mouseY, x, y);
        drawCards(context, mouseX, mouseY, x, y);
        drawFooter(context, mouseX, mouseY, x, y);
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private void drawHeader(DrawContext context, int mouseX, int mouseY, int x, int y) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x + 12, y + 7, 0.0F, 0.0F,
                26, 26, 128, 128, 128, 128);
        context.drawTextWithShadow(textRenderer, "MODS", x + 43, y + 16, 0xFFFFFFFF);

        int tabX = x + 70;
        for (TopTab tab : TopTab.values()) {
            int w = tab.width;
            boolean active = tab.matches(selectedFilter);
            boolean hover = inside(mouseX, mouseY, tabX, y + 10, w, 22);
            if (active || hover) GlassUi.button(context, tabX, y + 10, w, 22, 11, hover, active);
            context.drawCenteredTextWithShadow(textRenderer, tab.label, tabX + w / 2, y + 17,
                    active ? 0xFFFFFFFF : 0xFFC2C8CC);
            clickRegions.add(new ClickRegion(Action.TAB, tabX, y + 10, w, 22, tab, null));
            tabX += w + 2;
        }

        int panelW = panelWidth();
        int searchX = x + panelW - 119;
        boolean searchHover = inside(mouseX, mouseY, searchX, y + 10, 93, 22);
        GlassUi.button(context, searchX, y + 10, 93, 22, 11,
                searchHover || (searchBox != null && searchBox.isFocused()), false);
        drawIcon(context, Icon.MAGNIFIER, searchX + 78, y + 15, 11);

        int closeX = x + panelW - 22;
        boolean closeHover = inside(mouseX, mouseY, closeX, y + 12, 14, 14);
        if (closeHover) GlassUi.button(context, closeX, y + 12, 14, 14, 7, true, false);
        context.drawCenteredTextWithShadow(textRenderer, "×", closeX + 7, y + 15, 0xFFE9ECEE);
        clickRegions.add(new ClickRegion(Action.CLOSE, closeX, y + 12, 14, 14, null, null));
        context.fill(x + 10, y + HEADER_H - 1, x + panelW - 10, y + HEADER_H, 0x2FFFFFFF);
    }

    private void drawSidebar(DrawContext context, int mouseX, int mouseY, int x, int y) {
        int rowX = x + 10;
        int rowY = y + HEADER_H + 7;
        int rowW = SIDEBAR_W - 18;
        int safeY = y + panelHeight() - 59;
        int rowStep = Math.max(16, Math.min(20, (safeY - rowY - 4) / Filter.values().length));
        int rowH = Math.max(14, rowStep - 2);
        for (Filter filter : Filter.values()) {
            boolean active = selectedFilter == filter;
            boolean hover = inside(mouseX, mouseY, rowX, rowY, rowW, rowH);
            if (active || hover) GlassUi.button(context, rowX, rowY, rowW, rowH, Math.max(7, rowH / 2), hover, active);
            drawIcon(context, filter.icon, rowX + 7, rowY + Math.max(2, (rowH - 10) / 2), 10);
            int textY = rowY + Math.max(3, (rowH - 8) / 2);
            context.drawTextWithShadow(textRenderer, filter.label, rowX + 22, textY,
                    active ? 0xFFFFFFFF : 0xFFC4CACE);
            String count = Integer.toString(filterModules(filter, "").size());
            context.drawText(textRenderer, count, rowX + rowW - textRenderer.getWidth(count) - 7,
                    textY, active ? 0xFFE6E9EB : 0xFF899197, false);
            clickRegions.add(new ClickRegion(Action.FILTER, rowX, rowY, rowW, rowH, null, filter));
            rowY += rowStep;
        }

        boolean safe = ModuleManager.enabledRaw("safe_mode");
        boolean hover = inside(mouseX, mouseY, rowX, safeY, rowW, 23);
        GlassUi.panel(context, rowX, safeY, rowW, 23, 11, false);
        drawIcon(context, Icon.SHIELD, rowX + 7, safeY + 5, 12);
        context.drawTextWithShadow(textRenderer, "Safe Mode", rowX + 23, safeY + 7, 0xFFE2E6E8);
        GlassUi.toggle(context, rowX + rowW - 27, safeY + 6, 20, 11, safe, hover);
        clickRegions.add(new ClickRegion(Action.SAFE_MODE, rowX, safeY, rowW, 23, null, null));

        int hudY = safeY + 27;
        boolean hudHover = inside(mouseX, mouseY, rowX, hudY, rowW, 23);
        GlassUi.button(context, rowX, hudY, rowW, 23, 11, hudHover, false);
        context.drawCenteredTextWithShadow(textRenderer, "HUD Editor", rowX + rowW / 2, hudY + 7, 0xFFE9ECEE);
        clickRegions.add(new ClickRegion(Action.HUD_EDITOR, rowX, hudY, rowW, 23, null, null));
    }

    private void drawCards(DrawContext context, int mouseX, int mouseY, int x, int y) {
        List<ShadowModule> modules = filterModules(selectedFilter, search);
        int perPage = 8;
        int pages = Math.max(1, (modules.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int contentX = x + SIDEBAR_W;
        int contentY = y + HEADER_H + 7;
        int contentW = panelWidth() - SIDEBAR_W - 10;
        int cardW = (contentW - CARD_GAP * 3) / 4;
        int cardH = Math.max(72,
                (panelHeight() - HEADER_H - FOOTER_H - 20 - CARD_GAP) / 2);
        int start = page * perPage;
        int end = Math.min(modules.size(), start + perPage);

        for (int i = start; i < end; i++) {
            ShadowModule module = modules.get(i);
            int local = i - start;
            int col = local % 4;
            int row = local / 4;
            int cardX = contentX + col * (cardW + CARD_GAP);
            int cardY = contentY + row * (cardH + CARD_GAP);
            drawCard(context, mouseX, mouseY, module, cardX, cardY, cardW, cardH);
        }

        if (modules.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, "No internal modules match",
                    contentX + contentW / 2, contentY + 85, 0xFFA7AFB4);
        }
    }

    private void drawCard(DrawContext context, int mouseX, int mouseY, ShadowModule module,
                          int x, int y, int w, int h) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        if (hover) hoveredModule = module;
        GlassUi.card(context, x, y, w, h, 11, hover);
        drawRiskDot(context, module, x + 8, y + 8);
        drawIcon(context, Icon.STAR, x + w - 15, y + 5, 9);
        drawIcon(context, iconFor(module), x + (w - 20) / 2, y + 12, 20);
        context.drawCenteredTextWithShadow(textRenderer, fit(module.name(), w - 8), x + w / 2, y + 39, 0xFFF2F3F4);
        context.drawCenteredTextWithShadow(textRenderer, module.category().displayName(), x + w / 2, y + 51, 0xFF8F979D);

        int buttonY = y + h - 20;
        int optionsW = (w - 13) / 2;
        int stateW = w - 9 - optionsW;
        int optionsX = x + 4;
        int stateX = optionsX + optionsW + 5;
        boolean optionsHover = inside(mouseX, mouseY, optionsX, buttonY, optionsW, 16);
        boolean stateHover = inside(mouseX, mouseY, stateX, buttonY, stateW, 16);
        GlassUi.button(context, optionsX, buttonY, optionsW, 16, 8, optionsHover, false);
        context.drawCenteredTextWithShadow(textRenderer, "Options", optionsX + optionsW / 2, buttonY + 5, 0xFFE0E4E6);
        if (module.enabled()) {
            GlassUi.roundedGradient(context, stateX, buttonY, stateW, 16, 8, 0xCD63B270, 0xB93A8248);
            GlassUi.stroke(context, stateX, buttonY, stateW, 16, 8, 0x6FE6F4E8);
        } else {
            GlassUi.button(context, stateX, buttonY, stateW, 16, 8, stateHover, false);
        }
        context.drawCenteredTextWithShadow(textRenderer, module.enabled() ? "Enabled" : "Off",
                stateX + stateW / 2, buttonY + 5, module.enabled() ? 0xFFFFFFFF : 0xFFD9DDE0);
        cardRegions.add(new CardRegion(module, optionsX, buttonY, optionsW, 16, stateX, stateW));
    }

    private void drawFooter(DrawContext context, int mouseX, int mouseY, int x, int y) {
        int footerY = y + panelHeight() - FOOTER_H;
        context.fill(x + SIDEBAR_W, footerY, x + panelWidth() - 10, footerY + 1, 0x25FFFFFF);
        String description = hoveredModule == null
                ? "All visible modules work with Shadow Client + Fabric API only."
                : hoveredModule.description();
        context.drawText(textRenderer, fit(description, panelWidth() - SIDEBAR_W - 110),
                x + SIDEBAR_W, footerY + 9, 0xFF90989E, false);

        List<ShadowModule> modules = filterModules(selectedFilter, search);
        int pages = Math.max(1, (modules.size() + 7) / 8);
        int pageX = x + panelWidth() - 86;
        boolean prev = page > 0;
        boolean next = page + 1 < pages;
        pageButton(context, mouseX, mouseY, pageX, footerY + 5, "‹", prev, Action.PREV);
        context.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + pages, pageX + 42, footerY + 10, 0xFFC5CACE);
        pageButton(context, mouseX, mouseY, pageX + 64, footerY + 5, "›", next, Action.NEXT);
    }

    private void pageButton(DrawContext context, int mouseX, int mouseY, int x, int y,
                            String label, boolean active, Action action) {
        boolean hover = active && inside(mouseX, mouseY, x, y, 20, 18);
        GlassUi.button(context, x, y, 20, 18, 9, hover, false);
        context.drawCenteredTextWithShadow(textRenderer, label, x + 10, y + 5,
                active ? 0xFFE9ECEE : 0xFF626A70);
        if (active) clickRegions.add(new ClickRegion(action, x, y, 20, 18, null, null));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (click.button() != 0) return false;
        int mx = (int) click.x();
        int my = (int) click.y();

        for (CardRegion card : cardRegions) {
            if (inside(mx, my, card.optionsX, card.y, card.optionsW, card.h)) {
                if (client != null) client.setScreen(new ShadowModuleSettingsScreen(this, card.module));
                return true;
            }
            if (inside(mx, my, card.stateX, card.y, card.stateW, card.h)) {
                if (ModuleManager.toggle(card.module)) ShadowConfig.save();
                return true;
            }
        }

        for (ClickRegion region : clickRegions) {
            if (!inside(mx, my, region.x, region.y, region.w, region.h)) continue;
            switch (region.action) {
                case CLOSE -> close();
                case TAB -> {
                    if (region.tab == TopTab.SETTINGS) {
                        if (client != null) client.setScreen(new ShadowClientSettingsScreen(this));
                    } else {
                        selectedFilter = region.tab.filter;
                        page = 0;
                    }
                }
                case FILTER -> {
                    selectedFilter = region.filter;
                    page = 0;
                }
                case SAFE_MODE -> {
                    ShadowModule safe = ModuleManager.get("safe_mode");
                    if (safe != null) ModuleManager.toggle(safe);
                    ShadowConfig.save();
                }
                case HUD_EDITOR -> {
                    if (client != null) client.setScreen(new ShadowHudEditorScreen(this));
                }
                case PREV -> page--;
                case NEXT -> page++;
            }
            return true;
        }
        return false;
    }

    @Override
    public void close() {
        ShadowConfig.save();
        if (client != null) client.setScreen(parent);
    }

    private List<ShadowModule> filterModules(Filter filter, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return ModuleManager.modules().stream()
                .filter(ShadowModule::implemented)
                .filter(filter::matches)
                .filter(module -> normalized.isEmpty()
                        || module.name().toLowerCase(Locale.ROOT).contains(normalized)
                        || module.description().toLowerCase(Locale.ROOT).contains(normalized))
                .toList();
    }

    private Icon iconFor(ShadowModule module) {
        String id = module.id();
        if (id.equals("fps") || id.contains("memory")) return Icon.MONITOR;
        if (id.contains("ping") || id.contains("server") || id.contains("performance")) return Icon.BARS;
        if (id.contains("coordinate") || id.contains("chunk")) return Icon.PIN;
        if (id.contains("clock") || id.contains("timer") || id.contains("day")) return Icon.CLOCK;
        if (id.contains("cps")) return Icon.MOUSE;
        if (id.contains("keystrokes")) return Icon.KEYS;
        if (id.contains("armor") || id.contains("health")) return Icon.SHIELD;
        if (id.contains("potion")) return Icon.POTION;
        if (id.contains("reach") || id.contains("crosshair") || id.contains("target")) return Icon.TARGET;
        if (id.contains("zoom")) return Icon.MAGNIFIER;
        if (id.contains("sprint") || id.contains("speed")) return Icon.RUNNER;
        return switch (module.category()) {
            case PVP -> Icon.TARGET;
            case VISUALS -> Icon.STAR;
            case HUD -> Icon.MONITOR;
            case UTILITY -> Icon.GEAR;
            case PERFORMANCE -> Icon.BARS;
        };
    }

    private void drawIcon(DrawContext context, Icon icon, int x, int y, int size) {
        int u = (icon.index % 5) * 64;
        int v = (icon.index / 5) * 64;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, ICONS, x, y, u, v, size, size, 64, 64, 320, 256);
    }

    private void drawRiskDot(DrawContext context, ShadowModule module, int x, int y) {
        int color = switch (module.risk()) {
            case SAFE -> 0xFF70CF7B;
            case CAUTION -> 0xFFD8AA61;
            case BLOCKED_MULTIPLAYER -> 0xFFD47777;
        };
        GlassUi.rounded(context, x - 2, y - 2, 4, 4, 2, color);
    }

    private String fit(String text, int maxWidth) {
        if (textRenderer.getWidth(text) <= maxWidth) return text;
        String value = text;
        while (!value.isEmpty() && textRenderer.getWidth(value + "...") > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "...";
    }

    private int panelWidth() { return Math.max(420, Math.min(PANEL_W, width - 14)); }
    private int panelHeight() { return Math.max(238, Math.min(PANEL_H, height - 14)); }
    private int panelX() { return (width - panelWidth()) / 2; }
    private int panelY() { return (height - panelHeight()) / 2; }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private enum Action { CLOSE, TAB, FILTER, SAFE_MODE, HUD_EDITOR, PREV, NEXT }

    private enum Icon {
        GRID(2), GEAR(3), GLOBE(5), MONITOR(8), BARS(9), PIN(10), CLOCK(11),
        MOUSE(12), KEYS(13), SHIELD(14), POTION(15), TARGET(16), MAGNIFIER(17),
        RUNNER(18), STAR(19);
        private final int index;
        Icon(int index) { this.index = index; }
    }

    private enum Filter {
        ALL("All Modules", Icon.GRID),
        COMBAT("Combat", Icon.TARGET),
        MOVEMENT("Movement", Icon.RUNNER),
        VISUALS("Visuals", Icon.STAR),
        HUD("HUD", Icon.MONITOR),
        UTILITY("Utility", Icon.GEAR),
        PERFORMANCE("Performance", Icon.BARS),
        WORLD("World", Icon.GLOBE);

        private final String label;
        private final Icon icon;

        Filter(String label, Icon icon) {
            this.label = label;
            this.icon = icon;
        }

        boolean matches(ShadowModule module) {
            return switch (this) {
                case ALL -> true;
                case COMBAT -> module.category() == ModuleCategory.PVP;
                case MOVEMENT -> MOVEMENT_IDS.contains(module.id());
                case VISUALS -> module.category() == ModuleCategory.VISUALS && !WORLD_IDS.contains(module.id());
                case HUD -> module.category() == ModuleCategory.HUD && !MOVEMENT_IDS.contains(module.id()) && !WORLD_IDS.contains(module.id());
                case UTILITY -> module.category() == ModuleCategory.UTILITY && !MOVEMENT_IDS.contains(module.id());
                case PERFORMANCE -> module.category() == ModuleCategory.PERFORMANCE;
                case WORLD -> WORLD_IDS.contains(module.id());
            };
        }

        static Filter fromCategory(ModuleCategory category) {
            if (category == null) return ALL;
            return switch (category) {
                case PVP -> COMBAT;
                case VISUALS -> VISUALS;
                case HUD -> HUD;
                case UTILITY -> UTILITY;
                case PERFORMANCE -> PERFORMANCE;
            };
        }
    }

    private enum TopTab {
        MODS("Mods", 32, Filter.ALL),
        VISUALS("Visuals", 40, Filter.VISUALS),
        HUD("HUD", 26, Filter.HUD),
        PERFORMANCE("Performance", 68, Filter.PERFORMANCE),
        SETTINGS("Settings", 44, null);

        private final String label;
        private final int width;
        private final Filter filter;

        TopTab(String label, int width, Filter filter) {
            this.label = label;
            this.width = width;
            this.filter = filter;
        }

        boolean matches(Filter selected) {
            if (filter == null) return false;
            return filter == selected || (this == MODS && (selected == Filter.COMBAT
                    || selected == Filter.MOVEMENT || selected == Filter.WORLD));
        }
    }

    private record ClickRegion(Action action, int x, int y, int w, int h, TopTab tab, Filter filter) { }
    private record CardRegion(ShadowModule module, int optionsX, int y, int optionsW, int h,
                              int stateX, int stateW) { }
}
