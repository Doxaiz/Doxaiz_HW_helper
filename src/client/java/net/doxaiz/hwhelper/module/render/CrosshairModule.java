package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class CrosshairModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль",
            "Крестик", "CS-Cross", "Треугольник (Triangle)", "T-Cross", "Круг", "Точка",
            "Кольцо с точкой", "Шеврон (Chevron)", "Ромб (Diamond)", "Квадрат (Box)"));
    public final NumberSetting size = add(new NumberSetting("Размер", 5.5f, 2.0f, 16.0f, 0.5f));
    public final NumberSetting thickness = add(new NumberSetting("Толщина", 1.5f, 1.0f, 4.0f, 0.5f));
    public final NumberSetting gap = add(new NumberSetting("Зазор", 2.0f, 0.0f, 12.0f, 0.5f));
    public final BooleanSetting dynamicSpread = add(new BooleanSetting("Динамический разброс", true));
    public final BooleanSetting cooldownRing = add(new BooleanSetting("Индикатор атаки (Кольцо)", true));
    public final BooleanSetting dot = add(new BooleanSetting("Центральная точка", true));
    public final BooleanSetting outline = add(new BooleanSetting("Тёмная обводка", true));
    public final BooleanSetting targetReact = add(new BooleanSetting("Реакция на цель", true));
    public final BooleanSetting inertia = add(new BooleanSetting("Инерция движения мыши", true));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета", "Акцент темы", "Свой цвет"));
    public final ColorSetting color = add(new ColorSetting("Цвет прицела", 0xFF05D9E8));

    private float prevYaw;
    private float prevPitch;
    private boolean prevInit;

    private float smoothSpread;
    private float smoothCooldown = 1.0f;

    public CrosshairModule() {
        super("Прицел", "Кастомный киберспортивный прицел с поддержкой треугольника, CS-Cross, реакцией на цель и индикатором атаки", Category.HUD);
    }

    public void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getWindow() == null) return;
        render(ctx, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
    }

    public void render(DrawContext ctx, float screenW, float screenH) {
        if (!isEnabled()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;

        float cx = screenW / 2.0f;
        float cy = screenH / 2.0f;

        // Smooth Mouse Inertia
        if (inertia.get() && mc.player != null) {
            float curYaw = mc.player.getYaw();
            float curPitch = mc.player.getPitch();
            if (!prevInit) {
                prevYaw = curYaw;
                prevPitch = curPitch;
                prevInit = true;
            }
            float dYaw = (curYaw - prevYaw);
            float dPitch = (curPitch - prevPitch);
            // Wrap yaw delta
            while (dYaw > 180f) dYaw -= 360f;
            while (dYaw < -180f) dYaw += 360f;

            if (Float.isFinite(dYaw)) cx += Math.clamp(dYaw * 0.35f, -20.0f, 20.0f);
            if (Float.isFinite(dPitch)) cy += Math.clamp(dPitch * 0.35f, -20.0f, 20.0f);
            prevYaw += dYaw * 0.20f;
            prevPitch += dPitch * 0.20f;
        } else {
            prevInit = false;
        }

        float cooldown = 1.0f;
        float targetSpread = gap.get();
        if (mc.player != null) {
            cooldown = mc.player.getAttackCooldownProgress(0.0f);
            if (dynamicSpread.get()) {
                if (cooldown < 0.99f) targetSpread += (1.0f - cooldown) * 5.0f;
                if (mc.player.isSprinting()) targetSpread += 2.5f;
                else if (mc.player.getVelocity().horizontalLengthSquared() > 0.002) targetSpread += 1.0f;
            }
        }
        smoothSpread += (targetSpread - smoothSpread) * 0.25f;
        smoothCooldown += (cooldown - smoothCooldown) * 0.35f;
        float spread = smoothSpread;

        int col = "Акцент темы".equals(colorMode.get()) ? Theme.accent() : color.getEffectiveColor();
        if (targetReact.get() && mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult ehr && ehr.getEntity() instanceof net.minecraft.entity.LivingEntity) {
            col = 0xFFFF2E4C;
        }

        float sz = size.get();
        float th = thickness.get();
        String st = style.get();
        boolean out = outline.get();
        int outCol = 0xCC000000;

        // 1. Center dot
        if (dot.get() || "Точка".equals(st) || "Кольцо с точкой".equals(st)) {
            float dotSz = Math.max(1.8f, th);
            if (out) Render2D.circle(ctx, cx, cy, dotSz / 2f + 0.8f, outCol);
            Render2D.circle(ctx, cx, cy, dotSz / 2f, col);
        }

        // 2. High-Precision Crosshair Styles
        if ("Треугольник (Triangle)".equals(st)) {
            // Sleek modern tactical triangular crosshair (3 converging angular chevrons)
            float triDist = spread + sz;
            float wingLen = sz * 0.85f;
            for (int i = 0; i < 3; i++) {
                double angle = (i * 2.0 * Math.PI / 3.0) - Math.PI / 2.0;
                float px = (float) (cx + Math.cos(angle) * triDist);
                float py = (float) (cy + Math.sin(angle) * triDist);

                // Tangent vector for triangular ticks
                double tangent = angle + Math.PI / 2.0;
                float tx = (float) Math.cos(tangent) * wingLen * 0.5f;
                float ty = (float) Math.sin(tangent) * wingLen * 0.5f;

                // Center inward tick
                float inX = (float) Math.cos(angle + Math.PI) * (sz * 0.4f);
                float inY = (float) Math.sin(angle + Math.PI) * (sz * 0.4f);

                if (out) {
                    Render2D.line(ctx, px - tx, py - ty, px + inX, py + inY, th + 1.4f, outCol);
                    Render2D.line(ctx, px + tx, py + ty, px + inX, py + inY, th + 1.4f, outCol);
                }
                Render2D.line(ctx, px - tx, py - ty, px + inX, py + inY, th, col);
                Render2D.line(ctx, px + tx, py + ty, px + inX, py + inY, th, col);
            }
        } else if ("Крестик".equals(st)) {
            if (out) {
                Render2D.rect(ctx, cx - th / 2f - 0.75f, cy - spread - sz - 0.75f, th + 1.5f, sz + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - th / 2f - 0.75f, cy + spread - 0.75f, th + 1.5f, sz + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - spread - sz - 0.75f, cy - th / 2f - 0.75f, sz + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx + spread - 0.75f, cy - th / 2f - 0.75f, sz + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
            }
            Render2D.rect(ctx, cx - th / 2f, cy - spread - sz, th, sz, th / 2f, col);
            Render2D.rect(ctx, cx - th / 2f, cy + spread, th, sz, th / 2f, col);
            Render2D.rect(ctx, cx - spread - sz, cy - th / 2f, sz, th, th / 2f, col);
            Render2D.rect(ctx, cx + spread, cy - th / 2f, sz, th, th / 2f, col);
        } else if ("CS-Cross".equals(st)) {
            // Flat sharp Counter-Strike cross
            if (out) {
                Render2D.rect(ctx, cx - th / 2f - 1.0f, cy - spread - sz - 1.0f, th + 2.0f, sz + 2.0f, 0f, outCol);
                Render2D.rect(ctx, cx - th / 2f - 1.0f, cy + spread - 1.0f, th + 2.0f, sz + 2.0f, 0f, outCol);
                Render2D.rect(ctx, cx - spread - sz - 1.0f, cy - th / 2f - 1.0f, sz + 2.0f, th + 2.0f, 0f, outCol);
                Render2D.rect(ctx, cx + spread - 1.0f, cy - th / 2f - 1.0f, sz + 2.0f, th + 2.0f, 0f, outCol);
            }
            Render2D.rect(ctx, cx - th / 2f, cy - spread - sz, th, sz, 0f, col);
            Render2D.rect(ctx, cx - th / 2f, cy + spread, th, sz, 0f, col);
            Render2D.rect(ctx, cx - spread - sz, cy - th / 2f, sz, th, 0f, col);
            Render2D.rect(ctx, cx + spread, cy - th / 2f, sz, th, 0f, col);
        } else if ("T-Cross".equals(st)) {
            // T-shaped competitive reticle
            if (out) {
                Render2D.rect(ctx, cx - th / 2f - 0.75f, cy + spread - 0.75f, th + 1.5f, sz + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - spread - sz - 0.75f, cy - th / 2f - 0.75f, sz + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx + spread - 0.75f, cy - th / 2f - 0.75f, sz + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
            }
            Render2D.rect(ctx, cx - th / 2f, cy + spread, th, sz, th / 2f, col);
            Render2D.rect(ctx, cx - spread - sz, cy - th / 2f, sz, th, th / 2f, col);
            Render2D.rect(ctx, cx + spread, cy - th / 2f, sz, th, th / 2f, col);
        } else if ("Круг".equals(st) || "Кольцо с точкой".equals(st)) {
            float radius = spread + sz;
            if (out) Render2D.circleOutline(ctx, cx, cy, radius, th + 1.5f, outCol);
            Render2D.circleOutline(ctx, cx, cy, radius, th, col);
        } else if ("Шеврон (Chevron)".equals(st)) {
            float chevY = cy + spread;
            if (out) {
                Render2D.rect(ctx, cx - sz - 0.75f, cy - th / 2f - 0.75f, sz * 0.7f + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx + sz * 0.3f - 0.75f, cy - th / 2f - 0.75f, sz * 0.7f + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - sz * 0.6f - 0.75f, chevY - 0.75f, sz * 1.2f + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - th / 2f - 0.75f, chevY + th - 0.75f, th + 1.5f, sz * 0.5f + 1.5f, (th + 1.5f) / 2f, outCol);
            }
            Render2D.rect(ctx, cx - sz, cy - th / 2f, sz * 0.7f, th, th / 2f, col);
            Render2D.rect(ctx, cx + sz * 0.3f, cy - th / 2f, sz * 0.7f, th, th / 2f, col);
            Render2D.rect(ctx, cx - sz * 0.6f, chevY, sz * 1.2f, th, th / 2f, col);
            Render2D.rect(ctx, cx - th / 2f, chevY + th, th, sz * 0.5f, th / 2f, col);
        } else if ("Ромб (Diamond)".equals(st)) {
            float d = spread + sz;
            if (out) {
                Render2D.rect(ctx, cx - th / 2f - 0.75f, cy - d - 0.75f, th + 1.5f, th * 2f + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - th / 2f - 0.75f, cy + d - th * 2f - 0.75f, th + 1.5f, th * 2f + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx - d - 0.75f, cy - th / 2f - 0.75f, th * 2f + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
                Render2D.rect(ctx, cx + d - th * 2f - 0.75f, cy - th / 2f - 0.75f, th * 2f + 1.5f, th + 1.5f, (th + 1.5f) / 2f, outCol);
            }
            Render2D.rect(ctx, cx - th / 2f, cy - d, th, th * 2f, th / 2f, col);
            Render2D.rect(ctx, cx - th / 2f, cy + d - th * 2f, th, th * 2f, th / 2f, col);
            Render2D.rect(ctx, cx - d, cy - th / 2f, th * 2f, th, th / 2f, col);
            Render2D.rect(ctx, cx + d - th * 2f, cy - th / 2f, th * 2f, th, th / 2f, col);
        } else if ("Квадрат (Box)".equals(st)) {
            float b = spread + sz;
            float cornerLen = Math.max(3.0f, sz * 0.45f);
            if (out) {
                Render2D.rect(ctx, cx - b - 0.75f, cy - b - 0.75f, cornerLen + 1.5f, th + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx - b - 0.75f, cy - b - 0.75f, th + 1.5f, cornerLen + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx + b - cornerLen - 0.75f, cy - b - 0.75f, cornerLen + 1.5f, th + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx + b - th - 0.75f, cy - b - 0.75f, th + 1.5f, cornerLen + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx - b - 0.75f, cy + b - th - 0.75f, cornerLen + 1.5f, th + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx - b - 0.75f, cy + b - cornerLen - 0.75f, th + 1.5f, cornerLen + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx + b - cornerLen - 0.75f, cy + b - th - 0.75f, cornerLen + 1.5f, th + 1.5f, 0f, outCol);
                Render2D.rect(ctx, cx + b - th - 0.75f, cy + b - cornerLen - 0.75f, th + 1.5f, cornerLen + 1.5f, 0f, outCol);
            }
            Render2D.rect(ctx, cx - b, cy - b, cornerLen, th, 0f, col);
            Render2D.rect(ctx, cx - b, cy - b, th, cornerLen, 0f, col);
            Render2D.rect(ctx, cx + b - cornerLen, cy - b, cornerLen, th, 0f, col);
            Render2D.rect(ctx, cx + b - th, cy - b, th, cornerLen, 0f, col);
            Render2D.rect(ctx, cx - b, cy + b - th, cornerLen, th, 0f, col);
            Render2D.rect(ctx, cx - b, cy + b - cornerLen, th, cornerLen, 0f, col);
            Render2D.rect(ctx, cx + b - cornerLen, cy + b - th, cornerLen, th, 0f, col);
            Render2D.rect(ctx, cx + b - th, cy + b - cornerLen, th, cornerLen, 0f, col);
        }

        // 3. Attack recharge cooldown indicator (Smooth Anti-Aliased Ring Arc)
        if (cooldownRing.get() && smoothCooldown < 0.992f) {
            float ringRadius = spread + sz + 4.5f;
            int ringAlpha = Math.max(80, Math.min(240, (int) (240 * (0.35f + 0.65f * smoothCooldown))));
            int ringColor = (ringAlpha << 24) | (col & 0x00FFFFFF);

            // Subtle dark background track
            Render2D.circleOutline(ctx, cx, cy, ringRadius, 1.4f, 0x44000000);

            // Smooth anti-aliased recharging arc
            Render2D.arc(ctx, cx, cy, ringRadius, 1.75f, -90.0f, 360.0f * smoothCooldown, ringColor);
        }
    }
}
