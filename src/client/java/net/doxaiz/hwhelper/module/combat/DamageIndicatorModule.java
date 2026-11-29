package net.doxaiz.hwhelper.module.combat;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render3D;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class DamageIndicatorModule extends Module implements Render3DListener, net.doxaiz.hwhelper.module.TickListener {

    public final ModeSetting animationStyle = add(new ModeSetting("Анимация",
            "Apple Spring Pop-up", "Плавный подъем", "Компактный PvP"));
    public final ModeSetting colorMode = add(new ModeSetting("Цветовая схема",
            "Динамический урон", "Акцент темы", "Свой цвет"));
    public final BooleanSetting showHeartIcon = add(new BooleanSetting("Иконка сердечка", true));
    public final BooleanSetting physicalSparks = add(new BooleanSetting("Физические искры", true));
    public final NumberSetting duration = add(new NumberSetting("Время жизни (мс)", 1200f, 400f, 3000f, 100f));
    public final NumberSetting textScale = add(new NumberSetting("Масштаб цифр", 1.0f, 0.5f, 2.0f, 0.1f));
    public final ColorSetting normalColor = add(new ColorSetting("Цвет урона", 0xFFFF7675));
    public final ColorSetting critColor = add(new ColorSetting("Цвет крита", 0xFFFFD700));

    public static final class Indicator {
        public final Vec3d position;
        public final String formattedText;
        public final int textWidth;
        public final boolean crit;
        public final float damage;
        public final long spawnTime;
        public final long lifetime;

        public Indicator(Vec3d position, float damage, boolean crit, long lifetime, boolean showHeart, MinecraftClient mc) {
            this.position = position;
            this.damage = damage;
            this.crit = crit;
            this.spawnTime = System.currentTimeMillis();
            this.lifetime = lifetime;

            String base = String.format(java.util.Locale.ROOT, "-%.1f", damage);
            if (crit) {
                this.formattedText = showHeart ? "★ " + base + " ❤" : "★ " + base;
            } else {
                this.formattedText = showHeart ? base + " ❤" : base;
            }
            this.textWidth = (mc != null && mc.textRenderer != null) ? mc.textRenderer.getWidth(this.formattedText) : 24;
        }

        public boolean isAlive() {
            return System.currentTimeMillis() - spawnTime < lifetime;
        }

        public float getProgress() {
            return Math.clamp((float) (System.currentTimeMillis() - spawnTime) / (float) lifetime, 0f, 1f);
        }
    }

    public static final class Spark {
        public Vec3d pos;
        public Vec3d vel;
        public final int color;
        public final long spawnTime;
        public final long lifetime;

        public Spark(Vec3d pos, Vec3d vel, int color, long lifetime) {
            this.pos = pos;
            this.vel = vel;
            this.color = color;
            this.spawnTime = System.currentTimeMillis();
            this.lifetime = lifetime;
        }

        public boolean isAlive() {
            return System.currentTimeMillis() - spawnTime < lifetime;
        }

        public float getProgress() {
            return Math.clamp((float) (System.currentTimeMillis() - spawnTime) / (float) lifetime, 0f, 1f);
        }
    }

    private final List<Indicator> indicators = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final List<Spark> sparks = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final java.util.Random random = new java.util.Random();
    private int lastMeleeEntityId = -1;
    private long lastMeleeTime = 0L;

    public DamageIndicatorModule() {
        super("Индикатор урона", "Отображение наносимого урона и критов над противниками с Apple Spring физикой", Category.COMBAT);
        enableByDefault();
    }

    public void recordMeleeHit(int entityId) {
        this.lastMeleeEntityId = entityId;
        this.lastMeleeTime = System.currentTimeMillis();
    }

    public boolean isRecentlyAttacked(int entityId) {
        return this.lastMeleeEntityId == entityId && (System.currentTimeMillis() - this.lastMeleeTime < 450L);
    }

    public void addDamage(Vec3d pos, float damage, boolean crit) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        indicators.add(new Indicator(pos, damage, crit, (long) duration.get().floatValue(), showHeartIcon.get(), mc));

        if (physicalSparks.get()) {
            int sparkColor = getIndicatorColor(damage, crit);
            int count = crit ? 8 : 5;
            for (int i = 0; i < count; i++) {
                Vec3d vel = new Vec3d(
                        (random.nextDouble() - 0.5) * 0.22,
                        random.nextDouble() * 0.16 + 0.06,
                        (random.nextDouble() - 0.5) * 0.22
                );
                sparks.add(new Spark(pos, vel, sparkColor, 450L + random.nextInt(250)));
            }
        }
    }

    private int getIndicatorColor(float damage, boolean crit) {
        String cm = colorMode.get();
        if ("Динамический урон".equals(cm)) {
            if (crit) {
                return 0xFFFFCC00; // Яркий золотой крит
            } else if (damage >= 8.0f) {
                return 0xFFFF2A55; // Сокрушительный кримсон
            } else if (damage >= 4.0f) {
                return 0xFFFF7675; // Кораллово-оранжевый
            } else {
                return 0xFFFFD166; // Золотисто-желтый легкий урон
            }
        } else if ("Акцент темы".equals(cm)) {
            int acc = Theme.accent();
            return crit ? Colors.lerp(acc, 0xFFFFCC00, 0.45f) : acc;
        } else {
            return crit ? critColor.getEffectiveColor() : normalColor.getEffectiveColor();
        }
    }

    @Override
    public void onTick() {
        if (!isEnabled()) {
            if (!indicators.isEmpty()) indicators.clear();
            if (!sparks.isEmpty()) sparks.clear();
            return;
        }
        sparks.removeIf(s -> !s.isAlive());
        for (Spark s : sparks) {
            s.pos = s.pos.add(s.vel);
            s.vel = s.vel.multiply(0.84).subtract(0, 0.032, 0);
        }
        indicators.removeIf(ind -> !ind.isAlive());
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        if (indicators.isEmpty() && sparks.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();

        // Render physical sparks
        if (!sparks.isEmpty()) {
            for (Spark s : sparks) {
                if (!s.isAlive()) continue;
                float p = s.getProgress();
                float alpha = 1.0f - p;
                int a = (int) (alpha * 240.0f);
                if (a <= 4) continue;
                int col = (a << 24) | (s.color & 0x00FFFFFF);

                Vec3d tail = s.pos.subtract(s.vel.multiply(1.4));
                Render3D.drawLine(tail, s.pos, col, 2.0f);
            }
        }

        if (indicators.isEmpty() || mc.textRenderer == null) return;

        Vec3d camPos = camera.getCameraPos();
        String style = animationStyle.get();
        float baseScale = textScale.get();

        for (Indicator ind : indicators) {
            if (!ind.isAlive()) continue;

            double dx = ind.position.x - camPos.x;
            double dy = ind.position.y - camPos.y;
            double dz = ind.position.z - camPos.z;

            // Frustum / distance clamp: 48 blocks max
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > 2304.0) continue;

            float progress = ind.getProgress();
            double yOffset;
            float scaleMultiplier;

            if ("Apple Spring Pop-up".equals(style)) {
                // Spring bounce on pop-up: quickly springs up, settles smoothly
                float springT = Math.min(1.0f, progress * 4.0f);
                scaleMultiplier = 1.0f + (float) Math.sin(springT * Math.PI) * 0.28f * (1.0f - springT);
                yOffset = Math.sin(progress * Math.PI * 0.5) * 0.85;
            } else if ("Компактный PvP".equals(style)) {
                scaleMultiplier = 0.88f;
                yOffset = progress * 0.45;
            } else {
                // Плавный подъем
                scaleMultiplier = 1.0f;
                yOffset = progress * 0.75;
            }

            int baseCol = getIndicatorColor(ind.damage, ind.crit);
            int alpha = Math.clamp(Math.round(255.0f * (1.0f - progress)), 10, 255);
            int renderColor = (alpha << 24) | (baseCol & 0x00FFFFFF);

            matrices.push();
            matrices.translate(dx, dy + yOffset, dz);
            matrices.multiply(camera.getRotation());
            float sc = -0.025f * baseScale * scaleMultiplier;
            matrices.scale(sc, sc, -sc);

            mc.textRenderer.draw(
                    ind.formattedText,
                    -ind.textWidth / 2.0f,
                    0,
                    renderColor,
                    true,
                    matrices.peek().getPositionMatrix(),
                    consumers,
                    net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH,
                    0x60000000,
                    0xF000F0
            );
            matrices.pop();
        }
    }
}
