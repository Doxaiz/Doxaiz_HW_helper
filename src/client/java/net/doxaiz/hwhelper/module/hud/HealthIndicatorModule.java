package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

public class HealthIndicatorModule extends Module {

    public final ModeSetting format = addSetting(new ModeSetting("Формат",
            "Только число (18.5)", "С единицей (18.5 HP)", "Сердечки (9❤)", "Проценты (92%)"));
    public final NumberSetting textScale = addSetting(new NumberSetting("Размер цифр", 6.5f, 4.5f, 10.0f, 0.5f));

    private float smoothHp = -1f;
    private float cardAlpha = 0f;
    private long lastTargetTime = 0L;
    private LivingEntity currentTarget = null;

    public HealthIndicatorModule() {
        super("Индикатор здоровья", "Показывает только точные цифры здоровья цели под прицелом без плашки, с динамическим цветом по HP.", Category.HUD, true);
    }

    public int getHealthColor(float health, float maxHealth) {
        float ratio = MathHelper.clamp(health / Math.max(1f, maxHealth), 0f, 1f);
        // Smooth Apple Health dynamic traffic light: Green (100%) -> Yellow (65%) -> Orange (35%) -> Red (0%)
        if (ratio >= 0.65f) {
            return Colors.lerp(0xFFFFD60A, 0xFF30D158, (ratio - 0.65f) / 0.35f);
        } else if (ratio >= 0.35f) {
            return Colors.lerp(0xFFFF9F0A, 0xFFFFD60A, (ratio - 0.35f) / 0.30f);
        } else {
            return Colors.lerp(0xFFFF3B30, 0xFFFF9F0A, ratio / 0.35f);
        }
    }

    public void render(DrawContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        Entity looked = mc.targetedEntity;
        long now = System.currentTimeMillis();

        if (looked instanceof LivingEntity living && living.isAlive()) {
            currentTarget = living;
            lastTargetTime = now;
        } else if (currentTarget != null && (now - lastTargetTime > 900L || !currentTarget.isAlive() || currentTarget.isRemoved())) {
            currentTarget = null;
        }

        float targetAlpha = (currentTarget != null) ? 1.0f : 0.0f;
        cardAlpha += (targetAlpha - cardAlpha) * 0.28f;

        if (cardAlpha < 0.03f || currentTarget == null) {
            if (currentTarget == null) smoothHp = -1f;
            return;
        }

        float hp = currentTarget.getHealth();
        float maxHp = Math.max(1f, currentTarget.getMaxHealth());

        if (smoothHp < 0f) {
            smoothHp = hp;
        } else {
            smoothHp += (hp - smoothHp) * 0.35f;
        }

        String fmt = format.get();
        String hpText;
        if ("Сердечки (9❤)".equals(fmt)) {
            int hearts = (int) Math.ceil(hp / 2.0);
            hpText = hearts + "❤";
        } else if ("Проценты (92%)".equals(fmt)) {
            int pct = (int) Math.round((hp / maxHp) * 100.0);
            hpText = pct + "%";
        } else if ("С единицей (18.5 HP)".equals(fmt)) {
            hpText = String.format(java.util.Locale.ROOT, "%.1f HP", hp);
        } else {
            hpText = String.format(java.util.Locale.ROOT, "%.1f", hp);
        }

        float sz = textScale.get();
        float hpW = Fonts.SEMIBOLD.width(hpText, sz);

        float cx = context.getScaledWindowWidth() / 2.0f;
        float cy = context.getScaledWindowHeight() / 2.0f + 16.0f;
        float startX = cx - hpW / 2.0f;

        int hpCol = Colors.withAlpha(getHealthColor(smoothHp, maxHp), cardAlpha);
        int shadowCol = Colors.withAlpha(0xC0000000, cardAlpha);

        Fonts.SEMIBOLD.draw(context, hpText, startX + 0.7f, cy + 0.7f, sz, shadowCol);
        Fonts.SEMIBOLD.draw(context, hpText, startX, cy, sz, hpCol);
    }
}
