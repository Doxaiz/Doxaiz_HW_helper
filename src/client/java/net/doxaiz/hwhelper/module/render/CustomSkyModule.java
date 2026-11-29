package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CustomSkyModule extends Module implements Render3DListener, TickListener {

    // Shader Atmosphere Mode
    public final ModeSetting shaderStyle = add(new ModeSetting("Шейдер неба",
            "Шейдер: Туманность (Nebula)",
            "Шейдер: Северное сияние (Aurora)",
            "Шейдер: Синтвейв 80s (Synthwave)",
            "Шейдер: Галактика (Galaxy Vortex)",
            "Шейдер: Киберпанк (Cyberpunk)",
            "Шейдер: Кровавая бездна (Blood Void)",
            "Шейдер: Звездный океан (Starlight Ocean)",
            "Без шейдера (Цвет)"));

    public final NumberSetting shaderSpeed = add(new NumberSetting("Скорость шейдера", 1.0f, 0.2f, 3.0f, 0.1f));
    public final NumberSetting shaderBrightness = add(new NumberSetting("Яркость шейдера", 0.85f, 0.2f, 1.5f, 0.05f));
    public final BooleanSetting horizonHaze = add(new BooleanSetting("Свечение горизонта", true));
    public final BooleanSetting celestialCorona = add(new BooleanSetting("Ореол солнца и луны", true));
    public final BooleanSetting celestialRotation = add(new BooleanSetting("Вращение небосвода", true));

    // Stars Controls
    public final BooleanSetting stars = add(new BooleanSetting("Мерцающие звезды", true));
    public final NumberSetting starCount = add(new NumberSetting("Количество звезд", 160f, 40f, 400f, 10f));
    public final NumberSetting starSize = add(new NumberSetting("Размер звезд", 1.0f, 0.4f, 2.5f, 0.1f));
    public final BooleanSetting starTwinkle = add(new BooleanSetting("Мерцание звезд", true));
    public final BooleanSetting coloredStars = add(new BooleanSetting("Разноцветные звезды", true));
    public final BooleanSetting shootingStars = add(new BooleanSetting("Падающие звёзды (Метеоры)", true));

    // Theme & Base Color
    public final ModeSetting mode = add(new ModeSetting("Тема неба",
            "Авто (под шейдер)", "Звездная туманность", "Кибер-закат", "Глубокий космос", "Северное сияние",
            "Кровавая луна", "Синтвейв 80s", "Сумерки", "Галактика",
            "Лавандовый сон", "Кислотный токсик", "Океанская бездна", "Кастом"));
    public final ColorSetting skyColor = add(new ColorSetting("Цвет неба", 0xFF0E0B22));

    // Time Changer Integration
    public final ModeSetting timePreset = add(new ModeSetting("Время суток",
            "Ванильное", "День (Day)", "Закат (Sunset)", "Полночь (Midnight)", "Кровавая луна (Blood Moon)", "Кастомное"));
    public final NumberSetting customTime = add(new NumberSetting("Время (тики)", 18000f, 0f, 24000f, 500f));

    // Fog & Ambience Controls
    public final ModeSetting fogMode = add(new ModeSetting("Режим тумана",
            "Под цвет неба", "Ванильный", "Без тумана", "Кастомный", "Неоновая дымка"));
    public final NumberSetting fogDistance = add(new NumberSetting("Дистанция тумана", 60.0f, 10.0f, 200.0f, 5.0f));
    public final ColorSetting fogColor = add(new ColorSetting("Цвет тумана", 0xFF140E2D));

    public static final class Star {
        public final double x, y, z;
        public final float size;
        public final int baseColor;
        public final float phase;
        public final float speed;
        public final boolean isBright;

        public Star(double x, double y, double z, float size, int baseColor, float phase, float speed, boolean isBright) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.baseColor = baseColor;
            this.phase = phase;
            this.speed = speed;
            this.isBright = isBright;
        }
    }

    private final List<Star> starList = new ArrayList<>();

    private static final double[][] NEBULA_LOBES = {
            {35.0, 75.0, -20.0, 48.0, 0xD6308F, 0x6C5CE7},
            {-45.0, 80.0, 30.0, 52.0, 0x00CEC9, 0x0984E3},
            {10.0, 88.0, 45.0, 44.0, 0x9B59B6, 0xFD79A8},
            {-25.0, 70.0, -50.0, 46.0, 0x00B894, 0x00CEC9},
            {55.0, 65.0, 35.0, 40.0, 0xE056FD, 0x341F97},
            {0.0, 95.0, -5.0, 38.0, 0xFEEAA7, 0xE17055}
    };

    public CustomSkyModule() {
        super("Кастомное небо", "Шейдерные эффекты небосвода: Аврора, Туманность, Синтвейв, Галактика и звёзды", Category.RENDER);
        generateStars();
    }

    private void generateStars() {
        starList.clear();
        int count = Math.round(starCount.get());
        Random rnd = new Random(133742L);

        for (int i = 0; i < count; i++) {
            double u = rnd.nextDouble();
            double v = rnd.nextDouble();
            double theta = u * 2.0 * Math.PI;
            double phi = Math.acos(2.0 * v - 1.0);
            double r = 105.0;

            double x = r * Math.sin(phi) * Math.cos(theta);
            double y = Math.abs(r * Math.cos(phi)) + 12.0; // upper hemisphere
            double z = r * Math.sin(phi) * Math.sin(theta);

            float sz = 0.6f + rnd.nextFloat() * 0.9f;
            float phase = rnd.nextFloat() * 6.28318f;
            float spd = 0.7f + rnd.nextFloat() * 1.6f;
            boolean isBright = rnd.nextFloat() < 0.18f;

            int col = 0xFFFFFFFF;
            if (coloredStars.get()) {
                float pick = rnd.nextFloat();
                if (pick < 0.28f) col = 0xFF74B9FF; // Blue giant
                else if (pick < 0.48f) col = 0xFFFDCB6E; // Warm golden star
                else if (pick < 0.58f) col = 0xFFFF7675; // Crimson dwarf
                else if (pick < 0.72f) col = 0xFFA0C4FF; // Cyan-white
            }

            starList.add(new Star(x, y, z, sz, col, phase, spd, isBright));
        }
    }

    public long getClientTime() {
        if (!isEnabled()) return -1;
        return switch (timePreset.get()) {
            case "День (Day)" -> 6000L;
            case "Закат (Sunset)" -> 12500L;
            case "Полночь (Midnight)" -> 18000L;
            case "Кровавая луна (Blood Moon)" -> 16000L;
            case "Кастомное" -> customTime.get().longValue();
            default -> -1L;
        };
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        long t = getClientTime();
        if (t >= 0) {
            mc.world.setTime(mc.world.getTime(), t, false);
        }

        if (starList.size() != Math.round(starCount.get())) {
            generateStars();
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!isEnabled() || mc.world == null || camera == null) return;

        Vec3d camPos = camera.getCameraPos();
        long now = System.currentTimeMillis();
        float delta = tickCounter.getTickProgress(false);
        float speed = shaderSpeed.get();
        float brightness = shaderBrightness.get();
        Matrix4f posMatrix = matrices.peek().getPositionMatrix();

        double rot = celestialRotation.get() ? ((now % 240000L) / 240000.0 * Math.PI * 2.0) : 0.0;

        // PASS 1: Quads & Triangles (RenderLayers.lightning())
        VertexConsumer quadConsumer = consumers.getBuffer(RenderLayers.lightning());

        // 1. Render Atmospheric Horizon Haze
        if (horizonHaze.get()) {
            renderHorizonHaze(quadConsumer, posMatrix, camPos, getEffectiveFogColor(), brightness);
        }

        // 2. Render Sun & Moon Corona Glow
        if (celestialCorona.get()) {
            renderCelestialCorona(quadConsumer, posMatrix, camPos, mc, delta, brightness);
        }

        // 3. Render Selected Sky Shader Quads
        String sh = shaderStyle.get();
        if ("Шейдер: Северное сияние (Aurora)".equals(sh)) {
            renderAuroraShader(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        } else if ("Шейдер: Туманность (Nebula)".equals(sh)) {
            renderNebulaShader(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        } else if ("Шейдер: Синтвейв 80s (Synthwave)".equals(sh)) {
            renderSynthwaveQuads(quadConsumer, posMatrix, camPos, now, speed, brightness);
        } else if ("Шейдер: Галактика (Galaxy Vortex)".equals(sh)) {
            renderGalaxyShader(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        } else if ("Шейдер: Киберпанк (Cyberpunk)".equals(sh)) {
            renderCyberpunkQuads(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        } else if ("Шейдер: Кровавая бездна (Blood Void)".equals(sh)) {
            renderBloodVoidShader(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        } else if ("Шейдер: Звездный океан (Starlight Ocean)".equals(sh)) {
            renderStarlightOceanShader(quadConsumer, posMatrix, camPos, now, speed, brightness, rot);
        }

        consumers.draw(RenderLayers.lightning());

        // PASS 2: Lines (RenderLayers.lines())
        boolean hasLines = ("Шейдер: Синтвейв 80s (Synthwave)".equals(sh)) ||
                           ("Шейдер: Киберпанк (Cyberpunk)".equals(sh)) ||
                           (stars.get() && !starList.isEmpty()) ||
                           shootingStars.get();

        if (hasLines) {
            VertexConsumer lineConsumer = consumers.getBuffer(RenderLayers.lines());
            MatrixStack.Entry entry = matrices.peek();

            if ("Шейдер: Синтвейв 80s (Synthwave)".equals(sh)) {
                renderSynthwaveGridLines(lineConsumer, entry, now, speed, brightness);
            } else if ("Шейдер: Киберпанк (Cyberpunk)".equals(sh)) {
                renderCyberpunkRingLines(lineConsumer, entry, now, speed, brightness, rot);
            }

            if (stars.get() && !starList.isEmpty()) {
                renderDynamicStars(lineConsumer, entry, camPos, now, rot);
            }

            if (shootingStars.get()) {
                renderShootingStars(lineConsumer, entry, now, brightness);
            }

            consumers.draw(RenderLayers.lines());
        }
    }

    // ==========================================
    // 1. HORIZON HAZE GRADIENT
    // ==========================================
    private void renderHorizonHaze(VertexConsumer c, Matrix4f mat, Vec3d cam, int color, float brightness) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int botA = Math.clamp((int) (140 * brightness), 10, 240);
        int botCol = (botA << 24) | (r << 16) | (g << 8) | b;
        int topCol = (r << 16) | (g << 8) | b; // 0 alpha

        int segs = 32;
        double radius = 260.0;
        double yBot = -25.0;
        double yTop = 52.0;

        for (int i = 0; i < segs; i++) {
            double a1 = (i * 2.0 * Math.PI) / segs;
            double a2 = ((i + 1) * 2.0 * Math.PI) / segs;

            float x1 = (float) (Math.cos(a1) * radius);
            float z1 = (float) (Math.sin(a1) * radius);
            float x2 = (float) (Math.cos(a2) * radius);
            float z2 = (float) (Math.sin(a2) * radius);

            vertex(c, mat, x1, (float) yBot, z1, botCol);
            vertex(c, mat, x2, (float) yBot, z2, botCol);
            vertex(c, mat, x2, (float) yTop, z2, topCol);
            vertex(c, mat, x1, (float) yTop, z1, topCol);
        }

        // Upper dome atmospheric cap
        int topA = Math.clamp((int) (90 * brightness), 5, 180);
        int domeTopCol = (topA << 24) | (r << 16) | (g << 8) | b;
        int domeMidCol = (0 << 24) | (r << 16) | (g << 8) | b;
        for (int i = 0; i < segs; i++) {
            double a1 = (i * 2.0 * Math.PI) / segs;
            double a2 = ((i + 1) * 2.0 * Math.PI) / segs;
            float x1 = (float) (Math.cos(a1) * radius);
            float z1 = (float) (Math.sin(a1) * radius);
            float x2 = (float) (Math.cos(a2) * radius);
            float z2 = (float) (Math.sin(a2) * radius);

            vertex(c, mat, x1, (float) yTop, z1, domeMidCol);
            vertex(c, mat, x2, (float) yTop, z2, domeMidCol);
            vertex(c, mat, 0.0f, 96.0f, 0.0f, domeTopCol);
            vertex(c, mat, 0.0f, 96.0f, 0.0f, domeTopCol);
        }
    }

    // ==========================================
    // 2. SUN & MOON CORONA GLOW
    // ==========================================
    private void renderCelestialCorona(VertexConsumer quads, Matrix4f mat, Vec3d cam, MinecraftClient mc, float delta, float brightness) {
        if (mc.world == null) return;
        long time = getClientTime();
        if (time < 0) time = mc.world.getTimeOfDay();
        double radAngle = ((time % 24000L) / 24000.0) * Math.PI * 2.0;

        // Sun world direction
        double sunX = -Math.sin(radAngle) * 98.0;
        double sunY = Math.cos(radAngle) * 98.0;
        double sunZ = 0.0;

        if (sunY > -15.0) {
            float sunA = Math.clamp((float) ((sunY + 15.0) / 30.0), 0.0f, 1.0f) * brightness;
            int coreCol = ((int) (220 * sunA) << 24) | 0xFFF9E7;
            int midCol = ((int) (130 * sunA) << 24) | 0xFFB84D;
            int outCol = (0 << 24) | 0xFF7700;

            renderGlowFan(quads, mat, (float) sunX, (float) sunY, (float) sunZ, 12.0f, coreCol, midCol);
            renderGlowFan(quads, mat, (float) sunX, (float) sunY, (float) sunZ, 26.0f, midCol, outCol);
        }

        // Moon is opposite to the sun
        double moonX = -sunX;
        double moonY = -sunY;
        double moonZ = 0.0;

        if (moonY > -15.0) {
            float moonA = Math.clamp((float) ((moonY + 15.0) / 30.0), 0.0f, 1.0f) * brightness;
            int mCoreCol = ((int) (190 * moonA) << 24) | 0xE0F7FA;
            int mMidCol = ((int) (100 * moonA) << 24) | 0x80DEEA;
            int mOutCol = (0 << 24) | 0x00ACC1;

            renderGlowFan(quads, mat, (float) moonX, (float) moonY, (float) moonZ, 10.0f, mCoreCol, mMidCol);
            renderGlowFan(quads, mat, (float) moonX, (float) moonY, (float) moonZ, 22.0f, mMidCol, mOutCol);
        }
    }

    private void renderGlowFan(VertexConsumer c, Matrix4f mat, float cx, float cy, float cz, float rad, int innerCol, int outerCol) {
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            double a1 = (i * 2.0 * Math.PI) / segs;
            double a2 = ((i + 1) * 2.0 * Math.PI) / segs;

            float x1 = cx + (float) (Math.cos(a1) * rad);
            float y1 = cy + (float) (Math.sin(a1) * rad);
            float x2 = cx + (float) (Math.cos(a2) * rad);
            float y2 = cy + (float) (Math.sin(a2) * rad);

            vertex(c, mat, cx, cy, cz, innerCol);
            vertex(c, mat, x1, y1, cz, outerCol);
            vertex(c, mat, x2, y2, cz, outerCol);
            vertex(c, mat, cx, cy, cz, innerCol);
        }
    }

    // ==========================================
    // 3. AURORA BOREALIS SHADER
    // ==========================================
    private void renderAuroraShader(VertexConsumer c, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        int curtains = 3;
        int segs = 30;

        for (int k = 0; k < curtains; k++) {
            double baseR = 100.0 + k * 16.0;
            double baseH = 18.0 + k * 8.0;
            double topH = baseH + 42.0 + k * 10.0;

            int bCol = ((int) (190 * brightness) << 24) | (k == 1 ? 0x00E5FF : 0x00FF88);
            int mCol = ((int) (130 * brightness) << 24) | (k == 0 ? 0x00E5FF : 0x9B59B6);
            int tCol = (0 << 24) | 0x9B59B6;

            for (int i = 0; i < segs; i++) {
                double u1 = (double) i / segs;
                double u2 = (double) (i + 1) / segs;
                double th1 = -1.15 + u1 * 2.3 + k * 0.18 + rot;
                double th2 = -1.15 + u2 * 2.3 + k * 0.18 + rot;

                double w1 = Math.sin(now * 0.0016 * speed + i * 0.32 + k * 1.7) * 12.0 + Math.cos(now * 0.0028 * speed + i * 0.2) * 5.0;
                double w2 = Math.sin(now * 0.0016 * speed + (i + 1) * 0.32 + k * 1.7) * 12.0 + Math.cos(now * 0.0028 * speed + (i + 1) * 0.2) * 5.0;

                float x1 = (float) ((baseR + w1) * Math.sin(th1));
                float z1 = (float) -((baseR + w1) * Math.cos(th1));
                float x2 = (float) ((baseR + w2) * Math.sin(th2));
                float z2 = (float) -((baseR + w2) * Math.cos(th2));

                vertex(c, mat, x1, (float) baseH, z1, bCol);
                vertex(c, mat, x2, (float) baseH, z2, bCol);
                vertex(c, mat, x2, (float) (baseH + (topH - baseH) * 0.5), z2, mCol);
                vertex(c, mat, x1, (float) (baseH + (topH - baseH) * 0.5), z1, mCol);

                vertex(c, mat, x1, (float) (baseH + (topH - baseH) * 0.5), z1, mCol);
                vertex(c, mat, x2, (float) (baseH + (topH - baseH) * 0.5), z2, mCol);
                vertex(c, mat, x2, (float) topH, z2, tCol);
                vertex(c, mat, x1, (float) topH, z1, tCol);
            }
        }
    }

    // ==========================================
    // 4. NEBULA COSMIC SHADER
    // ==========================================
    private void renderNebulaShader(VertexConsumer c, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        double drift = now * 0.0005 * speed + rot;

        for (int l = 0; l < NEBULA_LOBES.length; l++) {
            double[] lobe = NEBULA_LOBES[l];
            double ang = drift * (l % 2 == 0 ? 1.0 : -0.7) + l * 1.047;
            double lx = lobe[0] * Math.cos(ang) - lobe[2] * Math.sin(ang);
            double lz = lobe[0] * Math.sin(ang) + lobe[2] * Math.cos(ang);
            double ly = lobe[1];
            double rad = lobe[3];
            int c1 = (int) lobe[4];
            int c2 = (int) lobe[5];

            float pulse = (float) (0.8 + 0.2 * Math.sin(now * 0.0012 * speed + l * 1.5));
            int coreCol = ((int) (140 * brightness * pulse) << 24) | c1;
            int edgeCol = (0 << 24) | c2;

            int segs = 14;
            for (int i = 0; i < segs; i++) {
                double a1 = (i * 2.0 * Math.PI) / segs;
                double a2 = ((i + 1) * 2.0 * Math.PI) / segs;
                double r1 = rad * (1.0 + 0.25 * Math.sin(a1 * 3.0 + drift));
                double r2 = rad * (1.0 + 0.25 * Math.sin(a2 * 3.0 + drift));

                float x1 = (float) (lx + Math.cos(a1) * r1);
                float z1 = (float) (lz + Math.sin(a1) * r1);
                float x2 = (float) (lx + Math.cos(a2) * r2);
                float z2 = (float) (lz + Math.sin(a2) * r2);

                vertex(c, mat, (float) lx, (float) ly, (float) lz, coreCol);
                vertex(c, mat, x1, (float) (ly - 4.0), z1, edgeCol);
                vertex(c, mat, x2, (float) (ly - 4.0), z2, edgeCol);
                vertex(c, mat, (float) lx, (float) ly, (float) lz, coreCol);
            }
        }
    }

    // ==========================================
    // 5. SYNTHWAVE 80s RETRO SHADER
    // ==========================================
    private void renderSynthwaveQuads(VertexConsumer quads, Matrix4f mat, Vec3d cam, long now, float speed, float brightness) {
        double sunDist = 95.0;
        double sunRadius = 28.0;
        float sunY = 14.0f;
        int slices = 10;

        for (int i = 0; i < slices; i++) {
            float frac = (float) i / slices;
            float topFrac = (float) (i + 1) / slices;

            float gap = (1.0f - frac) * 0.35f;
            float y0 = (float) (sunY - sunRadius + frac * (sunRadius * 2.0f) + gap * 2.0f);
            float y1 = (float) (sunY - sunRadius + topFrac * (sunRadius * 2.0f));
            if (y0 >= y1) continue;

            float w0 = (float) Math.sqrt(Math.max(0.0, sunRadius * sunRadius - Math.pow(y0 - sunY, 2)));
            float w1 = (float) Math.sqrt(Math.max(0.0, sunRadius * sunRadius - Math.pow(y1 - sunY, 2)));

            int col = lerpColor(0xFFFF007F, 0xFFFEEAA7, frac);
            int aCol = ((int) (220 * brightness) << 24) | (col & 0x00FFFFFF);

            vertex(quads, mat, -w0, y0, (float) -sunDist, aCol);
            vertex(quads, mat, w0, y0, (float) -sunDist, aCol);
            vertex(quads, mat, w1, y1, (float) -sunDist, aCol);
            vertex(quads, mat, -w1, y1, (float) -sunDist, aCol);
        }
    }

    private void renderSynthwaveGridLines(VertexConsumer lines, MatrixStack.Entry entry, long now, float speed, float brightness) {
        int gridCol = ((int) (140 * brightness) << 24) | 0x00F5D4;
        float gridY = -6.0f;
        double gridZ0 = -10.0;
        double gridZ1 = -100.0;

        for (int x = -50; x <= 50; x += 10) {
            line(lines, entry, (float) (x * 1.8), gridY, (float) gridZ0, (float) (x * 0.2), gridY + 2.0f, (float) gridZ1, gridCol, 1.8f);
        }

        double scroll = (now * 0.002 * speed) % 1.0;
        for (int z = 1; z <= 12; z++) {
            double prog = (z + scroll) / 13.0;
            double pZ = gridZ0 + prog * (gridZ1 - gridZ0);
            float span = (float) (100.0 * (1.0 - prog * 0.7));
            int lineAlpha = (int) (160 * (1.0 - prog) * brightness);
            int lCol = (lineAlpha << 24) | 0xFF007F;
            line(lines, entry, -span, gridY + (float) (prog * 2.0), (float) pZ, span, gridY + (float) (prog * 2.0), (float) pZ, lCol, 1.6f);
        }
    }

    // ==========================================
    // 6. GALAXY VORTEX SHADER
    // ==========================================
    private void renderGalaxyShader(VertexConsumer c, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        double gRot = now * 0.0008 * speed + rot;
        float cy = 88.0f;

        int coreCol = ((int) (220 * brightness) << 24) | 0xFFFFFF;
        int midCol = ((int) (150 * brightness) << 24) | 0xFEEAA7;
        int outCol = (0 << 24) | 0x6C5CE7;

        renderGlowFan(c, mat, 0.0f, cy, 0.0f, 15.0f, coreCol, midCol);
        renderGlowFan(c, mat, 0.0f, cy, 0.0f, 32.0f, midCol, outCol);

        int arms = 4;
        int nodesPerArm = 18;

        for (int a = 0; a < arms; a++) {
            double armAngleBase = a * (Math.PI / 2.0) + gRot;
            int armCol1 = a % 2 == 0 ? 0x00CEC9 : 0xE056FD;
            int armCol2 = a % 2 == 0 ? 0x0984E3 : 0x6C5CE7;

            for (int n = 0; n < nodesPerArm; n++) {
                double r = 12.0 + n * 4.5;
                double th = armAngleBase + Math.log(r / 10.0) * 1.9;
                double x = Math.cos(th) * r;
                double z = Math.sin(th) * r;
                double rad = 7.0 + n * 0.45;

                float falloff = (float) (1.0 - (double) n / nodesPerArm);
                int nodeCore = ((int) (130 * falloff * brightness) << 24) | armCol1;
                int nodeEdge = (0 << 24) | armCol2;

                renderGlowFan(c, mat, (float) x, cy - (float) (n * 0.3), (float) z, (float) rad, nodeCore, nodeEdge);
            }
        }
    }

    // ==========================================
    // 7. CYBERPUNK DUSK SHADER
    // ==========================================
    private void renderCyberpunkQuads(VertexConsumer quads, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        for (int i = 0; i < 8; i++) {
            double ang = (i * 2.0 * Math.PI) / 8.0 + rot * 0.3;
            float px = (float) (Math.cos(ang) * 92.0);
            float pz = (float) (Math.sin(ang) * 92.0);
            int pCol = i % 2 == 0 ? 0x00F5D4 : 0xFF2A6D;
            int botA = ((int) (200 * brightness) << 24) | pCol;
            int topA = (0 << 24) | pCol;

            float pw = 2.5f;
            vertex(quads, mat, px - pw, -10.0f, pz, botA);
            vertex(quads, mat, px + pw, -10.0f, pz, botA);
            vertex(quads, mat, px + pw, 80.0f, pz, topA);
            vertex(quads, mat, px - pw, 80.0f, pz, topA);
        }
    }

    private void renderCyberpunkRingLines(VertexConsumer lines, MatrixStack.Entry entry, long now, float speed, float brightness, double rot) {
        int ringCol1 = ((int) (180 * brightness) << 24) | 0x00CEC9;
        int ringCol2 = ((int) (150 * brightness) << 24) | 0xFF007F;
        float cy = 75.0f;

        renderRingLines(lines, entry, 0.0f, cy, 0.0f, 40.0f, 32, ringCol1, 2.0f);
        renderRingLines(lines, entry, 0.0f, cy + 8.0f, 0.0f, 25.0f, 24, ringCol2, 2.0f);
        renderRingLines(lines, entry, 0.0f, cy - 6.0f, 0.0f, 60.0f, 40, ringCol1, 1.6f);
    }

    private void renderRingLines(VertexConsumer lines, MatrixStack.Entry entry, float cx, float cy, float cz, float rad, int segs, int col, float w) {
        for (int i = 0; i < segs; i++) {
            double a1 = (i * 2.0 * Math.PI) / segs;
            double a2 = ((i + 1) * 2.0 * Math.PI) / segs;
            float x1 = cx + (float) (Math.cos(a1) * rad);
            float z1 = cz + (float) (Math.sin(a1) * rad);
            float x2 = cx + (float) (Math.cos(a2) * rad);
            float z2 = cz + (float) (Math.sin(a2) * rad);
            line(lines, entry, x1, cy, z1, x2, cy, z2, col, w);
        }
    }

    // ==========================================
    // 8. BLOOD MOON VOID SHADER
    // ==========================================
    private void renderBloodVoidShader(VertexConsumer c, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        float cy = 80.0f;
        float pulse = (float) (0.75 + 0.25 * Math.sin(now * 0.002 * speed));

        int coreCol = ((int) (230 * brightness * pulse) << 24) | 0xFF1E27;
        int midCol = ((int) (140 * brightness) << 24) | 0x800020;
        int outCol = (0 << 24) | 0x300008;

        renderGlowFan(c, mat, 0.0f, cy, 0.0f, 18.0f, coreCol, midCol);
        renderGlowFan(c, mat, 0.0f, cy, 0.0f, 45.0f, midCol, outCol);

        int rays = 12;
        for (int i = 0; i < rays; i++) {
            double a1 = (i * 2.0 * Math.PI) / rays + rot;
            double a2 = a1 + 0.14;
            double rOuter = 75.0 + Math.sin(now * 0.003 * speed + i) * 12.0;

            float x1 = (float) (Math.cos(a1) * rOuter);
            float z1 = (float) (Math.sin(a1) * rOuter);
            float x2 = (float) (Math.cos(a2) * rOuter);
            float z2 = (float) (Math.sin(a2) * rOuter);

            vertex(c, mat, 0.0f, cy, 0.0f, midCol);
            vertex(c, mat, x1, cy - 8.0f, z1, outCol);
            vertex(c, mat, x2, cy - 8.0f, z2, outCol);
            vertex(c, mat, 0.0f, cy, 0.0f, midCol);
        }
    }

    // ==========================================
    // 9. STARLIGHT OCEAN SHADER
    // ==========================================
    private void renderStarlightOceanShader(VertexConsumer c, Matrix4f mat, Vec3d cam, long now, float speed, float brightness, double rot) {
        int rSegs = 20;
        double rStep = 4.5;

        for (int r = 1; r < 14; r++) {
            double rad1 = r * rStep;
            double rad2 = (r + 1) * rStep;

            for (int i = 0; i < rSegs; i++) {
                double a1 = (i * 2.0 * Math.PI) / rSegs + rot;
                double a2 = ((i + 1) * 2.0 * Math.PI) / rSegs + rot;

                double w1 = Math.sin(rad1 * 0.15 + now * 0.0018 * speed + i * 0.4) * 5.0;
                double w2 = Math.sin(rad2 * 0.15 + now * 0.0018 * speed + (i + 1) * 0.4) * 5.0;

                float x1 = (float) (Math.cos(a1) * rad1);
                float z1 = (float) (Math.sin(a1) * rad1);
                float y1 = (float) (75.0 + w1);

                float x2 = (float) (Math.cos(a2) * rad1);
                float z2 = (float) (Math.sin(a2) * rad1);
                float y2 = (float) (75.0 + w1);

                float x3 = (float) (Math.cos(a2) * rad2);
                float z3 = (float) (Math.sin(a2) * rad2);
                float y3 = (float) (75.0 + w2);

                float x4 = (float) (Math.cos(a1) * rad2);
                float z4 = (float) (Math.sin(a1) * rad2);
                float y4 = (float) (75.0 + w2);

                int waveCol = ((int) (90 * brightness) << 24) | (r % 2 == 0 ? 0x00CEC9 : 0x0984E3);
                vertex(c, mat, x1, y1, z1, waveCol);
                vertex(c, mat, x2, y2, z2, waveCol);
                vertex(c, mat, x3, y3, z3, waveCol);
                vertex(c, mat, x4, y4, z4, waveCol);
            }
        }
    }

    // ==========================================
    // 10. DYNAMIC MULTI-SPECTRAL STARFIELD
    // ==========================================
    private void renderDynamicStars(VertexConsumer lines, MatrixStack.Entry entry, Vec3d cam, long now, double rot) {
        float sz = starSize.get();
        boolean doTwinkle = starTwinkle.get();

        for (Star s : starList) {
            double rx = s.x * Math.cos(rot) - s.z * Math.sin(rot);
            double rz = s.x * Math.sin(rot) + s.z * Math.cos(rot);
            double ry = s.y;

            float tw = doTwinkle ? (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.sin(now * 0.003 * s.speed + s.phase))) : 1.0f;
            int a = (int) (tw * 230);
            if (a < 15) continue;
            int col = (a << 24) | (s.baseColor & 0x00FFFFFF);

            float half = 0.22f * sz * s.size;

            line(lines, entry, (float) rx, (float) (ry - half), (float) rz, (float) rx, (float) (ry + half), (float) rz, col, 1.8f);
            line(lines, entry, (float) (rx - half), (float) ry, (float) rz, (float) (rx + half), (float) ry, (float) rz, col, 1.8f);

            if (s.isBright && tw > 0.6f) {
                float ext = half * 1.8f;
                int flareCol = ((int) (a * 0.5f) << 24) | (s.baseColor & 0x00FFFFFF);
                line(lines, entry, (float) (rx - ext), (float) (ry - ext), (float) rz, (float) (rx + ext), (float) (ry + ext), (float) rz, flareCol, 1.2f);
                line(lines, entry, (float) (rx - ext), (float) (ry + ext), (float) rz, (float) (rx + ext), (float) (ry - ext), (float) rz, flareCol, 1.2f);
            }
        }
    }

    // ==========================================
    // 11. DYNAMIC SHOOTING STARS (METEORS)
    // ==========================================
    private void renderShootingStars(VertexConsumer lines, MatrixStack.Entry entry, long now, float brightness) {
        long cycle = 3800L;
        long t = now % cycle;
        long duration = 850L;
        if (t > duration) return;

        float prog = (float) t / (float) duration;
        long epoch = now / cycle;
        long seed = epoch * 6364136223846793005L + 1442695040888963407L;

        double angle = ((seed & 0xFFFF) % 360) * Math.PI / 180.0;
        double rStart = 92.0;
        double startY = 85.0 + (((seed >> 16) % 15) - 7);

        double sx = Math.cos(angle) * rStart;
        double sz = Math.sin(angle) * rStart;
        double dx = -Math.cos(angle + 0.5) * 50.0;
        double dy = -30.0;
        double dz = -Math.sin(angle + 0.5) * 50.0;

        double curX = sx + dx * prog;
        double curY = startY + dy * prog;
        double curZ = sz + dz * prog;

        float tailLen = 0.28f;
        float tailProg = Math.max(0.0f, prog - tailLen);
        double tailX = sx + dx * tailProg;
        double tailY = startY + dy * tailProg;
        double tailZ = sz + dz * tailProg;

        float fade = (float) Math.sin(prog * Math.PI);
        int alpha = (int) (240 * fade * brightness);
        if (alpha <= 10) return;
        int col = (alpha << 24) | 0xFFFFFF;

        line(lines, entry, (float) tailX, (float) tailY, (float) tailZ, (float) curX, (float) curY, (float) curZ, col, 2.5f);
    }

    // ==========================================
    // HELPER PRIMITIVES
    // ==========================================
    private static void vertex(VertexConsumer c, Matrix4f mat, float x, float y, float z, int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        c.vertex(mat, x, y, z).color(r, g, b, a);
    }

    private static void line(VertexConsumer c, MatrixStack.Entry entry, float x1, float y1, float z1, float x2, float y2, float z2, int color, float w) {
        int a = (color >> 24) & 0xFF;
        if (a == 0) a = 255;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 0.0001f) {
            dx /= len; dy /= len; dz /= len;
        } else {
            dy = 1.0f;
        }

        c.vertex(entry, x1, y1, z1).color(r, g, b, a).normal(entry, dx, dy, dz).lineWidth(w);
        c.vertex(entry, x2, y2, z2).color(r, g, b, a).normal(entry, dx, dy, dz).lineWidth(w);
    }

    private static int lerpColor(int c1, int c2, float t) {
        t = Math.clamp(t, 0.0f, 1.0f);
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public int getEffectiveSkyColor() {
        String theme = mode.get();
        if ("Авто (под шейдер)".equals(theme)) {
            String sh = shaderStyle.get();
            if (sh.contains("Северное сияние")) return 0xFF05121A;
            if (sh.contains("Синтвейв")) return 0xFF1A0A2A;
            if (sh.contains("Галактика")) return 0xFF070514;
            if (sh.contains("Киберпанк")) return 0xFF160824;
            if (sh.contains("Кровавая бездна")) return 0xFF180407;
            if (sh.contains("Звездный океан")) return 0xFF041026;
            return 0xFF0D0B24; // Nebula
        }
        return switch (theme) {
            case "Звездная туманность" -> 0xFF2D114D;
            case "Кибер-закат" -> 0xFFFF2A6D;
            case "Глубокий космос" -> 0xFF050510;
            case "Северное сияние" -> 0xFF00B894;
            case "Кровавая луна" -> 0xFFD63031;
            case "Синтвейв 80s" -> 0xFF6C5CE7;
            case "Сумерки" -> 0xFF192A56;
            case "Галактика" -> 0xFF341F97;
            case "Лавандовый сон" -> 0xFFE056FD;
            case "Кислотный токсик" -> 0xFF00E676;
            case "Океанская бездна" -> 0xFF00CEC9;
            default -> skyColor.getEffectiveColor();
        };
    }

    public int getEffectiveFogColor() {
        String fm = fogMode.get();
        if ("Под цвет неба".equals(fm)) {
            int sc = getEffectiveSkyColor();
            int r = (int) (((sc >> 16) & 0xFF) * 0.75f);
            int g = (int) (((sc >> 8) & 0xFF) * 0.75f);
            int b = (int) ((sc & 0xFF) * 0.75f);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        return fogColor.getEffectiveColor();
    }
}
