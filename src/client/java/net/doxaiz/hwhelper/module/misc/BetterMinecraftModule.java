package net.doxaiz.hwhelper.module.misc;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;

public final class BetterMinecraftModule extends Module {

    public final net.doxaiz.hwhelper.module.setting.ModeSetting easing = add(new net.doxaiz.hwhelper.module.setting.ModeSetting("Физика анимаций",
            "Apple Fluid Spring", "Плавный кубический", "Линейный"));
    public final BooleanSetting hotbarAnimation = add(new BooleanSetting("Анимация хотбара", true));
    public final BooleanSetting chatAnimations = add(new BooleanSetting("Анимации чата", true));
    public final BooleanSetting inventoryAnimation = add(new BooleanSetting("Анимация инвентаря", true));
    public final BooleanSetting tabAnimation = add(new BooleanSetting("Анимация таба", true));
    public final BooleanSetting hotbarChatLift = add(new BooleanSetting("Подъем хотбара в чате", true));
    public final BooleanSetting saturationDisplay = add(new BooleanSetting("Индикатор насыщения", true));

    private static float currentSlotX = 0.0f;
    private static float targetSlotX = 0.0f;

    public BetterMinecraftModule() {
        super("Плавные анимации", "Плавные анимации открытия окон, инвентаря, чата и интерфейса Minecraft", Category.UTILITIES);
    }

    public static boolean isHotbarAnim() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.hotbarAnimation.get();
    }

    public static boolean isChatAnim() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.chatAnimations.get();
    }

    public static boolean isInventoryAnim() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.inventoryAnimation.get();
    }

    public static boolean isChatLift() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.hotbarChatLift.get();
    }

    public static boolean isTabAnim() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.tabAnimation.get();
    }

    public static boolean isSaturation() {
        BetterMinecraftModule mod = net.doxaiz.hwhelper.module.ModuleManager.get(BetterMinecraftModule.class);
        return mod != null && mod.isEnabled() && mod.saturationDisplay.get();
    }

    public static float getSmoothSlotX(float target, float delta) {
        if (!isHotbarAnim()) return target;
        currentSlotX += (target - currentSlotX) * Math.min(1.0f, delta * 0.45f);
        return currentSlotX;
    }
}