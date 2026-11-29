package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.Render3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class TntTimerModule extends Module implements Render3DListener {

    public final ModeSetting format = add(new ModeSetting("Формат времени",
            "Секунды (0.00с)", "Тики (80т)", "Оба (0.00с / 80т)"));
    public final ModeSetting explosionAlert = add(new ModeSetting("Звуковой сигнал взрыва",
            "Колокольчик", "Bonk", "8-бит", "Выкл"));
    public final BooleanSetting blastRadiusRing = add(new BooleanSetting("3D Круг радиуса урона", true));
    public final NumberSetting scale = add(new NumberSetting("Размер текста", 1.2f, 0.5f, 2.5f, 0.1f));
    public final BooleanSetting gradientColor = add(new BooleanSetting("Динамический цвет (Зеленый -> Красный)", true));
    public final BooleanSetting boxHighlight = add(new BooleanSetting("Подсветка куба TNT", true));
    public final BooleanSetting screenAlert = add(new BooleanSetting("Экранный индикатор (GUI)", true));
    public final NumberSetting alertRadius = add(new NumberSetting("Радиус оповещения", 48.0f, 16.0f, 80.0f, 4.0f));

    private static final double MAX_RENDER_DIST_SQ = 64.0 * 64.0;
    private static final ItemStack TNT_STACK = new ItemStack(Items.TNT);

    public TntTimerModule() {
        super("Таймер динамита", "Отображение 3D таймера взрыва активированного динамита (TNT) и экранного радара", Category.RENDER);
        enableByDefault();
    }

    public void renderScreenAlert(net.minecraft.client.gui.DrawContext context, int screenWidth, int screenHeight) {
        if (!isEnabled() || !screenAlert.get()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.options.hudHidden) return;

        double maxDist = alertRadius.get();
        double maxDistSq = maxDist * maxDist;

        TntEntity nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (Entity e : mc.world.getEntities()) {
            if (e instanceof TntEntity tnt) {
                double dSq = tnt.squaredDistanceTo(mc.player);
                if (dSq <= maxDistSq && dSq < nearestDistSq) {
                    nearest = tnt;
                    nearestDistSq = dSq;
                }
            }
        }

        if (nearest == null) return;

        float seconds = nearest.getFuse() / 20.0f;
        double dist = Math.sqrt(nearestDistSq);

        float pulse = (float) (0.65 + 0.35 * Math.sin(System.currentTimeMillis() * 0.015));
        int alpha = (int) (pulse * 255);
        int borderCol = (alpha << 24) | 0xFF2836;

        String title = String.format(java.util.Locale.ROOT, "⚠ ДИНАМИТ: %.2fс (%.1fm)", seconds, dist);
        int textW = mc.textRenderer.getWidth(title);
        float pillW = textW + 30f;
        float pillH = 19f;
        float px = (screenWidth - pillW) / 2f;
        float py = 32f;

        // Apple Glass Warning Badge
        Render2D.shadow(context, px, py, pillW, pillH, 5f, 12f, 0x90000000);
        Render2D.rect(context, px, py, pillW, pillH, 5f, 0xDC0D111A);
        Render2D.outline(context, px, py, pillW, pillH, 5f, 1.2f, borderCol);

        context.drawItem(TNT_STACK, (int) px + 4, (int) py + 1);

        int textCol = seconds < 1.0f ? 0xFFFF3344 : 0xFFFFAA00;
        context.drawTextWithShadow(mc.textRenderer, title, (int) px + 23, (int) py + 6, textCol);
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!isEnabled() || mc.world == null || mc.player == null) return;

        float delta = tickCounter.getTickProgress(false);
        Vec3d camPos = camera.getCameraPos();
        TextRenderer textRenderer = mc.textRenderer;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof TntEntity tnt)) continue;
            if (tnt.squaredDistanceTo(mc.player) > MAX_RENDER_DIST_SQ) continue;

            int fuse = tnt.getFuse();
            float seconds = fuse / 20.0f;
            String fmt = format.get();
            String text;
            if ("Тики (80т)".equals(fmt)) {
                text = fuse + "т";
            } else if ("Оба (0.00с / 80т)".equals(fmt)) {
                text = String.format(java.util.Locale.ROOT, "%.2fс (%dт)", seconds, fuse);
            } else {
                text = String.format(java.util.Locale.ROOT, "%.2fс", seconds);
            }

            int textColor;
            if (gradientColor.get()) {
                if (seconds > 2.5f) {
                    float t = (seconds - 2.5f) / 1.5f;
                    textColor = net.doxaiz.hwhelper.util.Colors.lerp(0xFFFF9F0A, 0xFF30D158, t); // Apple Orange to Apple Green
                } else if (seconds > 1.0f) {
                    float t = (seconds - 1.0f) / 1.5f;
                    textColor = net.doxaiz.hwhelper.util.Colors.lerp(0xFFFF453A, 0xFFFF9F0A, t); // Apple Red to Apple Orange
                } else {
                    float pulse = (float) (0.85 + 0.15 * Math.sin(System.currentTimeMillis() * 0.02));
                    int r = Math.min(255, (int) (255 * pulse));
                    textColor = (0xFF << 24) | (r << 16) | (0x45 << 8) | 0x3A; // Pulsing Apple Red
                }
            } else {
                textColor = 0xFFFF453A;
            }

            Vec3d pos = tnt.getLerpedPos(delta);

            if (boxHighlight.get()) {
                Box box = new Box(pos.x - 0.5, pos.y, pos.z - 0.5, pos.x + 0.5, pos.y + 1.0, pos.z + 0.5);
                int fillAlpha = (int) ((1.0f - (seconds / 4.0f)) * 40 + 15);
                int fillColor = (fillAlpha << 24) | (textColor & 0x00FFFFFF);
                int outlineColor = (0xCC << 24) | (textColor & 0x00FFFFFF);
                Render3D.drawBox(box, fillColor, outlineColor, true, true, 1.2f);
            }

            if (blastRadiusRing.get()) {
                int ringCol = ((int) ((1.0f - (seconds / 4.0f)) * 140 + 40) << 24) | (textColor & 0x00FFFFFF);
                Render3D.drawCircle(new Vec3d(pos.x, pos.y + 0.05, pos.z), 7.0, 32, ringCol, 1.8f);
            }

            // 3D Billboard plate over TNT (Apple Liquid Glass Pill Style)
            matrices.push();
            matrices.translate(pos.x - camPos.x, pos.y + 1.42 - camPos.y, pos.z - camPos.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

            float textScale = 0.026f * scale.get();
            matrices.scale(-textScale, -textScale, textScale);

            int width = textRenderer.getWidth(text);
            float padX = 8.0f;
            float x0 = -width / 2.0f - padX;
            float y0 = -4.5f;
            float x1 = width / 2.0f + padX;
            float y1 = 13.5f;
            float frac = Math.max(0.0f, Math.min(1.0f, seconds / 4.0f));

            org.joml.Matrix4f mat = matrices.peek().getPositionMatrix();
            net.minecraft.client.render.VertexConsumer quads = consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads());

            // 1. Soft Ambient Drop Shadow Quad Plate
            drawRoundedQuad(quads, mat, x0 - 1.5f, y0 - 1.0f, x1 + 1.5f, y1 + 2.0f, 4.0f, 0x60000000);

            // 2. Outer Urgency Glass Hairline Border
            int borderCol = (0x99 << 24) | (textColor & 0x00FFFFFF);
            drawRoundedQuad(quads, mat, x0 - 0.7f, y0 - 0.7f, x1 + 0.7f, y1 + 0.7f, 3.6f, borderCol);

            // 3. Translucent Obsidian Glass Base
            drawRoundedQuad(quads, mat, x0, y0, x1, y1, 3.2f, 0xD8121626);

            // 4. Apple Top Specular Catch-light Line
            drawFlatQuad(quads, mat, x0 + 3.0f, y0 + 0.6f, x1 - 3.0f, y0 + 1.2f, 0x30FFFFFF);

            // 5. Rounded Countdown Capsule Track & Fill
            float trackY0 = y1 - 3.0f;
            float trackY1 = y1 - 1.2f;
            float trackX0 = x0 + 3.0f;
            float trackX1 = x1 - 3.0f;
            drawRoundedQuad(quads, mat, trackX0, trackY0, trackX1, trackY1, 0.9f, 0x48000000);
            float fillEnd = trackX0 + (trackX1 - trackX0) * frac;
            if (fillEnd > trackX0 + 0.5f) {
                drawRoundedQuad(quads, mat, trackX0, trackY0, fillEnd, trackY1, 0.9f, (0xFF << 24) | (textColor & 0x00FFFFFF));
            }

            // 6. Crisp Text
            textRenderer.draw(text, -width / 2.0f, -0.5f, textColor, true, mat, consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);

            matrices.pop();
        }
    }

    private static void drawFlatQuad(net.minecraft.client.render.VertexConsumer c, org.joml.Matrix4f mat, float x1, float y1, float x2, float y2, int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        c.vertex(mat, x1, y1, 0.0f).color(r, g, b, a);
        c.vertex(mat, x1, y2, 0.0f).color(r, g, b, a);
        c.vertex(mat, x2, y2, 0.0f).color(r, g, b, a);
        c.vertex(mat, x2, y1, 0.0f).color(r, g, b, a);
    }

    private static void drawTriangle(net.minecraft.client.render.VertexConsumer c, org.joml.Matrix4f mat, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        c.vertex(mat, x1, y1, 0.0f).color(r, g, b, a);
        c.vertex(mat, x2, y2, 0.0f).color(r, g, b, a);
        c.vertex(mat, x3, y3, 0.0f).color(r, g, b, a);
        c.vertex(mat, x3, y3, 0.0f).color(r, g, b, a);
    }

    private static void drawRoundedQuad(net.minecraft.client.render.VertexConsumer c, org.joml.Matrix4f mat, float x0, float y0, float x1, float y1, float r, int color) {
        if (x1 <= x0 || y1 <= y0) return;
        r = Math.min(r, Math.min((x1 - x0) / 2.0f, (y1 - y0) / 2.0f));
        if (r <= 0.2f) {
            drawFlatQuad(c, mat, x0, y0, x1, y1, color);
            return;
        }

        // Central cross quads
        drawFlatQuad(c, mat, x0 + r, y0, x1 - r, y1, color);
        drawFlatQuad(c, mat, x0, y0 + r, x0 + r, y1 - r, color);
        drawFlatQuad(c, mat, x1 - r, y0 + r, x1, y1 - r, color);

        // 4 Corner fans (3 triangle segments per corner)
        final int segs = 3;
        float cxTR = x1 - r, cyTR = y0 + r;
        float cxTL = x0 + r, cyTL = y0 + r;
        float cxBL = x0 + r, cyBL = y1 - r;
        float cxBR = x1 - r, cyBR = y1 - r;

        for (int i = 0; i < segs; i++) {
            float a1 = (float) (i * Math.PI / (2 * segs));
            float a2 = (float) ((i + 1) * Math.PI / (2 * segs));
            float c1 = (float) Math.cos(a1) * r, s1 = (float) Math.sin(a1) * r;
            float c2 = (float) Math.cos(a2) * r, s2 = (float) Math.sin(a2) * r;

            drawTriangle(c, mat, cxTR, cyTR, cxTR + c1, cyTR - s1, cxTR + c2, cyTR - s2, color);
            drawTriangle(c, mat, cxTL, cyTL, cxTL - s1, cyTL - c1, cxTL - s2, cyTL - c2, color);
            drawTriangle(c, mat, cxBL, cyBL, cxBL - c1, cyBL + s1, cxBL - c2, cyBL + s2, color);
            drawTriangle(c, mat, cxBR, cyBR, cxBR + s1, cyBR + c1, cxBR + s2, cyBR + c2, color);
        }
    }
}
