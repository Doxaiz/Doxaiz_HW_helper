package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.item.ItemStack;

public final class ItemDurabilityOverlayModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль прочности",
            "Проценты (%)", "Число (Остаток)", "Цветная полоска", "Индикатор точки"));
    public final ModeSetting colorGradient = add(new ModeSetting("Градиент цвета",
            "Зелёный -> Красный", "Акцент темы", "Неоновый циановый", "Радуга"));
    public final BooleanSetting lowDurabilityWarning = add(new BooleanSetting("Мигание при < 15%", true));
    public final BooleanSetting showInHotbar = add(new BooleanSetting("Показывать в хотбаре", true));
    public final BooleanSetting showInContainers = add(new BooleanSetting("Показывать в инвентаре", true));
    public final BooleanSetting showEnchantsCount = add(new BooleanSetting("Счётчик зачарований", true));
    public final ColorSetting customAccent = add(new ColorSetting("Кастомный акцент", 0xFF05D9E8));

    public ItemDurabilityOverlayModule() {
        super("Прочность предметов", "Отображение точной прочности и счёта зачарований на предметах", Category.RENDER);
    }

    public void renderSlotOverlay(DrawContext ctx, ItemStack stack, int slotX, int slotY, boolean isContainer) {
        if (!isEnabled() || stack == null || stack.isEmpty()) return;
        if (isContainer && !showInContainers.get()) return;
        if (!isContainer && !showInHotbar.get()) return;

        // 1. Durability
        if (stack.isDamageable()) {
            int max = stack.getMaxDamage();
            int dmg = stack.getDamage();
            int remaining = Math.max(0, max - dmg);
            float ratio = max > 0 ? (float) remaining / (float) max : 1.0f;
            ratio = Math.max(0.0f, Math.min(1.0f, ratio));

            int col = resolveColor(ratio);
            if (lowDurabilityWarning.get() && ratio <= 0.15f) {
                if ((System.currentTimeMillis() / 240L) % 2L == 0L) {
                    col = 0xFFFF2A6D;
                }
            }

            String st = style.get();
            if ("Проценты (%)".equals(st)) {
                int pct = Math.round(ratio * 100.0f);
                String text = pct + "%";
                float textW = Fonts.SEMIBOLD.width(text, 4.4f);
                float tx = slotX + 8.0f;
                float ty = slotY + 11.5f;

                // Translucent pill backing for 100% readability over enchanted items
                Render2D.rect(ctx, tx - textW / 2.0f - 1.2f, ty - 2.8f, textW + 2.4f, 5.8f, 1.5f, 0x950D111A);
                Fonts.SEMIBOLD.drawCentered(ctx, text, tx, ty, 4.4f, col);
            } else if ("Число (Остаток)".equals(st)) {
                String text = remaining >= 1000 ? String.format("%.1fk", remaining / 1000.0f) : String.valueOf(remaining);
                float textW = Fonts.SEMIBOLD.width(text, 4.2f);
                float tx = slotX + 8.0f;
                float ty = slotY + 11.5f;

                Render2D.rect(ctx, tx - textW / 2.0f - 1.2f, ty - 2.8f, textW + 2.4f, 5.8f, 1.5f, 0x950D111A);
                Fonts.SEMIBOLD.drawCentered(ctx, text, tx, ty, 4.2f, col);
            } else if ("Цветная полоска".equals(st)) {
                float barW = 14.0f * ratio;
                Render2D.rect(ctx, slotX + 1.0f, slotY + 14.0f, 14.0f, 1.6f, 0.5f, 0x99000000);
                Render2D.rect(ctx, slotX + 1.0f, slotY + 14.0f, barW, 1.6f, 0.5f, col);
            } else if ("Индикатор точки".equals(st)) {
                Render2D.circle(ctx, slotX + 14.0f, slotY + 2.5f, 2.0f, 0x99000000);
                Render2D.circle(ctx, slotX + 14.0f, slotY + 2.5f, 1.5f, col);
            }
        }

        // 2. Enchantments count
        if (showEnchantsCount.get()) {
            ItemEnchantmentsComponent enchants = stack.get(DataComponentTypes.ENCHANTMENTS);
            if (enchants != null && !enchants.isEmpty()) {
                int count = enchants.getSize();
                if (count > 0) {
                    String encText = String.valueOf(count);
                    float ew = Fonts.SEMIBOLD.width(encText, 4.0f) + 2.5f;
                    float boxW = Math.max(5.5f, ew);
                    float encTextW = Fonts.SEMIBOLD.width(encText, 4.0f);
                    Render2D.rect(ctx, slotX + 0.8f, slotY + 0.8f, boxW, 5.5f, 1.2f, 0xD00E121E);
                    Render2D.outline(ctx, slotX + 0.8f, slotY + 0.8f, boxW, 5.5f, 1.2f, 0.6f, 0x40FFD700);
                    Fonts.SEMIBOLD.drawCentered(ctx, encText, slotX + 0.8f + (boxW - encTextW) / 2.0f, slotY + 3.6f, 4.0f, 0xFFFFD700);
                }
            }
        }
    }

    private int resolveColor(float ratio) {
        String mode = colorGradient.get();
        if ("Акцент темы".equals(mode)) {
            return Theme.accent();
        } else if ("Неоновый циановый".equals(mode)) {
            return customAccent.getEffectiveColor();
        } else if ("Радуга".equals(mode)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        }
        // Green -> Yellow -> Red
        int r, g, b = 40;
        if (ratio > 0.5f) {
            float t = (ratio - 0.5f) * 2.0f;
            r = (int) (255 * (1.0f - t));
            g = 230;
        } else {
            float t = ratio * 2.0f;
            r = 240;
            g = (int) (230 * t);
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
