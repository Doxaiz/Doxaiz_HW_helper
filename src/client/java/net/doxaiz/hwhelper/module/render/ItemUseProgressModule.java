package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public final class ItemUseProgressModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль",
            "Кольцо со свечением", "Неоновая дуга (Arc)", "Точки", "Полоса (Bar)"));
    public final NumberSetting ringRadius = add(new NumberSetting("Радиус кольца", 11.0f, 7.0f, 24.0f, 0.5f));
    public final BooleanSetting showIcon = add(new BooleanSetting("Иконка предмета", true));
    public final BooleanSetting showPercent = add(new BooleanSetting("Процент готовности", true));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета", "Акцент темы", "Свой цвет", "Радуга"));
    public final ColorSetting color = add(new ColorSetting("Цвет кольца", 0xFF00CEC9));

    private float smoothProgress = 0.0f;

    public ItemUseProgressModule() {
        super("Прогресс использования", "Компактный круговой индикатор поедания еды, зелий или натяжения лука", Category.RENDER);
    }

    public void render(DrawContext context, int screenWidth, int screenHeight) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        boolean isUsing = mc.player.isUsingItem();
        ItemStack stack = isUsing ? mc.player.getActiveItem() : ItemStack.EMPTY;

        float targetProgress = 0.0f;
        if (isUsing && !stack.isEmpty()) {
            float delta = mc.getRenderTickCounter() != null ? mc.getRenderTickCounter().getTickProgress(false) : 0f;
            float useTicks = mc.player.getItemUseTime(delta);
            if (stack.getItem() instanceof net.minecraft.item.BowItem) {
                targetProgress = Math.min(1.0f, useTicks / 20.0f);
            } else if (stack.getItem() instanceof net.minecraft.item.CrossbowItem) {
                int pullTime = net.minecraft.item.CrossbowItem.getPullTime(stack, mc.player);
                targetProgress = Math.min(1.0f, useTicks / (float) Math.max(1, pullTime));
            } else if (stack.getItem() instanceof net.minecraft.item.TridentItem) {
                targetProgress = Math.min(1.0f, useTicks / 10.0f);
            } else {
                int maxTicks = stack.getMaxUseTime(mc.player);
                int expected = (maxTicks > 100 || maxTicks <= 0) ? 32 : maxTicks;
                targetProgress = Math.min(1.0f, useTicks / (float) expected);
            }
        }

        // Smooth spring progress animation
        smoothProgress += (targetProgress - smoothProgress) * 0.35f;

        float progress = isUsing ? Math.max(smoothProgress, targetProgress * 0.5f) : smoothProgress;
        if (progress <= 0.005f) return;

        int cx = screenWidth / 2;
        int cy = screenHeight / 2;
        float rad = ringRadius.get();

        int col = color.getEffectiveColor();
        String cm = colorMode.get();
        if ("Акцент темы".equals(cm)) {
            col = Theme.accent();
        } else if ("Радуга".equals(cm)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            col = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        }

        String sMode = style.get();
        if ("Полоса (Bar)".equals(sMode)) {
            float barW = rad * 2.2f;
            float barH = 2.4f;
            float barX = cx - barW / 2.0f;
            float barY = cy + rad + 4.0f;
            Render2D.rect(context, barX, barY, barW, barH, 1.2f, 0x90000000);
            Render2D.rect(context, barX, barY, barW * progress, barH, 1.2f, col);
            Render2D.outline(context, barX, barY, barW, barH, 1.2f, 0.5f, 0x28FFFFFF);
        } else if ("Точки".equals(sMode)) {
            Render2D.circleOutline(context, cx, cy, rad, 0.8f, 0x1EFFFFFF);
            int segments = 16;
            int filledSegments = (int) Math.ceil(segments * progress);
            double step = (Math.PI * 2.0) / segments;
            for (int i = 0; i < filledSegments; i++) {
                double a = i * step - Math.PI / 2.0;
                float px = (float) (cx + Math.cos(a) * rad);
                float py = (float) (cy + Math.sin(a) * rad);
                Render2D.circle(context, px, py, 1.0f, col);
            }
        } else if ("Неоновая дуга (Arc)".equals(sMode)) {
            // Smooth continuous circular arc (zero pixelation)
            Render2D.circleOutline(context, cx, cy, rad, 1.4f, 0x30000000);
            Render2D.arc(context, cx, cy, rad, 2.0f, -90f, 360f * progress, col);
            if (progress > 0.03f) {
                double headA = (progress * Math.PI * 2.0) - Math.PI / 2.0;
                float hx = (float) (cx + Math.cos(headA) * rad);
                float hy = (float) (cy + Math.sin(headA) * rad);
                Render2D.circle(context, hx, hy, 2.0f, col);
                Render2D.circle(context, hx, hy, 1.0f, 0xFFFFFFFF);
            }
        } else {
            // Кольцо со свечением
            Render2D.circleOutline(context, cx, cy, rad, 1.4f, 0x30000000);
            Render2D.arc(context, cx, cy, rad, 2.2f, -90f, 360f * progress, col);
            if (progress > 0.04f) {
                double leadAngle = (Math.PI * 2.0 * progress) - Math.PI / 2.0;
                float lx = (float) (cx + Math.cos(leadAngle) * rad);
                float ly = (float) (cy + Math.sin(leadAngle) * rad);
                Render2D.circle(context, lx, ly, 2.2f, col);
                Render2D.circle(context, lx, ly, 1.0f, 0xFFFFFFFF);
            }
        }

        // Percentage text with Apple translucent pill backing
        if (showPercent.get()) {
            int pct = (int) (progress * 100);
            String pStr = pct + "%";
            float pw = Fonts.SEMIBOLD.width(pStr, 3.8f);
            float py = cy + rad + 4.5f;
            Render2D.rect(context, cx - pw / 2.0f - 2.5f, py - 2.0f, pw + 5.0f, 6.0f, 2.0f, 0xCC0D111A);
            Fonts.SEMIBOLD.drawCentered(context, pStr, cx - pw / 2.0f, py + 1.0f, 3.8f, col);
        }

        // Active item icon
        if (showIcon.get() && isUsing && !stack.isEmpty()) {
            context.drawItem(stack, cx - 8, cy - (int) rad - 17);
        }
    }
}
