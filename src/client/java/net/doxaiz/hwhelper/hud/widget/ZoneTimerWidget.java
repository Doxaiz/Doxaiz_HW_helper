package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.ZonePredictModule;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public class ZoneTimerWidget extends HudWidget {

    public ZoneTimerWidget() {
        super("zonetimers", "Зоны и таймеры", 0.05f, 0.35f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.ZONE_PREDICT.isEnabled() && ModuleManager.ZONE_PREDICT.hudTimers.get();
    }

    @Override
    public void setVisible(boolean visible) {
        ModuleManager.ZONE_PREDICT.hudTimers.set(visible);
    }

    @Override
    public void layout(boolean editing) {
        List<ZonePredictModule.ActiveZone> zones = ZonePredictModule.getZones();
        if (zones.isEmpty() && !editing) {
            w = 0f;
            h = 0f;
            return;
        }
        w = 110f;
        int count = editing ? 2 : zones.size();
        h = 18f + Math.max(1, count) * 16f;
    }

    @Override
    public void draw(DrawContext ctx, boolean editing) {
        List<ZonePredictModule.ActiveZone> zones = ZonePredictModule.getZones();
        if (zones.isEmpty() && !editing) return;

        HudDraw.glass(ctx, x, y, w, h, 6f);
        Render2D.rect(ctx, x + 8f, y + 5.5f, 3f, 7f, 1.5f, Theme.accent());
        Fonts.SEMIBOLD.drawCentered(ctx, "Зоны действия", x + 15f, y + 9f, 6.2f, Theme.TEXT);
        Render2D.line(ctx, x + 6f, y + 17f, x + w - 6f, y + 17f, Theme.BORDER);

        float cy = y + 24f;
        if (editing) {
            drawZoneRow(ctx, "Стан", 12.4f, 0x5588FF, cy, false);
            cy += 16f;
            drawZoneRow(ctx, "Трапка", 8.1f, 0xFF5555, cy, true);
            return;
        }

        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        for (ZonePredictModule.ActiveZone z : zones) {
            float rem = z.remainingMs() / 1000.0f;
            boolean trapped = ZonePredictModule.hasAnyEnemyInZone(client, z.box());
            drawZoneRow(ctx, z.type().title, rem, z.type().color, cy, trapped);
            cy += 16f;
        }
    }

    private void drawZoneRow(DrawContext ctx, String title, float seconds, int color, float cy, boolean trapped) {
        Render2D.circle(ctx, x + 10f, cy, 3f, 0xFF000000 | (color & 0x00FFFFFF));
        Fonts.REGULAR.drawCentered(ctx, title, x + 18f, cy, 6.0f, Theme.TEXT);
        if (trapped) {
            Fonts.SEMIBOLD.drawCentered(ctx, "!", x + 58f, cy, 6.0f, 0xFFFF3333);
        }
        String secStr = String.format(java.util.Locale.US, "%.1fс", seconds);
        float sw = Fonts.SEMIBOLD.width(secStr, 6.0f);
        Fonts.SEMIBOLD.drawCentered(ctx, secStr, x + w - sw - 8f, cy, 6.0f, trapped ? 0xFFFF5555 : Theme.TEXT_DIM);
    }
}
