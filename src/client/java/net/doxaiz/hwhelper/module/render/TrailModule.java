package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class TrailModule extends Module implements TickListener, Render3DListener {

    public final ModeSetting mode = add(new ModeSetting("Режим",
            "Широкая лента", "Линия", "Неон", "Точки", "Кубики", "Искры",
            "3D Спираль (Spiral)", "Двойная лента (Double Ribbon)", "Кибер-глифы (Cyber Glyphs)"));
    public final NumberSetting lifetime = add(new NumberSetting("Длительность (сек)", 1.2f, 0.4f, 3.0f, 0.1f));
    public final NumberSetting thickness = add(new NumberSetting("Толщина", 2.2f, 1.0f, 5.0f, 0.2f));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета", "Акцент темы", "Свой цвет", "Радуга"));
    public final ColorSetting color = add(new ColorSetting("Цвет следа", 0xFF00FF9F));

    // Compatibility getter
    public final NumberSetting width = thickness;

    private static class TrailPoint {
        final double x, y, z;
        final long time;

        TrailPoint(double x, double y, double z, long time) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.time = time;
        }
    }

    private final List<TrailPoint> points = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final double MAX_CULL_DIST_SQ = 48.0 * 48.0;

    public TrailModule() {
        super("Trails", "Светящийся след (шлейф/лента/кубы) за игроком при беге и движении", Category.RENDER, false);
    }

    public int getColor() {
        String cMode = colorMode.get();
        if ("Радуга".equals(cMode)) {
            float hue = (System.currentTimeMillis() % 3000L) / 3000.0f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.75f, 1.0f) & 0x00FFFFFF);
        } else if ("Акцент темы".equals(cMode)) {
            return 0xFF000000 | (Theme.accent() & 0x00FFFFFF);
        }
        return color.getEffectiveColor();
    }

    @Override
    public void onTick() {
        if (!isEnabled()) {
            if (!points.isEmpty()) points.clear();
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            points.clear();
            return;
        }

        long now = System.currentTimeMillis();
        long maxAge = (long) (lifetime.get() * 1000);

        points.removeIf(pt -> now - pt.time > maxAge);

        double px = mc.player.getX();
        double py = mc.player.getY() + 0.15;
        double pz = mc.player.getZ();

        // Throttling: only record point if player moved at least 0.05 blocks
        if (points.isEmpty()) {
            points.add(new TrailPoint(px, py, pz, now));
        } else {
            TrailPoint last = points.get(points.size() - 1);
            double dx = px - last.x;
            double dy = py - last.y;
            double dz = pz - last.z;
            if (dx * dx + dy * dy + dz * dz > 0.0025) {
                points.add(new TrailPoint(px, py, pz, now));
            }
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        if (!isEnabled() || points.size() < 2) return;

        long now = System.currentTimeMillis();
        long maxAge = (long) (lifetime.get() * 1000);
        int baseColor = color.getEffectiveColor();
        float w = thickness.get();
        String m = mode.get();
        String cMode = colorMode.get();
        Vec3d camPos = camera.getCameraPos();
        MatrixStack.Entry entry = matrices.peek();
        org.joml.Matrix4f mat = entry.getPositionMatrix();

        float camX = (float) camPos.x;
        float camY = (float) camPos.y;
        float camZ = (float) camPos.z;

        if ("Широкая лента".equals(m) || "Кубики".equals(m)) {
            VertexConsumer quadConsumer = consumers.getBuffer(RenderLayers.lightning());
            for (int i = 0; i < points.size() - 1; i++) {
                TrailPoint p1 = points.get(i);
                TrailPoint p2 = points.get(i + 1);

                double dCamX = p1.x - camPos.x;
                double dCamY = p1.y - camPos.y;
                double dCamZ = p1.z - camPos.z;
                if (dCamX * dCamX + dCamY * dCamY + dCamZ * dCamZ > MAX_CULL_DIST_SQ) continue;

                float ageFrac = 1.0f - (float) (now - p1.time) / maxAge;
                if (ageFrac <= 0.02f) continue;

                int alpha = (int) (ageFrac * 230);
                int segColor;
                if ("Радуга".equals(cMode)) {
                    float hue = ((now + (long) (p1.x * 150 + p1.z * 150)) % 3000L) / 3000.0f;
                    int rgb = java.awt.Color.HSBtoRGB(hue, 0.75f, 1.0f) & 0x00FFFFFF;
                    segColor = (alpha << 24) | rgb;
                } else if ("Акцент темы".equals(cMode)) {
                    segColor = (alpha << 24) | (Theme.accent() & 0x00FFFFFF);
                } else {
                    segColor = (alpha << 24) | (baseColor & 0x00FFFFFF);
                }

                float x1 = (float) (p1.x - camX);
                float y1 = (float) (p1.y - camY);
                float z1 = (float) (p1.z - camZ);
                float x2 = (float) (p2.x - camX);
                float y2 = (float) (p2.y - camY);
                float z2 = (float) (p2.z - camZ);

                int a = (segColor >> 24) & 0xFF;
                int r = (segColor >> 16) & 0xFF;
                int g = (segColor >> 8) & 0xFF;
                int b = segColor & 0xFF;

                if ("Широкая лента".equals(m)) {
                    float upH = (float) (0.32 * (w / 2.2));
                    quadConsumer.vertex(mat, x1, y1 - upH, z1).color(r, g, b, a);
                    quadConsumer.vertex(mat, x1, y1 + upH, z1).color(r, g, b, a);
                    quadConsumer.vertex(mat, x2, y2 + upH, z2).color(r, g, b, a);
                    quadConsumer.vertex(mat, x2, y2 - upH, z2).color(r, g, b, a);
                } else {
                    float s = (float) (0.04 * w);
                    quadConsumer.vertex(mat, x1 - s, y1 + s, z1 - s).color(r, g, b, a / 3);
                    quadConsumer.vertex(mat, x1 + s, y1 + s, z1 - s).color(r, g, b, a / 3);
                    quadConsumer.vertex(mat, x1 + s, y1 + s, z1 + s).color(r, g, b, a / 3);
                    quadConsumer.vertex(mat, x1 - s, y1 + s, z1 + s).color(r, g, b, a / 3);
                }
            }
            consumers.draw(RenderLayers.lightning());

            if ("Широкая лента".equals(m)) {
                VertexConsumer lineConsumer = consumers.getBuffer(RenderLayers.lines());
                for (int i = 0; i < points.size() - 1; i++) {
                    TrailPoint p1 = points.get(i);
                    TrailPoint p2 = points.get(i + 1);

                    double dCamX = p1.x - camPos.x;
                    double dCamY = p1.y - camPos.y;
                    double dCamZ = p1.z - camPos.z;
                    if (dCamX * dCamX + dCamY * dCamY + dCamZ * dCamZ > MAX_CULL_DIST_SQ) continue;

                    float ageFrac = 1.0f - (float) (now - p1.time) / maxAge;
                    if (ageFrac <= 0.02f) continue;

                    int alpha = (int) (ageFrac * 230);
                    int segColor;
                    if ("Радуга".equals(cMode)) {
                        float hue = ((now + (long) (p1.x * 150 + p1.z * 150)) % 3000L) / 3000.0f;
                        int rgb = java.awt.Color.HSBtoRGB(hue, 0.75f, 1.0f) & 0x00FFFFFF;
                        segColor = (alpha << 24) | rgb;
                    } else if ("Акцент темы".equals(cMode)) {
                        segColor = (alpha << 24) | (Theme.accent() & 0x00FFFFFF);
                    } else {
                        segColor = (alpha << 24) | (baseColor & 0x00FFFFFF);
                    }

                    float x1 = (float) (p1.x - camX);
                    float y1 = (float) (p1.y - camY);
                    float z1 = (float) (p1.z - camZ);
                    float x2 = (float) (p2.x - camX);
                    float y2 = (float) (p2.y - camY);
                    float z2 = (float) (p2.z - camZ);

                    int a = (segColor >> 24) & 0xFF;
                    int r = (segColor >> 16) & 0xFF;
                    int g = (segColor >> 8) & 0xFF;
                    int b = segColor & 0xFF;

                    float upH = (float) (0.32 * (w / 2.2));
                    lineConsumer.vertex(mat, x1, y1 + upH, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(1.2f);
                    lineConsumer.vertex(mat, x2, y2 + upH, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(1.2f);
                }
                consumers.draw(RenderLayers.lines());
            }
            return;
        }

        VertexConsumer lineConsumer = consumers.getBuffer(RenderLayers.lines());
        for (int i = 0; i < points.size() - 1; i++) {
            TrailPoint p1 = points.get(i);
            TrailPoint p2 = points.get(i + 1);

            double dCamX = p1.x - camPos.x;
            double dCamY = p1.y - camPos.y;
            double dCamZ = p1.z - camPos.z;
            if (dCamX * dCamX + dCamY * dCamY + dCamZ * dCamZ > MAX_CULL_DIST_SQ) continue;

            float ageFrac = 1.0f - (float) (now - p1.time) / maxAge;
            if (ageFrac <= 0.02f) continue;

            int alpha = (int) (ageFrac * 230);
            int segColor;
            if ("Радуга".equals(cMode)) {
                float hue = ((now + (long) (p1.x * 150 + p1.z * 150)) % 3000L) / 3000.0f;
                int rgb = java.awt.Color.HSBtoRGB(hue, 0.75f, 1.0f) & 0x00FFFFFF;
                segColor = (alpha << 24) | rgb;
            } else if ("Акцент темы".equals(cMode)) {
                segColor = (alpha << 24) | (Theme.accent() & 0x00FFFFFF);
            } else {
                segColor = (alpha << 24) | (baseColor & 0x00FFFFFF);
            }

            float x1 = (float) (p1.x - camX);
            float y1 = (float) (p1.y - camY);
            float z1 = (float) (p1.z - camZ);
            float x2 = (float) (p2.x - camX);
            float y2 = (float) (p2.y - camY);
            float z2 = (float) (p2.z - camZ);

            int a = (segColor >> 24) & 0xFF;
            int r = (segColor >> 16) & 0xFF;
            int g = (segColor >> 8) & 0xFF;
            int b = segColor & 0xFF;

            switch (m) {
                case "Точки" -> {
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.6f);
                    lineConsumer.vertex(mat, x1, y1 + 0.06f, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.6f);
                }
                case "Неон" -> {
                    int halfA = a / 2;
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, halfA).normal(entry, 0, 1, 0).lineWidth(w * 2.2f);
                    lineConsumer.vertex(mat, x2, y2, z2).color(r, g, b, halfA).normal(entry, 0, 1, 0).lineWidth(w * 2.2f);
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                    lineConsumer.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                }
                case "Искры" -> {
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.5f);
                    lineConsumer.vertex(mat, x1, y1 + (float)(0.12 * w), z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.5f);
                }
                case "3D Спираль (Spiral)" -> {
                    double angle = (p1.time * 0.012);
                    float spOffsetX = (float) (Math.cos(angle) * 0.22 * w);
                    float spOffsetY = (float) (Math.sin(angle) * 0.22 * w);
                    lineConsumer.vertex(mat, x1 + spOffsetX, y1 + spOffsetY, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.4f);
                    lineConsumer.vertex(mat, x2 + spOffsetX, y2 + spOffsetY, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.4f);
                }
                case "Двойная лента (Double Ribbon)" -> {
                    float ribbonOffset = (float) (0.16 * w);
                    lineConsumer.vertex(mat, x1, y1 + ribbonOffset, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.2f);
                    lineConsumer.vertex(mat, x2, y2 + ribbonOffset, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.2f);
                    lineConsumer.vertex(mat, x1, y1 - ribbonOffset, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.2f);
                    lineConsumer.vertex(mat, x2, y2 - ribbonOffset, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w * 1.2f);
                }
                case "Кибер-глифы (Cyber Glyphs)" -> {
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                    lineConsumer.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                    if (i % 2 == 0) {
                        lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a / 2).normal(entry, 0, 1, 0).lineWidth(1.2f);
                        lineConsumer.vertex(mat, x1, y1 + 0.25f, z1).color(r, g, b, a / 2).normal(entry, 0, 1, 0).lineWidth(1.2f);
                    }
                }
                default -> {
                    lineConsumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                    lineConsumer.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(entry, 0, 1, 0).lineWidth(w);
                }
            }
        }
        consumers.draw(RenderLayers.lines());
    }

    public static void renderTrail(MatrixStack matrices, Vec3d camPos, VertexConsumerProvider consumers, int colorRgb, float ribbonWidth) {
    }
}
