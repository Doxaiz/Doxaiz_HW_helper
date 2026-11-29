package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.HwHelperClient;
import net.doxaiz.hwhelper.hud.Notifications;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.navigation.WaypointsModule;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class WaypointScreen extends Screen {

    private static final float W = 500f;
    private static final float H = 320f;

    // Official Apple System Palette (WWDC SF Pro Design System)
    private static final int[] PALETTE = {
            Theme.Accent.APPLE_BLUE.primary,   // #007AFF
            Theme.Accent.APPLE_PURPLE.primary, // #AF52DE
            Theme.Accent.APPLE_INDIGO.primary, // #5856D6
            Theme.Accent.APPLE_PINK.primary,   // #FF2D55
            Theme.Accent.APPLE_ORANGE.primary, // #FF9500
            Theme.Accent.APPLE_MINT.primary,   // #30B0C7
            Theme.Accent.APPLE_CYAN.primary,   // #32ADE6
            Theme.Accent.APPLE_GREEN.primary   // #34C759
    };

    // Form inputs state
    private String nameInput = "Новая метка";
    private String xInput = "0";
    private String yInput = "64";
    private String zInput = "0";
    private int selectedColor = Theme.Accent.APPLE_BLUE.primary;
    private int editingIndex = -1; // -1 = adding new, >= 0 = editing existing

    // Active focused text field: 0 = none, 1 = name, 2 = x, 3 = y, 4 = z
    private int focusedField = 0;

    // Window position & dragging
    private float panelX;
    private float panelY;
    private boolean dragging;
    private float dragStartX, dragStartY;

    // Scrolling for waypoint list
    private float scrollY = 0f;
    private float targetScroll = 0f;

    public WaypointScreen() {
        super(Text.literal("Метки и Навигация"));
    }

    @Override
    protected void init() {
        panelX = (width - W) / 2.0f;
        panelY = (height - H) / 2.0f;

        // Pre-fill coordinates with current player position
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            BlockPos bp = mc.player.getBlockPos();
            xInput = String.valueOf(bp.getX());
            yInput = String.valueOf(bp.getY());
            zInput = String.valueOf(bp.getZ());
            int idx = WaypointsModule.getWaypoints().size() + 1;
            nameInput = "Метка #" + idx;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Smooth scroll interpolation
        scrollY += (targetScroll - scrollY) * 0.35f;

        // Dark dim backdrop (Subtle Apple Translucency)
        Render2D.rect(ctx, 0, 0, width, height, 0f, 0x65000000);

        // Window drop shadow & authentic Apple Acrylic Glass pane
        Render2D.shadow(ctx, panelX, panelY, W, H, 12f, 26f, 0x90000000);
        Render2D.rect(ctx, panelX, panelY, W, H, 12f, Theme.BG_PANEL);
        // Hairline boundary stroke
        Render2D.outline(ctx, panelX, panelY, W, H, 12f, 0.8f, Theme.BORDER);

        // Header
        renderHeader(ctx, mouseX, mouseY);

        // Left Column: Add / Edit Waypoint Form
        renderForm(ctx, mouseX, mouseY);

        // Separator between columns
        Render2D.line(ctx, panelX + 230f, panelY + 44f, panelX + 230f, panelY + H - 14f, Theme.BORDER);

        // Right Column: Saved Waypoints List
        renderList(ctx, mouseX, mouseY);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderHeader(DrawContext ctx, int mx, int my) {
        // macOS Traffic Lights (Close / Minimize / Zoom)
        Widgets.trafficLights(ctx, panelX + 14f, panelY + 14f, mx, my);

        // Title and Subtitle with SF Pro Typography Hierarchy
        float titleX = panelX + 64f;
        float titleY = panelY + 9f;
        Fonts.SEMIBOLD.draw(ctx, "Метки и Навигация", titleX, titleY, 7.5f, 0xFFFFFFFF);
        Fonts.REGULAR.draw(ctx, "GPS трекер, установка координат и управление метками", titleX, titleY + 10.5f, 5.0f, Theme.TEXT_DIM);

        // macOS Window Header Divider
        Render2D.line(ctx, panelX + 12f, panelY + 36f, panelX + W - 12f, panelY + 36f, Theme.BORDER);
    }

    private void renderForm(DrawContext ctx, int mx, int my) {
        float fx = panelX + 14f;
        float fy = panelY + 44f;
        float formW = 202f;

        String formTitle = editingIndex >= 0 ? "✎ РЕДАКТИРОВАТЬ МЕТКУ" : "+ ДОБАВИТЬ МЕТКУ";
        Fonts.SEMIBOLD.draw(ctx, formTitle, fx, fy, 6.0f, Theme.accent());

        // Field 1: Name
        float nameY = fy + 14f;
        Fonts.REGULAR.draw(ctx, "Название метки", fx, nameY, 5.0f, Theme.TEXT_DIM);
        float boxY = nameY + 9f;
        boolean focusName = focusedField == 1;
        Render2D.rect(ctx, fx, boxY, formW, 18f, 4f, focusName ? 0x40000000 : 0x24000000);
        Render2D.outline(ctx, fx, boxY, formW, 18f, 4f, 0.8f, focusName ? Theme.accent() : Theme.BORDER);
        String nameDisplay = nameInput + (focusName && (System.currentTimeMillis() % 1000L < 500L) ? "§f|" : "");
        Fonts.REGULAR.draw(ctx, nameDisplay, fx + 6f, boxY + 5.5f, 5.8f, 0xFFFFFFFF);

        // Field 2: Coordinates Header & "Мои координаты" button
        float coordY = boxY + 23f;
        Fonts.REGULAR.draw(ctx, "Координаты (X, Y, Z)", fx, coordY, 5.0f, Theme.TEXT_DIM);

        float myPosW = 74f;
        float myPosX = fx + formW - myPosW;
        boolean hoverMyPos = Widgets.inside(mx, my, myPosX, coordY - 2f, myPosW, 12f);
        Render2D.rect(ctx, myPosX, coordY - 2f, myPosW, 12f, 3.5f, hoverMyPos ? Colors.withAlpha(Theme.accent(), 0.28f) : 0x18FFFFFF);
        Render2D.outline(ctx, myPosX, coordY - 2f, myPosW, 12f, 3.5f, 0.6f, hoverMyPos ? Theme.accent(0.8f) : Theme.BORDER);
        Fonts.REGULAR.drawCentered(ctx, "📍 Мои коорд.", myPosX + myPosW / 2.0f, coordY + 0.5f, 4.6f, hoverMyPos ? 0xFFFFFFFF : 0xFFCCCCCC);

        // Three input boxes for X, Y, Z
        float cBoxY = coordY + 11f;
        float cBoxW = (formW - 8f) / 3.0f;

        // X Input
        boolean focusX = focusedField == 2;
        Render2D.rect(ctx, fx, cBoxY, cBoxW, 18f, 4f, focusX ? 0x40000000 : 0x24000000);
        Render2D.outline(ctx, fx, cBoxY, cBoxW, 18f, 4f, 0.8f, focusX ? Theme.accent() : Theme.BORDER);
        Fonts.REGULAR.draw(ctx, "X: " + xInput + (focusX && (System.currentTimeMillis() % 1000L < 500L) ? "|" : ""), fx + 4f, cBoxY + 5.5f, 5.5f, 0xFFFFFFFF);

        // Y Input
        float yBoxX = fx + cBoxW + 4f;
        boolean focusY = focusedField == 3;
        Render2D.rect(ctx, yBoxX, cBoxY, cBoxW, 18f, 4f, focusY ? 0x40000000 : 0x24000000);
        Render2D.outline(ctx, yBoxX, cBoxY, cBoxW, 18f, 4f, 0.8f, focusY ? Theme.accent() : Theme.BORDER);
        Fonts.REGULAR.draw(ctx, "Y: " + yInput + (focusY && (System.currentTimeMillis() % 1000L < 500L) ? "|" : ""), yBoxX + 4f, cBoxY + 5.5f, 5.5f, 0xFFFFFFFF);

        // Z Input
        float zBoxX = yBoxX + cBoxW + 4f;
        boolean focusZ = focusedField == 4;
        Render2D.rect(ctx, zBoxX, cBoxY, cBoxW, 18f, 4f, focusZ ? 0x40000000 : 0x24000000);
        Render2D.outline(ctx, zBoxX, cBoxY, cBoxW, 18f, 4f, 0.8f, focusZ ? Theme.accent() : Theme.BORDER);
        Fonts.REGULAR.draw(ctx, "Z: " + zInput + (focusZ && (System.currentTimeMillis() % 1000L < 500L) ? "|" : ""), zBoxX + 4f, cBoxY + 5.5f, 5.5f, 0xFFFFFFFF);

        // Field 3: Color Palette (Apple Circular Swatches)
        float palY = cBoxY + 23f;
        Fonts.REGULAR.draw(ctx, "Цвет светового луча и метки", fx, palY, 5.0f, Theme.TEXT_DIM);

        float swY = palY + 10f;
        float swGap = (formW - (PALETTE.length * 16f)) / (PALETTE.length - 1);
        for (int i = 0; i < PALETTE.length; i++) {
            float sx = fx + i * (16f + swGap);
            int col = PALETTE[i];
            boolean selected = selectedColor == col;
            boolean hoverSw = Widgets.inside(mx, my, sx, swY, 16f, 16f);

            Render2D.circle(ctx, sx + 8f, swY + 8f, 6.5f, col);
            if (selected) {
                Render2D.circleOutline(ctx, sx + 8f, swY + 8f, 8.5f, 1.2f, 0xFFFFFFFF);
                Render2D.circle(ctx, sx + 8f, swY + 8f, 2.5f, 0xFFFFFFFF);
            } else if (hoverSw) {
                Render2D.circleOutline(ctx, sx + 8f, swY + 8f, 8.0f, 0.8f, 0x88FFFFFF);
            }
        }

        // Action Button: Save / Update (Apple System Capsule Button)
        float btnY = swY + 26f;
        float saveBtnW = editingIndex >= 0 ? 130f : formW;
        boolean hoverSave = Widgets.inside(mx, my, fx, btnY, saveBtnW, 22f);

        int saveBg = hoverSave ? Theme.accent() : Colors.withAlpha(Theme.accent(), 0.88f);
        Render2D.rect(ctx, fx, btnY, saveBtnW, 22f, 5f, saveBg);
        Render2D.outline(ctx, fx, btnY, saveBtnW, 22f, 5f, 0.7f, Theme.BORDER);

        String btnLabel = editingIndex >= 0 ? "Сохранить изменения" : "+ Добавить точку";
        Fonts.SEMIBOLD.drawCentered(ctx, btnLabel, fx + saveBtnW / 2.0f, btnY + 7.5f, 6.0f, 0xFFFFFFFF);

        // Cancel Button (only when editing)
        if (editingIndex >= 0) {
            float cancelX = fx + saveBtnW + 6f;
            float cancelW = formW - saveBtnW - 6f;
            boolean hoverCancel = Widgets.inside(mx, my, cancelX, btnY, cancelW, 22f);
            Render2D.rect(ctx, cancelX, btnY, cancelW, 22f, 5f, hoverCancel ? 0x2AFFFFFF : 0x16FFFFFF);
            Render2D.outline(ctx, cancelX, btnY, cancelW, 22f, 5f, 0.7f, Theme.BORDER);
            Fonts.REGULAR.drawCentered(ctx, "Отмена", cancelX + cancelW / 2.0f, btnY + 7.5f, 5.6f, hoverCancel ? 0xFFFFFFFF : Theme.TEXT_DIM);
        }

        // Quick GPS target preset hint
        float hintY = btnY + 28f;
        Fonts.REGULAR.draw(ctx, "Нажмите [GPS] у любой метки справа,", fx, hintY, 4.6f, Theme.TEXT_MUTE);
        Fonts.REGULAR.draw(ctx, "чтобы включить к ней круговой компас.", fx, hintY + 7.5f, 4.6f, Theme.TEXT_MUTE);
    }

    private void renderList(DrawContext ctx, int mx, int my) {
        float lx = panelX + 242f;
        float ly = panelY + 44f;
        float listW = W - 256f;
        float listH = H - 58f;

        List<WaypointsModule.Waypoint> waypoints = WaypointsModule.getWaypoints();
        Fonts.SEMIBOLD.draw(ctx, "СПИСОК МЕТОК (" + waypoints.size() + ")", lx, ly, 6.0f, 0xFFFFFFFF);

        // Quick chips for Death & Spawn (Apple Glass Badges)
        float chipY = ly + 12f;
        MinecraftClient mc = MinecraftClient.getInstance();

        // Spawn Chip
        boolean hoverSpawn = Widgets.inside(mx, my, lx, chipY, 78f, 14f);
        Render2D.rect(ctx, lx, chipY, 78f, 14f, 3.5f, hoverSpawn ? 0x3034C759 : 0x1834C759);
        Render2D.outline(ctx, lx, chipY, 78f, 14f, 3.5f, 0.6f, 0x5534C759);
        Fonts.REGULAR.drawCentered(ctx, "⚑ Спавн (0, 0)", lx + 39f, chipY + 2.5f, 4.8f, 0xFF34C759);

        // Death Pos Chip (if exists)
        BlockPos deathPos = WaypointsModule.getDeathPos();
        if (deathPos != null) {
            float deathChipX = lx + 84f;
            boolean hoverDeath = Widgets.inside(mx, my, deathChipX, chipY, 88f, 14f);
            Render2D.rect(ctx, deathChipX, chipY, 88f, 14f, 3.5f, hoverDeath ? 0x30FF3B30 : 0x18FF3B30);
            Render2D.outline(ctx, deathChipX, chipY, 88f, 14f, 3.5f, 0.6f, 0x55FF3B30);
            Fonts.REGULAR.drawCentered(ctx, "☠ Смерть: GPS", deathChipX + 44f, chipY + 2.5f, 4.8f, 0xFFFF3B30);
        }

        // Scrollable List Container
        float scrollAreaY = chipY + 18f;
        float scrollAreaH = listH - 30f;

        // Scissor clipping
        ctx.enableScissor((int) lx - 2, (int) scrollAreaY, (int) (lx + listW + 4), (int) (scrollAreaY + scrollAreaH));

        if (waypoints.isEmpty()) {
            Fonts.REGULAR.drawCentered(ctx, "У вас пока нет сохранённых меток.", lx + listW / 2.0f, scrollAreaY + 35f, 5.5f, Theme.TEXT_DIM);
            Fonts.REGULAR.drawCentered(ctx, "Задайте координаты слева или", lx + listW / 2.0f, scrollAreaY + 47f, 4.8f, Theme.TEXT_MUTE);
            Fonts.REGULAR.drawCentered(ctx, "нажмите 'Мои коорд.' для быстрой метки.", lx + listW / 2.0f, scrollAreaY + 57f, 4.8f, Theme.TEXT_MUTE);
        } else {
            float rowH = 34f;
            float rowGap = 5f;
            float curY = scrollAreaY + scrollY;

            // Clamping scroll range
            float maxScroll = Math.max(0f, waypoints.size() * (rowH + rowGap) - scrollAreaH);
            targetScroll = Math.clamp(targetScroll, -maxScroll, 0f);

            for (int i = 0; i < waypoints.size(); i++) {
                WaypointsModule.Waypoint wp = waypoints.get(i);
                float ry = curY + i * (rowH + rowGap);

                if (ry + rowH < scrollAreaY - 10f || ry > scrollAreaY + scrollAreaH + 10f) {
                    continue; // Frustum culling
                }

                boolean hoverRow = Widgets.inside(mx, my, lx, ry, listW, rowH);
                boolean isEditingThis = editingIndex == i;

                // Card background (Apple Acrylic Glass Card)
                int bgCol = isEditingThis ? Colors.withAlpha(Theme.accent(), 0.18f) : (hoverRow ? 0x24FFFFFF : 0x14FFFFFF);
                Render2D.rect(ctx, lx, ry, listW, rowH, 5f, bgCol);
                Render2D.outline(ctx, lx, ry, listW, rowH, 5f, 0.7f, isEditingThis ? Theme.accent(0.8f) : Theme.BORDER);

                // Waypoint color dot / badge
                Render2D.circle(ctx, lx + 11f, ry + 12f, 4.5f, wp.color());
                Render2D.circle(ctx, lx + 11f, ry + 12f, 2.0f, 0xFFFFFFFF);

                // Waypoint name
                Fonts.SEMIBOLD.draw(ctx, wp.name(), lx + 21f, ry + 6f, 5.8f, 0xFFFFFFFF);

                // Coordinates and distance
                String coordStr = "X: " + wp.pos().getX() + " Y: " + wp.pos().getY() + " Z: " + wp.pos().getZ();
                if (mc.player != null) {
                    double d = Math.sqrt(mc.player.squaredDistanceTo(wp.pos().getX(), wp.pos().getY(), wp.pos().getZ()));
                    coordStr += " §7• §f" + (int) d + "м";
                }
                Fonts.REGULAR.draw(ctx, coordStr, lx + 21f, ry + 18.5f, 4.8f, Theme.TEXT_DIM);

                // Action Buttons on Right of Card: [GPS], [✎ Edit], [✕ Delete]
                float btnSize = 16f;

                // 1. Delete button [✕]
                float delX = lx + listW - btnSize - 5f;
                float delY = ry + (rowH - btnSize) / 2.0f;
                boolean hoverDel = Widgets.inside(mx, my, delX, delY, btnSize, btnSize);
                Render2D.rect(ctx, delX, delY, btnSize, btnSize, 3.5f, hoverDel ? 0x35FF3B30 : 0x14FFFFFF);
                Render2D.outline(ctx, delX, delY, btnSize, btnSize, 3.5f, 0.6f, hoverDel ? 0x88FF3B30 : Theme.BORDER);
                Fonts.SEMIBOLD.drawCentered(ctx, "✕", delX + btnSize / 2.0f, delY + 4f, 5.2f, hoverDel ? 0xFFFF3B30 : Theme.TEXT_MUTE);

                // 2. Edit button [✎]
                float editX = delX - btnSize - 4f;
                boolean hoverEdit = Widgets.inside(mx, my, editX, delY, btnSize, btnSize);
                Render2D.rect(ctx, editX, delY, btnSize, btnSize, 3.5f, hoverEdit ? Colors.withAlpha(Theme.accent(), 0.28f) : 0x14FFFFFF);
                Render2D.outline(ctx, editX, delY, btnSize, btnSize, 3.5f, 0.6f, hoverEdit ? Theme.accent(0.8f) : Theme.BORDER);
                Fonts.SEMIBOLD.drawCentered(ctx, "✎", editX + btnSize / 2.0f, delY + 4f, 5.2f, hoverEdit ? 0xFFFFFFFF : Theme.TEXT_MUTE);

                // 3. GPS target button [GPS]
                float gpsW = 28f;
                float gpsX = editX - gpsW - 4f;
                boolean hoverGps = Widgets.inside(mx, my, gpsX, delY, gpsW, btnSize);
                Render2D.rect(ctx, gpsX, delY, gpsW, btnSize, 3.5f, hoverGps ? Theme.accent() : 0x18FFFFFF);
                Render2D.outline(ctx, gpsX, delY, gpsW, btnSize, 3.5f, 0.6f, hoverGps ? 0x66FFFFFF : Theme.BORDER);
                Fonts.SEMIBOLD.drawCentered(ctx, "GPS", gpsX + gpsW / 2.0f, delY + 4.5f, 4.8f, hoverGps ? 0xFFFFFFFF : Theme.TEXT);
            }
        }

        ctx.disableScissor();
    }

    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        float mx = (float) click.x();
        float my = (float) click.y();
        int button = click.button();

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            // macOS Traffic Lights (Red button closes window)
            int tl = Widgets.trafficLightsAction(mx, my, panelX + 14f, panelY + 14f);
            if (tl == 1) {
                close();
                return true;
            }

            // Window Dragging Header
            if (Widgets.inside(mx, my, panelX, panelY, W - 30f, 36f)) {
                dragging = true;
                dragStartX = mx - panelX;
                dragStartY = my - panelY;
                return true;
            }

            // Form Clicks
            float fx = panelX + 14f;
            float fy = panelY + 44f;
            float formW = 202f;

            // Name field focus
            float boxY = fy + 23f;
            if (Widgets.inside(mx, my, fx, boxY, formW, 18f)) {
                focusedField = 1;
                return true;
            }

            // "Мои координаты" button
            float coordY = boxY + 23f;
            float myPosW = 74f;
            float myPosX = fx + formW - myPosW;
            if (Widgets.inside(mx, my, myPosX, coordY - 2f, myPosW, 12f)) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player != null) {
                    BlockPos bp = mc.player.getBlockPos();
                    xInput = String.valueOf(bp.getX());
                    yInput = String.valueOf(bp.getY());
                    zInput = String.valueOf(bp.getZ());
                    Notifications.push("Координаты игрока загружены", true);
                }
                return true;
            }

            // X, Y, Z fields focus
            float cBoxY = coordY + 11f;
            float cBoxW = (formW - 8f) / 3.0f;
            if (Widgets.inside(mx, my, fx, cBoxY, cBoxW, 18f)) {
                focusedField = 2;
                return true;
            }
            float yBoxX = fx + cBoxW + 4f;
            if (Widgets.inside(mx, my, yBoxX, cBoxY, cBoxW, 18f)) {
                focusedField = 3;
                return true;
            }
            float zBoxX = yBoxX + cBoxW + 4f;
            if (Widgets.inside(mx, my, zBoxX, cBoxY, cBoxW, 18f)) {
                focusedField = 4;
                return true;
            }

            // Swatch clicks
            float palY = cBoxY + 23f;
            float swY = palY + 10f;
            float swGap = (formW - (PALETTE.length * 16f)) / (PALETTE.length - 1);
            for (int i = 0; i < PALETTE.length; i++) {
                float sx = fx + i * (16f + swGap);
                if (Widgets.inside(mx, my, sx, swY, 16f, 16f)) {
                    selectedColor = PALETTE[i];
                    return true;
                }
            }

            // Save / Update button
            float btnY = swY + 26f;
            float saveBtnW = editingIndex >= 0 ? 130f : formW;
            if (Widgets.inside(mx, my, fx, btnY, saveBtnW, 22f)) {
                saveWaypoint();
                return true;
            }

            // Cancel editing button
            if (editingIndex >= 0) {
                float cancelX = fx + saveBtnW + 6f;
                float cancelW = formW - saveBtnW - 6f;
                if (Widgets.inside(mx, my, cancelX, btnY, cancelW, 22f)) {
                    editingIndex = -1;
                    nameInput = "Новая метка";
                    return true;
                }
            }

            // Chips click: Spawn & Death
            float lx = panelX + 242f;
            float ly = panelY + 44f;
            float chipY = ly + 12f;

            if (Widgets.inside(mx, my, lx, chipY, 78f, 14f)) {
                ModuleManager.WAYPOINTS.targetMode.set("Спавн мира (0, 0)");
                Notifications.push("GPS цель: Спавн (0, 0)", true);
                return true;
            }

            BlockPos deathPos = WaypointsModule.getDeathPos();
            if (deathPos != null) {
                float deathChipX = lx + 84f;
                if (Widgets.inside(mx, my, deathChipX, chipY, 88f, 14f)) {
                    ModuleManager.WAYPOINTS.targetMode.set("Точка смерти");
                    Notifications.push("GPS цель: Точка смерти", true);
                    return true;
                }
            }

            // Waypoints List action clicks
            float listW = W - 256f;
            float scrollAreaY = chipY + 18f;
            float scrollAreaH = H - 58f - 30f;

            if (Widgets.inside(mx, my, lx, scrollAreaY, listW, scrollAreaH)) {
                List<WaypointsModule.Waypoint> waypoints = WaypointsModule.getWaypoints();
                float rowH = 34f;
                float rowGap = 5f;
                float curY = scrollAreaY + scrollY;

                for (int i = 0; i < waypoints.size(); i++) {
                    WaypointsModule.Waypoint wp = waypoints.get(i);
                    float ry = curY + i * (rowH + rowGap);
                    float btnSize = 16f;

                    // Delete button
                    float delX = lx + listW - btnSize - 5f;
                    float delY = ry + (rowH - btnSize) / 2.0f;
                    if (Widgets.inside(mx, my, delX, delY, btnSize, btnSize)) {
                        WaypointsModule.removeWaypoint(i);
                        if (editingIndex == i) editingIndex = -1;
                        Notifications.push("Метка удалена", false);
                        return true;
                    }

                    // Edit button
                    float editX = delX - btnSize - 4f;
                    if (Widgets.inside(mx, my, editX, delY, btnSize, btnSize)) {
                        editingIndex = i;
                        nameInput = wp.name();
                        xInput = String.valueOf(wp.pos().getX());
                        yInput = String.valueOf(wp.pos().getY());
                        zInput = String.valueOf(wp.pos().getZ());
                        selectedColor = wp.color();
                        focusedField = 1;
                        Notifications.push("Редактирование: " + wp.name(), true);
                        return true;
                    }

                    // GPS button
                    float gpsW = 28f;
                    float gpsX = editX - gpsW - 4f;
                    if (Widgets.inside(mx, my, gpsX, delY, gpsW, btnSize)) {
                        ModuleManager.WAYPOINTS.setGpsTargetCustom(wp.pos().getX(), wp.pos().getZ());
                        Notifications.push("GPS цель: " + wp.name(), true);
                        return true;
                    }
                }
            }

            // Clicking outside inputs removes focus
            focusedField = 0;
        }

        return super.mouseClicked(click, bl);
    }

    private void saveWaypoint() {
        int x = 0, y = 64, z = 0;
        try {
            x = Integer.parseInt(xInput.trim());
            y = Integer.parseInt(yInput.trim());
            z = Integer.parseInt(zInput.trim());
        } catch (Exception ignored) {
        }

        String name = nameInput.trim().isEmpty() ? "Метка" : nameInput.trim();
        BlockPos pos = new BlockPos(x, y, z);

        if (editingIndex >= 0) {
            WaypointsModule.updateWaypoint(editingIndex, name, pos, selectedColor);
            Notifications.push("Метка обновлена: " + name, true);
            editingIndex = -1;
        } else {
            WaypointsModule.addWaypoint(name, pos, selectedColor);
            Notifications.push("Метка добавлена: " + name, true);
        }

        // Generate next default name
        int nextIdx = WaypointsModule.getWaypoints().size() + 1;
        nameInput = "Метка #" + nextIdx;
        focusedField = 0;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging) {
            panelX = (float) click.x() - dragStartX;
            panelY = (float) click.y() - dragStartY;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        targetScroll += (float) (verticalAmount * 28.0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput key) {
        int keyCode = key.key();

        if (focusedField != 0) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                focusedField = 0;
                return true;
            } else if (keyCode == GLFW.GLFW_KEY_ENTER) {
                saveWaypoint();
                return true;
            } else if (keyCode == GLFW.GLFW_KEY_TAB) {
                focusedField = (focusedField % 4) + 1;
                return true;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                handleBackspace();
                return true;
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == HwHelperClient.waypointMenuKey()) {
            close();
            return true;
        }

        return super.keyPressed(key);
    }

    private void handleBackspace() {
        if (focusedField == 1 && !nameInput.isEmpty()) {
            nameInput = nameInput.substring(0, nameInput.length() - 1);
        } else if (focusedField == 2 && !xInput.isEmpty()) {
            xInput = xInput.substring(0, xInput.length() - 1);
        } else if (focusedField == 3 && !yInput.isEmpty()) {
            yInput = yInput.substring(0, yInput.length() - 1);
        } else if (focusedField == 4 && !zInput.isEmpty()) {
            zInput = zInput.substring(0, zInput.length() - 1);
        }
    }

    @Override
    public boolean charTyped(CharInput ch) {
        char c = (char) ch.codepoint();
        if (focusedField == 1) {
            if (nameInput.length() < 24 && (Character.isLetterOrDigit(c) || Character.isWhitespace(c) || c == '_' || c == '-' || c == '#' || c == '.')) {
                nameInput += c;
                return true;
            }
        } else if (focusedField == 2) {
            if (xInput.length() < 8 && (Character.isDigit(c) || (c == '-' && xInput.isEmpty()))) {
                xInput += c;
                return true;
            }
        } else if (focusedField == 3) {
            if (yInput.length() < 6 && (Character.isDigit(c) || (c == '-' && yInput.isEmpty()))) {
                yInput += c;
                return true;
            }
        } else if (focusedField == 4) {
            if (zInput.length() < 8 && (Character.isDigit(c) || (c == '-' && zInput.isEmpty()))) {
                zInput += c;
                return true;
            }
        }
        return super.charTyped(ch);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
