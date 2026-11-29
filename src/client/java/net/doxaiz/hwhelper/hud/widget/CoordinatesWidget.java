package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class CoordinatesWidget extends HudWidget {

    private static final float SIZE = 6.2f, H = 15f;

    private final BooleanSetting direction = option("Направление", true);
    private final BooleanSetting nether = option("Незер / Верхний мир", false);
    private final BooleanSetting showFps = option("FPS", true);

    private String coords = "";
    private String dir = "";
    private String other = "";
    private String fps = "";

    public CoordinatesWidget() {
        super("coordinates", "Координаты", 0f, 1f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.HUD.coordinates.get();
    }

    @Override
    public void setVisible(boolean v) {
        ModuleManager.HUD.coordinates.set(v);
    }

    @Override
    protected void layout(boolean editing) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            coords = "0, 0, 0";
            dir = "";
            other = "";
        } else {
            int px = (int) Math.floor(player.getX()), py = (int) Math.floor(player.getY()), pz = (int) Math.floor(player.getZ());
            coords = px + ", " + py + ", " + pz;
            dir = direction.get() ? player.getHorizontalFacing().asString().substring(0, 1).toUpperCase() : "";
            boolean inNether = player.getEntityWorld().getRegistryKey() == World.NETHER;
            other = nether.get() ? (inNether ? (px * 8) + ", " + (pz * 8) : (px / 8) + ", " + (pz / 8)) : "";
            fps = showFps.get() ? MinecraftClient.getInstance().getCurrentFps() + " FPS" : "";
        }
        float width = 7f + Fonts.SEMIBOLD.width("XYZ", SIZE) + 5f + Fonts.REGULAR.width(coords, SIZE) + 7f;
        if (!dir.isEmpty()) width += 21f + Fonts.SEMIBOLD.width(dir, SIZE);
        if (!other.isEmpty()) width += 10f + Fonts.REGULAR.width(other, SIZE - 0.6f);
        if (!fps.isEmpty()) width += 10f + Fonts.REGULAR.width(fps, SIZE - 0.4f);
        w = width;
        h = H;
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        HudDraw.glass(ctx, x, y, w, h, 5f);
        float cy = y + h / 2f, tx = x + 7f;
        tx += Fonts.SEMIBOLD.drawCentered(ctx, "XYZ", tx, cy, SIZE, Theme.accent()) + 5f;
        tx += Fonts.REGULAR.drawCentered(ctx, coords, tx, cy, SIZE, Theme.TEXT);
        if (!other.isEmpty()) {
            tx += 5f;
            Render2D.rect(ctx, tx, y + 4.5f, 0.8f, h - 9f, 0.4f, 0x1EFFFFFF);
            tx += 5f;
            tx += Fonts.REGULAR.drawCentered(ctx, other, tx, cy, SIZE - 0.6f, Theme.TEXT_DIM);
        }
        if (!dir.isEmpty()) {
            tx += 6f;
            Render2D.rect(ctx, tx, y + 4.5f, 0.8f, h - 9f, 0.4f, 0x1EFFFFFF);
            tx += 6f;
            Icons.get("compass").drawCentered(ctx, tx + 3f, cy, 7f, Theme.accent());
            tx += Fonts.SEMIBOLD.drawCentered(ctx, dir, tx + 9f, cy, SIZE, Theme.TEXT);
        }
        if (!fps.isEmpty()) {
            tx += 6f;
            Render2D.rect(ctx, tx, y + 4.5f, 0.8f, h - 9f, 0.4f, 0x1EFFFFFF);
            tx += 5f;
            Fonts.REGULAR.drawCentered(ctx, fps, tx, cy, SIZE - 0.4f, Theme.TEXT_DIM);
        }
    }
}
