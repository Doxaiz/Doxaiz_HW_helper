package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Arm;

public final class CustomHotbarModule extends Module {

    public final BooleanSetting glassBackground = add(new BooleanSetting("Стеклянный фон", true));
    public final BooleanSetting smoothSelector = add(new BooleanSetting("Плавный выбор слота", true));
    public final BooleanSetting glowBorder = add(new BooleanSetting("Подсветка активного слота", true));
    public final ModeSetting theme = add(new ModeSetting("Тема", "Акцент темы", "Акриловое стекло", "Минимализм", "Радуга"));
    public final ColorSetting accentColor = add(new ColorSetting("Цвет рамки", 0xFF0A84FF));

    private float animatedSlotX = -1.0f;
    private long lastFrameNs = 0L;

    public CustomHotbarModule() {
        super("Кастомный хотбар", "Apple Liquid Glass панель хотбара с плавным выбором слота", Category.RENDER);
    }

    public void renderBackground(DrawContext context, int screenWidth, int screenHeight) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        int hotbarW = 182;
        int hotbarH = 22;
        int x = (screenWidth - hotbarW) / 2;
        int y = screenHeight - hotbarH;

        if (glassBackground.get()) {
            // Apple Liquid Glass Dock Foundation
            Render2D.shadow(context, x - 2, y - 1, hotbarW + 4, hotbarH + 2, 6f, 12f, 0x85000000);
            Render2D.rect(context, x - 2, y - 1, hotbarW + 4, hotbarH + 2, 6f, 0xD40D111A);
            Render2D.outline(context, x - 2, y - 1, hotbarW + 4, hotbarH + 2, 6f, 0.8f, 0x22FFFFFF);

            // Offhand glass pill if player holds an offhand item
            if (!mc.player.getOffHandStack().isEmpty()) {
                boolean leftArm = mc.player.getMainArm() == Arm.RIGHT;
                float ox = leftArm ? (x - 29f) : (x + hotbarW + 7f);
                Render2D.shadow(context, ox, y - 1, 22f, hotbarH + 2, 6f, 10f, 0x80000000);
                Render2D.rect(context, ox, y - 1, 22f, hotbarH + 2, 6f, 0xD40D111A);
                Render2D.outline(context, ox, y - 1, 22f, hotbarH + 2, 6f, 0.8f, 0x22FFFFFF);
            }
        }

        // Render active slot highlight BEHIND the item icon so items stay 100% crisp
        int selectedSlot = mc.player.getInventory().getSelectedSlot();
        float targetSlotX = x + 1f + selectedSlot * 20.0f;

        long now = System.nanoTime();
        float dt = (lastFrameNs == 0L) ? 0.016f : Math.min(0.05f, (now - lastFrameNs) / 1_000_000_000.0f);
        lastFrameNs = now;

        if (animatedSlotX < 0.0f || Math.abs(animatedSlotX - targetSlotX) > 250.0f || !smoothSelector.get()) {
            animatedSlotX = targetSlotX;
        } else {
            float alpha = 1.0f - (float) Math.exp(-24.0f * dt);
            animatedSlotX += (targetSlotX - animatedSlotX) * alpha;
        }

        if (glowBorder.get()) {
            int col = resolveAccentColor();
            float boxW = 20f;
            float boxH = 20f;
            float boxY = y + 1f;

            Render2D.rect(context, animatedSlotX, boxY, boxW, boxH, 4.5f, Colors.withAlpha(col, 0.22f));
            Render2D.outline(context, animatedSlotX, boxY, boxW, boxH, 4.5f, 0.9f, Colors.withAlpha(col, 0.78f));
            // Sleek macOS Dock active indicator dot/pill at bottom
            Render2D.rect(context, animatedSlotX + 6f, boxY + boxH - 2.2f, 8f, 1.5f, 0.75f, col);
        }
    }

    public void renderOverlay(DrawContext context, int screenWidth, int screenHeight) {
        // Active selector is now cleanly drawn behind items in renderBackground
    }

    @Deprecated
    public void render(DrawContext context, int screenWidth, int screenHeight) {
        renderBackground(context, screenWidth, screenHeight);
    }

    private int resolveAccentColor() {
        String t = theme.get();
        if ("Акцент темы".equals(t)) return Theme.accent();
        if ("Акриловое стекло".equals(t)) return Theme.accent();
        if ("Минимализм".equals(t)) return 0xEEFFFFFF;
        if ("Радуга".equals(t)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.75f, 1.0f);
        }
        return accentColor.getEffectiveColor();
    }
}
