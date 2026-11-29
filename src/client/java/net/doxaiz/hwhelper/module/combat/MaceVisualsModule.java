package net.doxaiz.hwhelper.module.combat;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

public final class MaceVisualsModule extends Module {

    public final ModeSetting displayStyle = add(new ModeSetting("Стиль отображения",
            "Неоновое кольцо (Apple Arc)", "Тактическая шкала (Bar)", "Минималистичный (Текст)"));
    public final ModeSetting colorMode = add(new ModeSetting("Цветовая схема",
            "Акцент темы", "Энергетический огонь", "Кибернетика", "Свой цвет"));
    public final BooleanSetting showDamageInfo = add(new BooleanSetting("Инфо урона булавы", true));
    public final ColorSetting chargeColor = add(new ColorSetting("Свой цвет", 0xFFFF9900));
    public final NumberSetting maxBlocks = add(new NumberSetting("Блоков для 100% заряда", 12.0f, 4.0f, 25.0f, 1.0f));

    private float smoothProgress = 0f;

    public MaceVisualsModule() {
        super("Визуал булавы", "Отображение процента и индикатора заряда сокрушительного удара булавы при падении", Category.COMBAT);
    }

    public void render(DrawContext ctx, int screenW, int screenH) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        boolean holdingMace = mc.player.getMainHandStack().isOf(Items.MACE) || mc.player.getOffHandStack().isOf(Items.MACE);
        if (!holdingMace) {
            smoothProgress = 0f;
            return;
        }

        float fallDistance = (float) mc.player.fallDistance;
        if (!mc.player.isOnGround() && mc.player.getVelocity().y < -0.1) {
            fallDistance = Math.max(fallDistance, (float) (-mc.player.getVelocity().y * 4.2));
        }

        float max = maxBlocks.get();
        float targetProgress = (fallDistance > 0.4f) ? Math.clamp(fallDistance / max, 0f, 1f) : 0f;
        smoothProgress += (targetProgress - smoothProgress) * 0.35f;

        if (smoothProgress < 0.04f && targetProgress <= 0.01f) return;

        float cx = screenW / 2.0f;
        float cy = screenH / 2.0f;
        String style = displayStyle.get();

        // Calculate dynamic colors based on colorMode
        int startCol;
        int endCol;
        String cm = colorMode.get();
        if ("Акцент темы".equals(cm)) {
            startCol = Theme.accent();
            endCol = 0xFFFF2255;
        } else if ("Энергетический огонь".equals(cm)) {
            startCol = 0xFFFFAA00;
            endCol = 0xFFFF2244;
        } else if ("Кибернетика".equals(cm)) {
            startCol = 0xFF00E5FF;
            endCol = 0xFFFF007F;
        } else {
            startCol = chargeColor.getEffectiveColor();
            endCol = 0xFFFF3344;
        }

        int activeCol = Colors.lerp(startCol, endCol, smoothProgress);
        boolean isFullSmash = smoothProgress >= 0.96f;

        // 1. Arc Style
        if ("Неоновое кольцо (Apple Arc)".equals(style)) {
            // Smooth background track
            Render2D.circleOutline(ctx, cx, cy, 14f, 2.0f, 0x45000000);

            if (isFullSmash) {
                // Soft breathing halo when max lethal smash reached
                float pulse = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() * 0.009));
                Render2D.circle(ctx, cx, cy, 17f, Colors.withAlpha(endCol, 0.22f * pulse));
            }

            Render2D.arcGradient(ctx, cx, cy, 14f, 2.2f, -90f, 360f * smoothProgress, startCol, activeCol);
        }
        // 2. Tactical Bar Style
        else if ("Тактическая шкала (Bar)".equals(style)) {
            float barW = 54f;
            float barH = 5f;
            float bx = cx - barW / 2.0f;
            float by = cy + 18f;

            // Background pill
            Render2D.rect(ctx, bx - 1, by - 1, barW + 2, barH + 2, 2.5f, 0x70000000);
            Render2D.rect(ctx, bx, by, barW, barH, 2.0f, 0x900D111A);

            // Filled charge
            float fillW = barW * smoothProgress;
            if (fillW > 1.5f) {
                Render2D.rect(ctx, bx, by, fillW, barH, 2.0f, activeCol);
            }
        }

        // Damage & percent text
        if (showDamageInfo.get()) {
            float bonusDamage = calculateMaceBonus(fallDistance);
            String text;
            int tCol;
            if (isFullSmash) {
                text = String.format(java.util.Locale.ROOT, "⚡ MAX SMASH (+%.1f ❤)", bonusDamage / 2.0f);
                tCol = endCol;
            } else {
                int pct = (int) (smoothProgress * 100f);
                text = String.format(java.util.Locale.ROOT, "%d%%  (+%.1f DMG)", pct, bonusDamage);
                tCol = activeCol;
            }

            float textY = "Тактическая шкала (Bar)".equals(style) ? cy + 27f : cy + 19f;
            Fonts.SEMIBOLD.drawCenteredXY(ctx, text, cx + 0.5f, textY + 0.5f, 5.2f, 0xA0000000);
            Fonts.SEMIBOLD.drawCenteredXY(ctx, text, cx, textY, 5.2f, tCol);
        }
    }

    private static float calculateMaceBonus(float fallBlocks) {
        if (fallBlocks <= 0f) return 0f;
        float bonus = 0f;
        // 1.21 Mace: first 3 blocks: +3 dmg/block
        float first3 = Math.min(3f, fallBlocks);
        bonus += first3 * 3.0f;
        if (fallBlocks > 3f) {
            // Next 5 blocks: +2 dmg/block
            float next5 = Math.min(5f, fallBlocks - 3f);
            bonus += next5 * 2.0f;
            if (fallBlocks > 8f) {
                // Remaining blocks: +1 dmg/block
                bonus += (fallBlocks - 8f) * 1.0f;
            }
        }
        return bonus;
    }
}
