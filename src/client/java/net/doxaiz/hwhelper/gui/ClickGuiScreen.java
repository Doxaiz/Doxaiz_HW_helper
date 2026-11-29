package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.Config;
import net.doxaiz.hwhelper.HwHelperClient;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class ClickGuiScreen extends Screen {

    public static float menuWidth = 520f;
    public static float menuHeight = 330f;
    public static final float MIN_WIDTH = 460f;
    public static final float MIN_HEIGHT = 280f;
    public static final float MAX_WIDTH = 800f;
    public static final float MAX_HEIGHT = 650f;

    private static final float RADIUS = 12f;
    private static final float MARGIN = 10f;
    private static final float SIDEBAR_W = 118f;
    private static final float COL_GAP = 8f;
    private static final float CARD_GAP = 6f;
    private static final float DOT_GAP = 11f;

    private static Category category = Category.HOLYWORLD;
    private static float scrollY;

    private final Anim open = new Anim(0f, 12f);
    private boolean closing;

    private float uiScale = 1f, panelX, panelY;
    public static float customPanelX = Float.NaN;
    public static float customPanelY = Float.NaN;

    private boolean dragging;
    private float dragStartX, dragStartY;

    private boolean resizing;
    private float resizeStartX, resizeStartY;
    private float resizeStartW, resizeStartH;

    private float rawMouseX, rawMouseY;

    private final Map<Category, Anim> tabHover = new EnumMap<>(Category.class);
    private final Map<Category, Anim> tabActive = new EnumMap<>(Category.class);

    private final List<ModuleCard> cards = new ArrayList<>();
    private final Anim scrollAnim = new Anim(14f);
    private float targetScroll;

    private String search = "";
    private boolean searching;
    private final Anim searchFocused = new Anim(14f);
    private final Anim searchHover = new Anim(14f);

    private ModuleCard hoveredHelpCard = null;

    public ClickGuiScreen() {
        super(Text.literal("ClickGUI"));
        for (Category c : Category.values()) {
            tabHover.put(c, new Anim(16f));
            tabActive.put(c, new Anim(16f));
        }
        rebuildCards();
    }

    private void rebuildCards() {
        cards.clear();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (Module m : ModuleManager.all()) {
            if (!q.isEmpty()) {
                if (!m.getName().toLowerCase(Locale.ROOT).contains(q) &&
                    !m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
            } else if (m.getCategory() != category) {
                continue;
            }
            cards.add(new ModuleCard(m));
        }
        targetScroll = 0f;
        scrollAnim.snap(0f);
    }

    @Override
    protected void init() {
        closing = false;
        open.snap(0f).to(1f);
        if (ModuleManager.CLIENT_SOUNDS != null) ModuleManager.CLIENT_SOUNDS.playGui(true);
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            open.to(0f);
            Config.save();
            if (ModuleManager.CLIENT_SOUNDS != null) ModuleManager.CLIENT_SOUNDS.playGui(false);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // === ZERO WORLD BLUR & ZERO DARKENING OVERRIDES ===
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Suppress vanilla screen blur and darkening so the 3D world stays 100% crisp!
    }

    @Override
    protected void applyBlur(DrawContext context) {
        // Prevent background blur post-processing shader
    }

    @Override
    protected void renderDarkening(DrawContext context) {
        // Prevent background darkening overlay
    }

    @Override
    protected void renderDarkening(DrawContext context, int x, int y, int width, int height) {
        // Prevent background darkening overlay
    }

    @Override
    public void renderInGameBackground(DrawContext context) {
        // Prevent in-game background darkening
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (closing && open.isFinished()) {
            super.close();
            return;
        }

        Window win = client.getWindow();
        float sw = win.getScaledWidth(), sh = win.getScaledHeight();

        float W = menuWidth;
        float H = menuHeight;

        uiScale = Math.min(sw / (W + MARGIN * 2f), sh / (H + MARGIN * 2f));
        if (uiScale > 1f) uiScale = 1f;

        float anim = open.get();
        float pop = 0.95f + 0.05f * Anim.easeOutCubic(anim);

        float defX = (sw - W * uiScale) / 2f;
        float defY = (sh - H * uiScale) / 2f;
        if (Float.isNaN(customPanelX) || Float.isNaN(customPanelY)) {
            panelX = defX;
            panelY = defY;
        } else {
            panelX = Math.clamp(customPanelX, 0f, Math.max(0f, sw - W * uiScale));
            panelY = Math.clamp(customPanelY, 0f, Math.max(0f, sh - H * uiScale));
        }

        rawMouseX = (mouseX - panelX) / uiScale;
        rawMouseY = (mouseY - panelY) / uiScale;

        Matrix3x2fStack ms = ctx.getMatrices();
        ms.pushMatrix();
        ms.translate(panelX + (W * uiScale) / 2f, panelY + (H * uiScale) / 2f);
        ms.scale(uiScale * pop, uiScale * pop);
        ms.translate(-W / 2f, -H / 2f);

        // Apple Design Translucent Acrylic Glass Foundation
        Render2D.shadow(ctx, 0, 0, W, H, RADIUS, 30f, 0x95000000);
        Render2D.rect(ctx, 0, 0, W, H, RADIUS, 0xF00D111A); // Deep dark translucent glass

        // Sidebar Translucent Darker Backdrop
        Render2D.rect(ctx, 0, 0, SIDEBAR_W, H, RADIUS, 0x1A000000);

        // Sleek Translucent Window Outline
        Render2D.outline(ctx, 0, 0, W, H, RADIUS, 1f, 0x1EFFFFFF);

        // Vertical Separator between Sidebar and Main Content
        Render2D.line(ctx, SIDEBAR_W, 0, SIDEBAR_W, H, 0x14FFFFFF);

        renderSidebar(ctx, W, H);
        renderContent(ctx, W, H);
        renderResizeGrip(ctx, W, H);

        // Tooltip on top
        if (hoveredHelpCard != null) {
            renderHelpTooltip(ctx, hoveredHelpCard, rawMouseX, rawMouseY, W, H);
        }

        ms.popMatrix();
    }

    private void renderSidebar(DrawContext ctx, float W, float H) {
        // 1. Apple macOS Window Traffic Lights (Red / Yellow / Green)
        boolean overTraffic = Widgets.inside(rawMouseX, rawMouseY, MARGIN, 8f, 32f, 14f);
        Widgets.trafficLights(ctx, MARGIN + 4f, 14f, rawMouseX, rawMouseY, overTraffic);

        // 2. Apple App Squircle Badge & Branding
        float brandY = 25f;
        Render2D.shadow(ctx, MARGIN, brandY, 18f, 18f, 4.5f, 6f, Theme.accent(0.35f));
        Render2D.rect(ctx, MARGIN, brandY, 18f, 18f, 4.5f, Theme.accent());
        Fonts.SEMIBOLD.drawCentered(ctx, "DX", MARGIN + 9f, brandY + 9f, 6.8f, 0xFFFFFFFF);

        Fonts.SEMIBOLD.draw(ctx, "Doxaiz", MARGIN + 23f, brandY + 1.5f, 6.8f, Theme.TEXT);
        Fonts.REGULAR.draw(ctx, "Helper 1.21.11", MARGIN + 23f, brandY + 10.5f, 4.6f, Theme.TEXT_DIM);

        Render2D.line(ctx, MARGIN, 49f, SIDEBAR_W - 8f, 49f, 0x12FFFFFF);

        // 3. Category Vertical Navigation Tabs (Apple SF Style)
        float catY = 54f;
        float itemH = 19f;
        float itemGap = 2f;
        float itemW = SIDEBAR_W - MARGIN - 6f;

        Category[] cats = Category.values();
        for (Category c : cats) {
            boolean active = (c == category && search.isEmpty());
            boolean over = Widgets.inside(rawMouseX, rawMouseY, MARGIN, catY, itemW, itemH);

            float a = tabActive.get(c).to(active).get();
            float h = tabHover.get(c).to(over).get();

            if (a > 0.01f) {
                // Apple-style Active Pill with Left Accent Notch
                Render2D.rect(ctx, MARGIN, catY, itemW, itemH, 4.5f, Colors.withAlpha(Theme.accent(), 0.18f * a));
                Render2D.rect(ctx, MARGIN + 1.5f, catY + 3.5f, 2.5f, itemH - 7f, 1.2f, Theme.accent());
            } else if (h > 0.01f) {
                Render2D.rect(ctx, MARGIN, catY, itemW, itemH, 4.5f, Colors.withAlpha(0x18FFFFFF, h));
            }

            int col = Colors.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, Math.max(a, h * 0.6f));
            int iconCol = (a > 0.01f) ? Theme.accent() : col;

            if (c.icon() != null) {
                c.icon().drawCentered(ctx, MARGIN + 11f, catY + itemH / 2f, 6.0f, iconCol);
            }
            Fonts.SEMIBOLD.drawCentered(ctx, c.title, MARGIN + 22f, catY + itemH / 2f, 5.4f, col);

            catY += itemH + itemGap;
        }

        // 4. Sidebar Footer: Active Counter + Apple Accent Dot Swatches
        float fY = H - 38f;
        Render2D.line(ctx, MARGIN, fY, SIDEBAR_W - 8f, fY, 0x12FFFFFF);

        int activeCount = (int) ModuleManager.all().stream().filter(Module::isEnabled).count();
        Render2D.circle(ctx, MARGIN + 4f, fY + 7f, 2.1f, 0xFF30D158);
        String status = activeCount + " / " + ModuleManager.all().size() + " активных";
        Fonts.REGULAR.drawCentered(ctx, status, MARGIN + 9.5f, fY + 7f, 5.0f, Theme.TEXT_DIM);

        // Apple System Accent dots row (8 official SF colors)
        Theme.Accent[] userAccs = Theme.Accent.userAccents();
        float startX = MARGIN + 4f;
        float dotY = fY + 23f;
        float dotSpacing = 11.8f;

        for (int i = 0; i < userAccs.length; i++) {
            Theme.Accent acc = userAccs[i];
            float curX = startX + i * dotSpacing;
            boolean active = (Theme.current() == acc);
            boolean over = Widgets.inside(rawMouseX, rawMouseY, curX - 4f, dotY - 5f, 9f, 11f);

            float r = active ? 3.6f : (over ? 3.2f : 2.6f);
            Render2D.circle(ctx, curX, dotY, r, acc.primary);
            if (active) {
                Render2D.circleOutline(ctx, curX, dotY, r + 1.6f, 0.9f, 0xFFFFFFFF);
            }
        }
    }

    private void renderContent(DrawContext ctx, float W, float H) {
        float contentX = SIDEBAR_W + 12f;
        float contentW = W - contentX - 12f;

        // Content Header
        String title = search.isEmpty() ? category.title : "Поиск: \"" + search + "\"";
        Fonts.SEMIBOLD.drawCentered(ctx, title, contentX, 19f, 8.8f, Theme.TEXT);

        // Apple-style Search Bar Pill
        float searchW = Math.min(130f, Math.max(90f, contentW * 0.40f));
        float searchH = 19f;
        float searchX = W - 12f - searchW;
        float searchY = 10f;

        // HUD Editor quick shortcut button (macOS Glass Pill with clean vector HUD icon)
        float hudBtnW = 22f;
        float hudBtnH = 19f;
        float hudBtnX = searchX - hudBtnW - 6f;
        float hudBtnY = 10f;
        boolean overHud = Widgets.inside(rawMouseX, rawMouseY, hudBtnX, hudBtnY, hudBtnW, hudBtnH);
        Render2D.rect(ctx, hudBtnX, hudBtnY, hudBtnW, hudBtnH, 4.5f, overHud ? 0x22FFFFFF : 0x14FFFFFF);
        Render2D.outline(ctx, hudBtnX, hudBtnY, hudBtnW, hudBtnH, 4.5f, 0.7f, overHud ? Theme.accent() : Theme.BORDER);
        int hudIconCol = overHud ? Theme.accent() : Theme.TEXT_DIM;
        Render2D.outline(ctx, hudBtnX + 5f, hudBtnY + 4.5f, 12f, 10f, 2f, 0.9f, hudIconCol);
        Render2D.rect(ctx, hudBtnX + 6.8f, hudBtnY + 6.5f, 4f, 2.5f, 0.6f, hudIconCol);
        Render2D.rect(ctx, hudBtnX + 11.8f, hudBtnY + 6.5f, 3.2f, 6f, 0.6f, hudIconCol);

        float sf = searchFocused.to(searching).get();
        float shv = searchHover.to(Widgets.inside(rawMouseX, rawMouseY, searchX, searchY, searchW, searchH)).get();

        // Apple Search Capsule
        Render2D.rect(ctx, searchX, searchY, searchW, searchH, 4.5f, Colors.lerp(0xD8101420, 0xF0171D2E, Math.max(shv, sf)));
        Render2D.outline(ctx, searchX, searchY, searchW, searchH, 4.5f, 0.7f, Colors.lerp(Theme.BORDER, Theme.accent(), sf));

        Icons.SEARCH.drawCentered(ctx, searchX + 9f, searchY + searchH / 2f, 6.5f, Colors.lerp(Theme.TEXT_MUTE, Theme.TEXT_DIM, Math.max(shv, sf)));

        String st = search.isEmpty() ? (searching ? "" : "Поиск...") : search;
        int sc = search.isEmpty() ? Theme.TEXT_MUTE : Theme.TEXT;
        Fonts.REGULAR.drawCentered(ctx, st, searchX + 18f, searchY + searchH / 2f, 5.8f, sc);

        if (!search.isEmpty()) {
            boolean overClear = Widgets.inside(rawMouseX, rawMouseY, searchX + searchW - 14f, searchY, 14f, searchH);
            Fonts.SEMIBOLD.drawCentered(ctx, "×", searchX + searchW - 8f, searchY + searchH / 2f, 6.5f, overClear ? 0xFFFFFFFF : Theme.TEXT_MUTE);
        }

        // Header separator
        Render2D.line(ctx, contentX, 35f, W - 12f, 35f, Theme.BORDER);

        // Content Body Grid
        renderBody(ctx, contentX, contentW, W, H);
    }

    private void renderBody(DrawContext ctx, float contentX, float contentW, float W, float H) {
        float bodyY = 41f;
        float bodyH = H - bodyY - 10f;
        float colW = (contentW - COL_GAP) / 2f;

        hoveredHelpCard = null;

        // Calculate card column heights
        float col0H = 0f, col1H = 0f;
        for (int i = 0; i < cards.size(); i++) {
            ModuleCard card = cards.get(i);
            float ch = card.height();
            if (i % 2 == 0) col0H += ch + CARD_GAP;
            else col1H += ch + CARD_GAP;
        }
        float maxContentH = Math.max(col0H, col1H);
        float maxScroll = Math.max(0f, maxContentH - bodyH + 10f);
        targetScroll = Math.clamp(targetScroll, 0f, maxScroll);
        scrollY = scrollAnim.to(targetScroll).get();

        Render2D.scissor(ctx, contentX, bodyY, contentW, bodyH, () -> {
            float c0Y = bodyY - scrollY;
            float c1Y = bodyY - scrollY;

            for (int i = 0; i < cards.size(); i++) {
                ModuleCard card = cards.get(i);
                boolean isLeft = (i % 2 == 0);
                float cx = isLeft ? contentX : contentX + colW + COL_GAP;
                float cy = isLeft ? c0Y : c1Y;
                float ch = card.height();

                // High-performance frustum culling
                if (cy + ch >= bodyY - 10f && cy <= bodyY + bodyH + 10f) {
                    card.render(ctx, cx, cy, colW, rawMouseX, rawMouseY, true);
                    if (card.isOverHelp(rawMouseX, rawMouseY)) {
                        hoveredHelpCard = card;
                    }
                }

                if (isLeft) c0Y += ch + CARD_GAP;
                else c1Y += ch + CARD_GAP;
            }
        });

        // Subtle Scrollbar
        if (maxScroll > 1f) {
            float sbX = W - 6f;
            float sbH = Math.max(16f, bodyH * (bodyH / maxContentH));
            float sbY = bodyY + (bodyH - sbH) * (scrollY / maxScroll);
            Render2D.rect(ctx, sbX, sbY, 2.5f, sbH, 1.5f, 0x40FFFFFF);
        }
    }

    private void renderResizeGrip(DrawContext ctx, float W, float H) {
        boolean overResize = Widgets.inside(rawMouseX, rawMouseY, W - 14f, H - 14f, 14f, 14f);
        int gripColor = (overResize || resizing) ? Theme.accent() : 0x45FFFFFF;
        Render2D.line(ctx, W - 4.5f, H - 10.5f, W - 10.5f, H - 4.5f, 1.0f, gripColor);
        Render2D.line(ctx, W - 4.5f, H - 6.8f, W - 6.8f, H - 4.5f, 1.0f, gripColor);
    }

    private void renderHelpTooltip(DrawContext ctx, ModuleCard card, float mx, float my, float W, float H) {
        String title = card.module.getName();
        String desc = card.module.getDescription();
        if (desc == null || desc.isEmpty()) desc = "Описание настраивается.";

        float maxW = 160f;
        List<String> lines = wrapText(desc, maxW - 14f, 5.8f);

        float lineH = 8.5f;
        float tw = maxW;
        float th = 20f + lines.size() * lineH;

        float tx = mx + 10f;
        float ty = my + 10f;
        if (tx + tw > W - 10f) tx = mx - tw - 8f;
        if (ty + th > H - 10f) ty = H - th - 10f;

        // Apple Frosted Glass Popover Tooltip
        Render2D.shadow(ctx, tx, ty, tw, th, 6f, 16f, 0x95000000);
        Render2D.rect(ctx, tx, ty, tw, th, 6f, 0xF2121522);
        Render2D.outline(ctx, tx, ty, tw, th, 6f, 0.8f, Theme.BORDER);

        Render2D.rect(ctx, tx + 7f, ty + 5.5f, 2.5f, 6.5f, 1f, Theme.accent());
        Fonts.SEMIBOLD.drawCentered(ctx, title, tx + 13f, ty + 8.5f, 6.4f, 0xFFFFFFFF);
        Render2D.line(ctx, tx + 6f, ty + 15f, tx + tw - 6f, ty + 15f, Theme.BORDER);

        float ly = ty + 21f;
        for (String line : lines) {
            Fonts.REGULAR.drawCentered(ctx, line, tx + 7f, ly, 5.8f, Theme.TEXT_DIM);
            ly += lineH;
        }
    }

    private List<String> wrapText(String text, float maxWidth, float fontSize) {
        List<String> result = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();

        for (String w : words) {
            String candidate = current.isEmpty() ? w : current + " " + w;
            if (Fonts.REGULAR.width(candidate, fontSize) <= maxWidth) {
                current = new StringBuilder(candidate);
            } else {
                if (!current.isEmpty()) result.add(current.toString());
                current = new StringBuilder(w);
            }
        }
        if (!current.isEmpty()) result.add(current.toString());
        return result;
    }

    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        float mx = rawMouseX, my = rawMouseY;
        int button = click.button();
        float W = menuWidth;
        float H = menuHeight;

        // Apple macOS Red Traffic Light Click (Smooth Window Close)
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && Widgets.inside(mx, my, MARGIN + 4f - 6f, 14f - 6f, 12f, 12f)) {
            close();
            return true;
        }

        // Resize Grip Click
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && Widgets.inside(mx, my, W - 14f, H - 14f, 14f, 14f)) {
            resizing = true;
            resizeStartX = (float) click.x();
            resizeStartY = (float) click.y();
            resizeStartW = menuWidth;
            resizeStartH = menuHeight;
            return true;
        }

        // Search Bar & Clear Button Click
        float contentX = SIDEBAR_W + 12f;
        float contentW = W - contentX - 12f;
        float searchW = Math.min(130f, Math.max(90f, contentW * 0.40f));
        float searchH = 19f;
        float searchX = W - 12f - searchW;
        float searchY = 10f;

        // HUD Editor Button Click
        float hudBtnW = 22f;
        float hudBtnH = 19f;
        float hudBtnX = searchX - hudBtnW - 6f;
        float hudBtnY = 10f;
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && Widgets.inside(mx, my, hudBtnX, hudBtnY, hudBtnW, hudBtnH)) {
            if (client != null) {
                client.setScreen(new net.minecraft.client.gui.screen.ChatScreen("", false));
                return true;
            }
        }

        if (!search.isEmpty() && Widgets.inside(mx, my, searchX + searchW - 14f, searchY, 14f, searchH)) {
            search = "";
            rebuildCards();
            return true;
        }

        if (Widgets.inside(mx, my, searchX, searchY, searchW, searchH)) {
            searching = true;
            return true;
        } else {
            searching = false;
        }

        // Window Dragging: Sidebar Header or Content Header (respecting traffic lights)
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            boolean overSidebarHeader = (mx >= MARGIN + 34f && mx <= SIDEBAR_W && my >= 0 && my <= 49f);
            boolean overContentHeader = (mx > SIDEBAR_W && mx < searchX - 10f && my >= 0 && my <= 35f);
            if (overSidebarHeader || overContentHeader) {
                dragging = true;
                dragStartX = (float) click.x() - panelX;
                dragStartY = (float) click.y() - panelY;
                return true;
            }
        }

        // Category Vertical Tabs Click
        float catY = 54f;
        float itemH = 19f;
        float itemGap = 2f;
        float itemW = SIDEBAR_W - MARGIN - 6f;

        for (Category c : Category.values()) {
            if (Widgets.inside(mx, my, MARGIN, catY, itemW, itemH)) {
                category = c;
                search = "";
                rebuildCards();
                if (ModuleManager.CLIENT_SOUNDS != null) ModuleManager.CLIENT_SOUNDS.playCategoryChange();
                return true;
            }
            catY += itemH + itemGap;
        }

        // Accent picker dots click (Apple System Accents)
        float fY = H - 38f;
        float startX = MARGIN + 4f;
        float dotY = fY + 23f;
        float dotSpacing = 11.8f;
        Theme.Accent[] userAccs = Theme.Accent.userAccents();

        for (int i = 0; i < userAccs.length; i++) {
            float curX = startX + i * dotSpacing;
            if (Widgets.inside(mx, my, curX - 5f, dotY - 5f, 10f, 10f)) {
                Theme.set(userAccs[i]);
                return true;
            }
        }

        // Body cards click
        float bodyY = 41f;
        float bodyH = H - bodyY - 10f;
        if (Widgets.inside(mx, my, contentX, bodyY, contentW, bodyH)) {
            for (ModuleCard card : cards) {
                if (card.y + card.height() >= bodyY - 10f && card.y <= bodyY + bodyH + 10f) {
                    if (card.mouseClicked(mx, my, button)) return true;
                }
            }
        }

        return super.mouseClicked(click, bl);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (resizing) {
            resizing = false;
            Config.save();
        }
        dragging = false;
        for (ModuleCard card : cards) {
            card.mouseReleased(rawMouseX, rawMouseY, click.button());
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (resizing) {
            float mouseScaledDx = ((float) click.x() - resizeStartX) / uiScale;
            float mouseScaledDy = ((float) click.y() - resizeStartY) / uiScale;
            Window win = client.getWindow();
            float maxW = Math.min(MAX_WIDTH, (win.getScaledWidth() - MARGIN * 2) / uiScale);
            float maxH = Math.min(MAX_HEIGHT, (win.getScaledHeight() - MARGIN * 2) / uiScale);
            menuWidth = Math.clamp(resizeStartW + mouseScaledDx, MIN_WIDTH, maxW);
            menuHeight = Math.clamp(resizeStartH + mouseScaledDy, MIN_HEIGHT, maxH);
            return true;
        }
        if (dragging) {
            customPanelX = (float) click.x() - dragStartX;
            customPanelY = (float) click.y() - dragStartY;
            return true;
        }
        for (ModuleCard card : cards) {
            card.mouseDragged(rawMouseX, rawMouseY, click.button(), dx, dy);
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        targetScroll -= (float) (verticalAmount * 24.0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput key) {
        int keyCode = key.key();

        if (searching) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searching = false;
                return true;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                    rebuildCards();
                }
                return true;
            }
            return true;
        }

        for (ModuleCard card : cards) {
            if (card.keyPressed(keyCode, key.scancode(), key.modifiers())) return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == HwHelperClient.clickGuiKey()) {
            close();
            return true;
        }

        return super.keyPressed(key);
    }

    @Override
    public boolean charTyped(CharInput ch) {
        if (searching) {
            char c = (char) ch.codepoint();
            if (Character.isLetterOrDigit(c) || Character.isWhitespace(c) || c == '_' || c == '-') {
                search += c;
                rebuildCards();
                return true;
            }
        }
        return super.charTyped(ch);
    }
}
