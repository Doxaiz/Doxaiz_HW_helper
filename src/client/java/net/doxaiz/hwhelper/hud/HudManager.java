package net.doxaiz.hwhelper.hud;

import net.doxaiz.hwhelper.HwHelperClient;
import net.doxaiz.hwhelper.hud.widget.ArmorHudWidget;
import net.doxaiz.hwhelper.hud.widget.CoordinatesWidget;
import net.doxaiz.hwhelper.hud.widget.NotificationsWidget;
import net.doxaiz.hwhelper.hud.widget.TargetHudWidget;
import net.doxaiz.hwhelper.hud.widget.WatermarkWidget;
import net.doxaiz.hwhelper.hud.widget.ZoneTimerWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.render.BlurEffect;
import net.doxaiz.hwhelper.render.Render2D;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HudManager {

    private static final List<HudWidget> WIDGETS = new ArrayList<>();

    public static final WatermarkWidget WATERMARK = add(new WatermarkWidget());
    public static final CoordinatesWidget COORDINATES = add(new CoordinatesWidget());
    public static final TargetHudWidget TARGET = add(new TargetHudWidget());
    public static final ArmorHudWidget ARMOR = add(new ArmorHudWidget());
    public static final NotificationsWidget NOTIFICATIONS = add(new NotificationsWidget());
    public static final ZoneTimerWidget ZONE_TIMERS = add(new ZoneTimerWidget());
    public static final net.doxaiz.hwhelper.hud.widget.PotionsWidget POTIONS = add(new net.doxaiz.hwhelper.hud.widget.PotionsWidget());
    public static final net.doxaiz.hwhelper.hud.widget.CooldownsWidget COOLDOWNS = add(new net.doxaiz.hwhelper.hud.widget.CooldownsWidget());
    public static final net.doxaiz.hwhelper.hud.widget.KeybindsWidget KEYBINDS = add(new net.doxaiz.hwhelper.hud.widget.KeybindsWidget());
    public static final net.doxaiz.hwhelper.hud.widget.InventoryWidget INVENTORY = add(new net.doxaiz.hwhelper.hud.widget.InventoryWidget());
    public static final net.doxaiz.hwhelper.hud.widget.MediaPlayerWidget MEDIA_PLAYER = add(new net.doxaiz.hwhelper.hud.widget.MediaPlayerWidget());
    public static final net.doxaiz.hwhelper.hud.widget.ScoreboardWidget SCOREBOARD = add(new net.doxaiz.hwhelper.hud.widget.ScoreboardWidget());

    private HudManager() {
    }

    private static <T extends HudWidget> T add(T widget) {
        WIDGETS.add(widget);
        return widget;
    }

    public static List<HudWidget> widgets() {
        return Collections.unmodifiableList(WIDGETS);
    }

    public static void register() {
        HudElementRegistry.addLast(Identifier.of(HwHelperClient.MOD_ID, "hud"), HudManager::render);
        HudEditor.register();
    }

    static boolean isActive(HudWidget widget) {
        if (!widget.isVisible()) return false;
        return widget == NOTIFICATIONS || ModuleManager.HUD.isEnabled();
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        Render2D.setPixelScale(client.getWindow().getScaleFactor());
        Render2D.setAlpha(1f);
        if (false) BlurEffect.capture(ctx);

        float guiScale = client.getWindow().getScaleFactor();
        boolean editing = HudEditor.isEditing();
        float sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudWidget widget : WIDGETS) {
            if (!isActive(widget)) continue;
            widget.layout(editing);
            if (!HudEditor.isDragging(widget)) widget.place(sw, sh);
            Render2D.setPixelScale(guiScale * widget.scale);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(widget.x, widget.y);
            ctx.getMatrices().scale(widget.scale, widget.scale);
            ctx.getMatrices().translate(-widget.x, -widget.y);
            widget.draw(ctx, editing);
            ctx.getMatrices().popMatrix();
        }
        Render2D.setPixelScale(guiScale);
        Render2D.setAlpha(1f);

        // Dynamic in-game HUD modules
        if (!editing && client.player != null && !client.options.hudHidden) {
            if (ModuleManager.MACE_VISUALS.isEnabled()) {
                ModuleManager.MACE_VISUALS.render(ctx, (int) sw, (int) sh);
            }
            if (ModuleManager.ITEM_USE_PROGRESS.isEnabled()) {
                ModuleManager.ITEM_USE_PROGRESS.render(ctx, (int) sw, (int) sh);
            }
            if (ModuleManager.ITEM_PICKUP_LOG.isEnabled()) {
                ModuleManager.ITEM_PICKUP_LOG.render(ctx, sw, sh);
            }
            net.doxaiz.hwhelper.module.navigation.WaypointsModule waypoints = ModuleManager.get(net.doxaiz.hwhelper.module.navigation.WaypointsModule.class);
            if (waypoints != null && waypoints.isEnabled()) {
                waypoints.renderGps(ctx, sw, sh);
            }
            net.doxaiz.hwhelper.module.render.TntTimerModule tnt = ModuleManager.get(net.doxaiz.hwhelper.module.render.TntTimerModule.class);
            if (tnt != null && tnt.isEnabled()) {
                tnt.renderScreenAlert(ctx, (int) sw, (int) sh);
            }
            if (ModuleManager.HEALTH_INDICATOR.isEnabled()) {
                ModuleManager.HEALTH_INDICATOR.render(ctx);
            }
        }
    }
}
