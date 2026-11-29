package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render3D;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

public final class BlockOverlayModule extends Module implements Render3DListener {

    public final ModeSetting style = add(new ModeSetting("Стиль",
            "Плавное смещение", "Полный бокс", "Только грани", "Только контур", "Верхняя грань", "Волны (Shader)", "Нити / Сетка (Grid)"));
    public final BooleanSetting fill = add(new BooleanSetting("Заливка", true));
    public final BooleanSetting outline = add(new BooleanSetting("Контур", true));
    public final NumberSetting outlineWidth = add(new NumberSetting("Толщина линий", 2.0f, 1.0f, 5.0f, 0.5f));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета", "Акцент темы", "Свой цвет", "Радуга"));
    public final ColorSetting fillColor = add(new ColorSetting("Цвет заливки", 0x336C5CE7));
    public final ColorSetting outlineColor = add(new ColorSetting("Цвет контура", 0xFF6C5CE7));
    public final BooleanSetting hideVanillaOutline = add(new BooleanSetting("Скрыть ванильную рамку", true));

    private double smoothX, smoothY, smoothZ;
    private double smoothW = 1.0, smoothH = 1.0, smoothD = 1.0;
    private float smoothAlpha = 0.0f;
    private boolean hasTarget;

    public BlockOverlayModule() {
        super("Обводка блока", "Стильное плавное выделение целевого блока с анимацией и заливкой", Category.RENDER);
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean validTarget = isEnabled() && mc.world != null && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK;

        BlockHitResult hit = validTarget ? (BlockHitResult) mc.crosshairTarget : null;
        BlockPos pos = hit != null ? hit.getBlockPos() : null;
        BlockState state = (pos != null && mc.world != null) ? mc.world.getBlockState(pos) : null;
        VoxelShape shape = (state != null && !state.isAir()) ? state.getOutlineShape(mc.world, pos) : null;

        if (shape == null || shape.isEmpty()) {
            validTarget = false;
        }

        // Smooth alpha fade in / fade out
        float targetAlpha = validTarget ? 1.0f : 0.0f;
        smoothAlpha += (targetAlpha - smoothAlpha) * 0.25f;
        if (smoothAlpha <= 0.01f) {
            hasTarget = false;
            return;
        }

        Vec3d camPos = camera.getCameraPos();
        String st = style.get();

        Box targetBox = validTarget ? shape.getBoundingBox().offset(pos) : new Box(smoothX, smoothY, smoothZ, smoothX + smoothW, smoothY + smoothH, smoothZ + smoothD);

        if (validTarget) {
            double bw = targetBox.maxX - targetBox.minX;
            double bh = targetBox.maxY - targetBox.minY;
            double bd = targetBox.maxZ - targetBox.minZ;
            if (!hasTarget) {
                smoothX = targetBox.minX;
                smoothY = targetBox.minY;
                smoothZ = targetBox.minZ;
                smoothW = bw;
                smoothH = bh;
                smoothD = bd;
                hasTarget = true;
            } else {
                double speed = 0.35;
                smoothX += (targetBox.minX - smoothX) * speed;
                smoothY += (targetBox.minY - smoothY) * speed;
                smoothZ += (targetBox.minZ - smoothZ) * speed;
                smoothW += (bw - smoothW) * speed;
                smoothH += (bh - smoothH) * speed;
                smoothD += (bd - smoothD) * speed;
            }
        }

        Box renderBox = "Плавное смещение".equals(st) ?
                new Box(smoothX, smoothY, smoothZ, smoothX + smoothW, smoothY + smoothH, smoothZ + smoothD) :
                targetBox;

        // Resolve colors
        int baseOutline = outlineColor.getEffectiveColor();
        int baseFill = fillColor.getEffectiveColor();
        String cMode = colorMode.get();

        if ("Акцент темы".equals(cMode)) {
            baseOutline = Theme.accent();
            baseFill = Theme.accent(0.22f);
        } else if ("Радуга".equals(cMode)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            int rgb = java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f) & 0x00FFFFFF;
            baseOutline = 0xFF000000 | rgb;
            baseFill = 0x33000000 | rgb;
        }

        int oAlpha = (int) (((baseOutline >> 24) & 0xFF) * smoothAlpha);
        int fAlpha = (int) (((baseFill >> 24) & 0xFF) * smoothAlpha);
        int oColor = (oAlpha << 24) | (baseOutline & 0x00FFFFFF);
        int fColor = (fAlpha << 24) | (baseFill & 0x00FFFFFF);
        float width = outlineWidth.get();

        boolean doFill = fill.get() && !"Только контур".equals(st);
        boolean doOutline = outline.get() && !"Только грани".equals(st);

        // 1. Draw outline
        if (doOutline) {
            VertexConsumer lineConsumer = consumers.getBuffer(RenderLayers.lines());
            if ("Плавное смещение".equals(st) || pos == null) {
                VoxelShape smoothShape = VoxelShapes.cuboid(renderBox.offset(-renderBox.minX, -renderBox.minY, -renderBox.minZ));
                VertexRendering.drawOutline(matrices, lineConsumer, smoothShape, renderBox.minX - camPos.x, renderBox.minY - camPos.y, renderBox.minZ - camPos.z, oColor, width);
            } else if ("Верхняя грань".equals(st)) {
                double topY = renderBox.maxY + 0.005;
                Render3D.drawLine(renderBox.minX, topY, renderBox.minZ, renderBox.maxX, topY, renderBox.minZ, oColor, width);
                Render3D.drawLine(renderBox.maxX, topY, renderBox.minZ, renderBox.maxX, topY, renderBox.maxZ, oColor, width);
                Render3D.drawLine(renderBox.maxX, topY, renderBox.maxZ, renderBox.minX, topY, renderBox.maxZ, oColor, width);
                Render3D.drawLine(renderBox.minX, topY, renderBox.maxZ, renderBox.minX, topY, renderBox.minZ, oColor, width);
            } else {
                VertexRendering.drawOutline(matrices, lineConsumer, shape, pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z, oColor, width);
            }
            consumers.draw(RenderLayers.lines());
        }

        // 2. Draw fill / special face effects
        if (doFill) {
            VertexConsumer quadConsumer = consumers.getBuffer(RenderLayers.lightning());
            MatrixStack.Entry entry = matrices.peek();
            org.joml.Matrix4f mat = entry.getPositionMatrix();
            float minX = (float) (renderBox.minX - camPos.x);
            float minY = (float) (renderBox.minY - camPos.y);
            float minZ = (float) (renderBox.minZ - camPos.z);
            float maxX = (float) (renderBox.maxX - camPos.x);
            float maxY = (float) (renderBox.maxY - camPos.y);
            float maxZ = (float) (renderBox.maxZ - camPos.z);

            int fa = (fColor >> 24) & 0xFF;
            int fr = (fColor >> 16) & 0xFF;
            int fg = (fColor >> 8) & 0xFF;
            int fb = fColor & 0xFF;

            if ("Верхняя грань".equals(st)) {
                float topY = maxY + 0.003f;
                quadConsumer.vertex(mat, minX, topY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, topY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, topY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, topY, maxZ).color(fr, fg, fb, fa);
            } else {
                // Top
                quadConsumer.vertex(mat, minX, maxY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, maxY, maxZ).color(fr, fg, fb, fa);
                // Bottom
                quadConsumer.vertex(mat, minX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, minY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, minY, minZ).color(fr, fg, fb, fa);
                // North
                quadConsumer.vertex(mat, minX, minY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, minY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, maxY, minZ).color(fr, fg, fb, fa);
                // South
                quadConsumer.vertex(mat, maxX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, maxY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, maxZ).color(fr, fg, fb, fa);
                // West
                quadConsumer.vertex(mat, minX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, minY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, maxY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, minX, maxY, maxZ).color(fr, fg, fb, fa);
                // East
                quadConsumer.vertex(mat, maxX, minY, minZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, minY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, maxZ).color(fr, fg, fb, fa);
                quadConsumer.vertex(mat, maxX, maxY, minZ).color(fr, fg, fb, fa);
            }
            consumers.draw(RenderLayers.lightning());
        }

        // 3. Special styles (Shader wave, Grid)
        if ("Волны (Shader)".equals(st)) {
            long now = System.currentTimeMillis();
            float t = (now % 3000L) / 3000.0f;
            double waveY = renderBox.minY + (renderBox.maxY - renderBox.minY) * (0.5 + 0.5 * Math.sin(t * Math.PI * 2));
            float waveW = width * 1.5f;
            Render3D.drawLine(renderBox.minX, waveY, renderBox.minZ, renderBox.maxX, waveY, renderBox.minZ, oColor, waveW);
            Render3D.drawLine(renderBox.maxX, waveY, renderBox.minZ, renderBox.maxX, waveY, renderBox.maxZ, oColor, waveW);
            Render3D.drawLine(renderBox.maxX, waveY, renderBox.maxZ, renderBox.minX, waveY, renderBox.maxZ, oColor, waveW);
            Render3D.drawLine(renderBox.minX, waveY, renderBox.maxZ, renderBox.minX, waveY, renderBox.minZ, oColor, waveW);
        } else if ("Нити / Сетка (Grid)".equals(st)) {
            double midX = (renderBox.minX + renderBox.maxX) / 2.0;
            double midY = (renderBox.minY + renderBox.maxY) / 2.0;
            double midZ = (renderBox.minZ + renderBox.maxZ) / 2.0;
            Render3D.drawLine(midX, renderBox.minY, renderBox.minZ, midX, renderBox.maxY, renderBox.minZ, oColor, 1.2f);
            Render3D.drawLine(renderBox.minX, midY, renderBox.minZ, renderBox.maxX, midY, renderBox.minZ, oColor, 1.2f);
            Render3D.drawLine(midX, renderBox.minY, renderBox.maxZ, midX, renderBox.maxY, renderBox.maxZ, oColor, 1.2f);
            Render3D.drawLine(renderBox.minX, midY, renderBox.maxZ, renderBox.maxX, midY, renderBox.maxZ, oColor, 1.2f);
        }
    }
}
