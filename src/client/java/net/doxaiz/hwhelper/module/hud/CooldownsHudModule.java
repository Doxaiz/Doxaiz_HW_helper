package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;

public final class CooldownsHudModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль кулдаунов",
            "Сетка иконок (Topka Icons)", "Apple Glass Bars (Список)", "Компактный", "Неоновый контур"));
    public final ModeSetting trackedSet = add(new ModeSetting("Отслеживать",
            "HolyWorld + PvP (Все)", "Только Перл и Яблоки", "Все с кулдауном"));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета",
            "Акцент темы", "Градиент", "Золотой", "Свой цвет"));
    public final ModeSetting readySound = add(new ModeSetting("Звук готовности",
            "Плинг (Pling)", "Колокольчик (Bell)", "Клик (Click)", "Без звука"));
    public final BooleanSetting showProgressBar = add(new BooleanSetting("Полоса прогресса", true));
    public final BooleanSetting showSeconds = add(new BooleanSetting("Цифровой таймер", true));
    public final ColorSetting customColor = add(new ColorSetting("Свой цвет", 0xFF00D2D3));

    public CooldownsHudModule() {
        super("Кулдауны предметов", "Отображение активных кулдаунов ключевых PvP предметов в Apple Glass дизайне", Category.HUD);
    }

    public void playReadySound() {
        if (!isEnabled()) return;
        String s = readySound.get();
        if ("Без звука".equals(s)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if ("Колокольчик (Bell)".equals(s)) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.9f, 1.2f);
        } else if ("Плинг (Pling)".equals(s)) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 0.9f, 1.5f);
        } else if ("Клик (Click)".equals(s)) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.3f);
        }
    }
}