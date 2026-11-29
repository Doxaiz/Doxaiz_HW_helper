package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icon;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class WatermarkWidget extends HudWidget {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final float H = 20f, TITLE = 7.4f, VALUE = 6.4f, UNIT = 5.6f;

    private final BooleanSetting nick = option("Ник", true);
    private final BooleanSetting server = option("Сервер", false);
    private final BooleanSetting fps = option("FPS", true);
    private final BooleanSetting ping = option("Пинг", true);
    private final BooleanSetting time = option("Время", true);

    private record Segment(Icon icon, String value, String unit) {
    }

    private final List<Segment> segments = new ArrayList<>();

    public WatermarkWidget() {
        super("watermark", "Ватермарка", 0f, 0f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.HUD.watermark.get();
    }

    @Override
    public void setVisible(boolean visible) {
        ModuleManager.HUD.watermark.set(visible);
    }

    @Override
    protected void layout(boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        segments.clear();
        if (nick.get()) {
            String username = net.doxaiz.hwhelper.module.client.StreamerModeModule.filter(client.getSession().getUsername());
            segments.add(new Segment(Icons.get("player"), username, ""));
        }
        if (server.get()) {
            String srv = client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().address : "Одиночная";
            srv = net.doxaiz.hwhelper.module.client.StreamerModeModule.filter(srv);
            segments.add(new Segment(Icons.get("client"), srv, ""));
        }
        if (fps.get()) segments.add(new Segment(Icons.get("activity"), String.valueOf(client.getCurrentFps()), " fps"));
        if (ping.get()) segments.add(new Segment(Icons.get("signal"), String.valueOf(ping(client)), " ms"));
        if (time.get()) segments.add(new Segment(Icons.get("clock"), LocalTime.now().format(TIME), ""));

        float width = 6f + 13f + 5f + Fonts.SEMIBOLD.width("Doxaiz", TITLE) + 7f;
        for (Segment s : segments) {
            width += 8f + 7f + 3.5f + Fonts.SEMIBOLD.width(s.value, VALUE) + Fonts.REGULAR.width(s.unit, UNIT);
        }
        w = width;
        h = H;
    }

    private static int ping(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return 0;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? 0 : entry.getLatency();
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        HudDraw.glass(ctx, x, y, w, h, 7f);
        Render2D.rect(ctx, x, y, 35f, h, 7f, Colors.withAlpha(Theme.accent(), 0.12f));

        float cy = y + h / 2f;
        // Apple Squircle App Icon Badge
        Render2D.shadow(ctx, x + 5.5f, y + 3.5f, 13f, 13f, 3.5f, 6f, Colors.withAlpha(Theme.accent(), 0.35f));
        Render2D.rect(ctx, x + 5.5f, y + 3.5f, 13f, 13f, 3.5f, Theme.accent());
        Render2D.outline(ctx, x + 5.5f, y + 3.5f, 13f, 13f, 3.5f, 0.6f, 0x40FFFFFF);
        float dxW = Fonts.SEMIBOLD.width("DX", 5.8f);
        Fonts.SEMIBOLD.drawCentered(ctx, "DX", x + 5.5f + (13f - dxW) / 2f, y + 10f, 5.8f, 0xFFFFFFFF);

        float tx = x + 23f;
        tx += Fonts.SEMIBOLD.drawCentered(ctx, "Doxaiz", tx, cy, TITLE, 0xFFFFFFFF) + 3f;

        for (Segment s : segments) {
            tx += 4f;
            Render2D.rect(ctx, tx, y + 5.5f, 0.8f, h - 11f, 0.4f, Theme.BORDER);
            tx += 4f;
            s.icon.drawCentered(ctx, tx + 3.5f, cy, 7f, Theme.accent());
            tx += 7f + 3.5f;
            tx += Fonts.SEMIBOLD.drawCentered(ctx, s.value, tx, cy, VALUE, Theme.TEXT);
            if (!s.unit.isEmpty()) tx += Fonts.REGULAR.drawCentered(ctx, s.unit, tx, cy, UNIT, Theme.TEXT_DIM);
        }
    }
}
