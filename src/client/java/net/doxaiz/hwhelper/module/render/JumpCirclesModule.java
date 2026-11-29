package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.HwHelperClient;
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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class JumpCirclesModule extends Module implements Render3DListener, TickListener {

    public final ModeSetting style = add(new ModeSetting("Стиль",
            "Волна", "Кольцо", "Диск", "Куб 3D", "Цветок", "Неоновое кольцо (Neon Ring)",
            "Звёздная спираль (Star Spiral)", "Импульсный взрыв (Pulse Burst)",
            "Текстурный (Circle 1)", "Текстурный (Circle 2)"));
    public final ModeSetting easing = add(new ModeSetting("Анимация", "Обычная", "Эластичная", "Назад"));
    public final NumberSetting duration = add(new NumberSetting("Длительность (мс)", 900f, 300f, 2500f, 50f));
    public final NumberSetting radius = add(new NumberSetting("Радиус", 2.2f, 0.5f, 6.0f, 0.1f));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета", "Свой цвет", "Радуга", "Акцент темы"));
    public final ColorSetting color = add(new ColorSetting("Цвет круга", 0xFF00F0FF));

    private static final Identifier TEX_CIRCLE_1 = Identifier.of(HwHelperClient.MOD_ID, "textures/particles/texturex/circle.png");
    private static final Identifier TEX_CIRCLE_2 = Identifier.of(HwHelperClient.MOD_ID, "textures/particles/texturex/circle2.png");

    public static final class Circle {
        public final Vec3d position;
        public final long spawnTime;
        public final long duration;
        public final float maxRadius;
        public final int color;

        public Circle(Vec3d position, long duration, float maxRadius, int color) {
            this.position = position;
            this.spawnTime = System.currentTimeMillis();
            this.duration = duration;
            this.maxRadius = maxRadius;
            this.color = color;
        }

        public boolean isAlive() {
            return System.currentTimeMillis() - spawnTime < duration;
        }

        public float getProgress() {
            return (float) (System.currentTimeMillis() - spawnTime) / (float) duration;
        }
    }

    private static final List<Circle> CIRCLES = new CopyOnWriteArrayList<>();
    private boolean wasOnGround = true;
    private long lastJumpCircleTime = 0L;

    public JumpCirclesModule() {
        super("Круги прыжка", "Анимированные расширяющиеся круги, волны и 3D кольца на земле при прыжках", Category.RENDER, false);
    }

    public void onJump(PlayerEntity player) {
        if (!isEnabled() || player == null) return;
        long now = System.currentTimeMillis();
        if (now - lastJumpCircleTime < 200L) return;
        lastJumpCircleTime = now;

        Vec3d pPos = new Vec3d(player.getX(), player.getY(), player.getZ());
        int circleColor = resolveColor(now, pPos);
        CIRCLES.add(new Circle(
                pPos,
                (long) duration.get().floatValue(),
                radius.get(),
                circleColor
        ));
    }

    @Override
    public void onTick() {
        if (!isEnabled()) {
            if (!CIRCLES.isEmpty()) CIRCLES.clear();
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            CIRCLES.clear();
            return;
        }

        boolean onGround = mc.player.isOnGround();
        if (mc.player.isTouchingWater() || mc.player.isInLava() || mc.player.hasVehicle() || mc.player.isClimbing()) {
            wasOnGround = onGround;
            CIRCLES.removeIf(c -> !c.isAlive());
            return;
        }

        long now = System.currentTimeMillis();
        Vec3d pPos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        boolean jumping = mc.options.jumpKey.isPressed();
        // Trigger on jump start only, without duplicate landing triggers
        if (wasOnGround && !onGround && (jumping || mc.player.getVelocity().y > 0.06)) {
            if (now - lastJumpCircleTime >= 280L) {
                lastJumpCircleTime = now;
                int circleColor = resolveColor(now, pPos);
                if (CIRCLES.size() >= 16) CIRCLES.removeFirst();
                CIRCLES.add(new Circle(pPos, (long) duration.get().floatValue(), radius.get(), circleColor));
            }
        }

        wasOnGround = onGround;
        CIRCLES.removeIf(c -> !c.isAlive());
    }

    private static int getCircleColor(String cMode, Circle c, long now, int fadeAlpha) {
        if ("Радуга".equals(cMode)) {
            float hue = ((now + (long) (c.position.x * 200 + c.position.z * 200)) % 3000L) / 3000.0f;
            int rgb = java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f) & 0x00FFFFFF;
            return (fadeAlpha << 24) | rgb;
        } else if ("Акцент темы".equals(cMode)) {
            return (fadeAlpha << 24) | (Theme.accent() & 0x00FFFFFF);
        } else {
            return (fadeAlpha << 24) | (c.color & 0x00FFFFFF);
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        if (!isEnabled() || CIRCLES.isEmpty()) return;

        final int segs = 64; // Constant highest smooth quality
        String st = style.get();
        String cMode = colorMode.get();
        long now = System.currentTimeMillis();
        Vec3d camPos = camera.getCameraPos();
        MatrixStack.Entry entry = matrices.peek();
        org.joml.Matrix4f mat = entry.getPositionMatrix();

        // 1. Render Texture and 3D Cube styles
        for (Circle c : CIRCLES) {
            if (!c.isAlive()) continue;
            if (c.position.squaredDistanceTo(camPos) > 1600) continue; // Distance culling (40 blocks)

            float progress = c.getProgress();
            float currentRadius = switch (easing.get()) {
                case "Эластичная" -> c.maxRadius * easeOutElastic(progress);
                case "Назад" -> c.maxRadius * easeOutBack(progress);
                default -> c.maxRadius * (float) Math.sin(progress * Math.PI * 0.5);
            };
            int baseAlpha = (c.color >> 24) & 0xFF;
            if (baseAlpha == 0) baseAlpha = 220;
            int fadeAlpha = Math.round(baseAlpha * (1.0f - progress));
            if (fadeAlpha <= 2) continue;

            int activeColor = getCircleColor(cMode, c, now, fadeAlpha);
            double y = c.position.y + 0.02;

            Identifier tex = switch (st) {
                case "Текстурный (Circle 1)" -> TEX_CIRCLE_1;
                case "Текстурный (Circle 2)" -> TEX_CIRCLE_2;
                default -> null;
            };

            if (tex != null) {
                float rot = (float) ((now - c.spawnTime) * 0.1) % 360f;
                Render3D.drawGroundTexture(matrices, consumers, camera, tex, c.position, currentRadius, rot, activeColor);
            } else if ("Куб 3D".equals(st)) {
                double cs = currentRadius * 0.55;
                double rot = progress * Math.PI * 1.5;
                Vec3d cPos = new Vec3d(c.position.x, y + cs * 0.5, c.position.z);
                int fill = ((int)(fadeAlpha * 0.35f) << 24) | (activeColor & 0x00FFFFFF);
                Render3D.drawRotatedCube(cPos, cs, rot, rot * 0.5, 0, fill, activeColor, true, true, 1.8f);
            }
        }

        if ("Текстурный (Circle 1)".equals(st) || "Текстурный (Circle 2)".equals(st) || "Куб 3D".equals(st)) {
            return;
        }

        boolean hasActiveCircles = false;
        for (Circle c : CIRCLES) {
            if (c.isAlive() && c.position.squaredDistanceTo(camPos) <= 1600) {
                hasActiveCircles = true;
                break;
            }
        }
        if (!hasActiveCircles) return;

        // PASS 1: Quads & Fills (RenderLayers.lightning())
        VertexConsumer quadConsumer = consumers.getBuffer(RenderLayers.lightning());
        for (Circle c : CIRCLES) {
            if (!c.isAlive()) continue;
            if (c.position.squaredDistanceTo(camPos) > 1600) continue;

            float progress = c.getProgress();
            float currentRadius = switch (easing.get()) {
                case "Эластичная" -> c.maxRadius * easeOutElastic(progress);
                case "Назад" -> c.maxRadius * easeOutBack(progress);
                default -> c.maxRadius * (float) Math.sin(progress * Math.PI * 0.5);
            };
            int baseAlpha = (c.color >> 24) & 0xFF;
            if (baseAlpha == 0) baseAlpha = 220;
            int fadeAlpha = Math.round(baseAlpha * (1.0f - progress));
            if (fadeAlpha <= 2) continue;

            int activeColor = getCircleColor(cMode, c, now, fadeAlpha);
            int inA = (fadeAlpha * 35) / 100;
            int inR = (activeColor >> 16) & 0xFF;
            int inG = (activeColor >> 8) & 0xFF;
            int inB = activeColor & 0xFF;

            int outA = fadeAlpha;
            int outR = inR;
            int outG = inG;
            int outB = inB;

            float innerRadius = "Кольцо".equals(st) || "Неоновое кольцо (Neon Ring)".equals(st)
                    ? currentRadius * 0.92f
                    : ("Волна".equals(st) ? currentRadius * 0.75f : 0f);

            float cx = (float) (c.position.x - camPos.x);
            float cz = (float) (c.position.z - camPos.z);
            float ry = (float) (c.position.y + 0.02 - camPos.y);

            for (int i = 0; i < segs; i++) {
                double a1 = (i * 2.0 * Math.PI) / segs;
                double a2 = ((i + 1) * 2.0 * Math.PI) / segs;

                float r1 = currentRadius;
                float r2 = currentRadius;
                if ("Цветок".equals(st)) {
                    r1 *= (1.0f + (float) Math.sin(a1 * 6.0) * 0.15f);
                    r2 *= (1.0f + (float) Math.sin(a2 * 6.0) * 0.15f);
                } else if ("Звёздная спираль (Star Spiral)".equals(st)) {
                    r1 *= (1.0f + (float) Math.sin(a1 * 5.0 + progress * 6.0) * 0.25f);
                    r2 *= (1.0f + (float) Math.sin(a2 * 5.0 + progress * 6.0) * 0.25f);
                } else if ("Импульсный взрыв (Pulse Burst)".equals(st)) {
                    r1 *= (float) Math.pow(progress, 0.5);
                    r2 *= (float) Math.pow(progress, 0.5);
                }

                float cos1 = (float) Math.cos(a1);
                float sin1 = (float) Math.sin(a1);
                float cos2 = (float) Math.cos(a2);
                float sin2 = (float) Math.sin(a2);

                float ox1 = cx + cos1 * r1;
                float oz1 = cz + sin1 * r1;
                float ox2 = cx + cos2 * r2;
                float oz2 = cz + sin2 * r2;

                if ("Диск".equals(st)) {
                    quadConsumer.vertex(mat, cx, ry, cz).color(inR, inG, inB, inA);
                    quadConsumer.vertex(mat, ox1, ry, oz1).color(outR, outG, outB, outA);
                    quadConsumer.vertex(mat, ox2, ry, oz2).color(outR, outG, outB, outA);
                    quadConsumer.vertex(mat, cx, ry, cz).color(inR, inG, inB, inA);
                } else {
                    float ix1 = cx + cos1 * innerRadius;
                    float iz1 = cz + sin1 * innerRadius;
                    float ix2 = cx + cos2 * innerRadius;
                    float iz2 = cz + sin2 * innerRadius;

                    quadConsumer.vertex(mat, ix1, ry, iz1).color(inR, inG, inB, inA);
                    quadConsumer.vertex(mat, ox1, ry, oz1).color(outR, outG, outB, outA);
                    quadConsumer.vertex(mat, ox2, ry, oz2).color(outR, outG, outB, outA);
                    quadConsumer.vertex(mat, ix2, ry, iz2).color(inR, inG, inB, inA);
                }
            }
        }
        consumers.draw(RenderLayers.lightning());

        // PASS 2: Outlines & Lines (RenderLayers.lines())
        VertexConsumer lineConsumer = consumers.getBuffer(RenderLayers.lines());
        for (Circle c : CIRCLES) {
            if (!c.isAlive()) continue;
            if (c.position.squaredDistanceTo(camPos) > 1600) continue;

            float progress = c.getProgress();
            float currentRadius = switch (easing.get()) {
                case "Эластичная" -> c.maxRadius * easeOutElastic(progress);
                case "Назад" -> c.maxRadius * easeOutBack(progress);
                default -> c.maxRadius * (float) Math.sin(progress * Math.PI * 0.5);
            };
            int baseAlpha = (c.color >> 24) & 0xFF;
            if (baseAlpha == 0) baseAlpha = 220;
            int fadeAlpha = Math.round(baseAlpha * (1.0f - progress));
            if (fadeAlpha <= 2) continue;

            int activeColor = getCircleColor(cMode, c, now, fadeAlpha);
            int inA = (fadeAlpha * 35) / 100;
            int inR = (activeColor >> 16) & 0xFF;
            int inG = (activeColor >> 8) & 0xFF;
            int inB = activeColor & 0xFF;

            int outA = fadeAlpha;
            int outR = inR;
            int outG = inG;
            int outB = inB;

            float innerRadius = "Кольцо".equals(st) || "Неоновое кольцо (Neon Ring)".equals(st)
                    ? currentRadius * 0.92f
                    : ("Волна".equals(st) ? currentRadius * 0.75f : 0f);

            float cx = (float) (c.position.x - camPos.x);
            float cz = (float) (c.position.z - camPos.z);
            float ry = (float) (c.position.y + 0.02 - camPos.y);

            for (int i = 0; i < segs; i++) {
                double a1 = (i * 2.0 * Math.PI) / segs;
                double a2 = ((i + 1) * 2.0 * Math.PI) / segs;

                float r1 = currentRadius;
                float r2 = currentRadius;
                if ("Цветок".equals(st)) {
                    r1 *= (1.0f + (float) Math.sin(a1 * 6.0) * 0.15f);
                    r2 *= (1.0f + (float) Math.sin(a2 * 6.0) * 0.15f);
                } else if ("Звёздная спираль (Star Spiral)".equals(st)) {
                    r1 *= (1.0f + (float) Math.sin(a1 * 5.0 + progress * 6.0) * 0.25f);
                    r2 *= (1.0f + (float) Math.sin(a2 * 5.0 + progress * 6.0) * 0.25f);
                } else if ("Импульсный взрыв (Pulse Burst)".equals(st)) {
                    r1 *= (float) Math.pow(progress, 0.5);
                    r2 *= (float) Math.pow(progress, 0.5);
                }

                float cos1 = (float) Math.cos(a1);
                float sin1 = (float) Math.sin(a1);
                float cos2 = (float) Math.cos(a2);
                float sin2 = (float) Math.sin(a2);

                float ox1 = cx + cos1 * r1;
                float oz1 = cz + sin1 * r1;
                float ox2 = cx + cos2 * r2;
                float oz2 = cz + sin2 * r2;

                if ("Диск".equals(st)) {
                    lineConsumer.vertex(mat, ox1, ry, oz1).color(outR, outG, outB, outA).normal(entry, 0, 1, 0).lineWidth(1.5f);
                    lineConsumer.vertex(mat, ox2, ry, oz2).color(outR, outG, outB, outA).normal(entry, 0, 1, 0).lineWidth(1.5f);
                } else {
                    float ix1 = cx + cos1 * innerRadius;
                    float iz1 = cz + sin1 * innerRadius;
                    float ix2 = cx + cos2 * innerRadius;
                    float iz2 = cz + sin2 * innerRadius;

                    lineConsumer.vertex(mat, ox1, ry, oz1).color(outR, outG, outB, outA).normal(entry, 0, 1, 0).lineWidth(1.8f);
                    lineConsumer.vertex(mat, ox2, ry, oz2).color(outR, outG, outB, outA).normal(entry, 0, 1, 0).lineWidth(1.8f);
                    if ("Кольцо".equals(st) || "Волна".equals(st) || "Неоновое кольцо (Neon Ring)".equals(st)) {
                        lineConsumer.vertex(mat, ix1, ry, iz1).color(inR, inG, inB, inA).normal(entry, 0, 1, 0).lineWidth(1.2f);
                        lineConsumer.vertex(mat, ix2, ry, iz2).color(inR, inG, inB, inA).normal(entry, 0, 1, 0).lineWidth(1.2f);
                    }
                }
            }
        }
        consumers.draw(RenderLayers.lines());
    }

    public static void renderCircles(MatrixStack matrices, Vec3d camPos, VertexConsumerProvider consumers) {
        // Handled via onRender3D listener directly with consumers
    }

    private int resolveColor(long now, Vec3d pos) {
        String cMode = colorMode.get();
        if ("Радуга".equals(cMode)) {
            float hue = ((now + (long) (pos.x * 200 + pos.z * 200)) % 3000L) / 3000.0f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f) & 0x00FFFFFF);
        } else if ("Акцент темы".equals(cMode)) {
            return 0xFF000000 | (Theme.accent() & 0x00FFFFFF);
        }
        return color.getEffectiveColor();
    }

    private static float easeOutElastic(float x) {
        if (x <= 0.0f) return 0.0f;
        if (x >= 1.0f) return 1.0f;
        double c4 = (2.0 * Math.PI) / 3.0;
        return (float) (Math.pow(2.0, -10.0 * x) * Math.sin((x * 10.0 - 0.75) * c4) + 1.0);
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float) Math.pow(x - 1.0f, 3) + c1 * (float) Math.pow(x - 1.0f, 2);
    }
}
