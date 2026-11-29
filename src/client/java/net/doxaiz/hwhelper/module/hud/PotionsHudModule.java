package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;

public final class PotionsHudModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль карточек",
            "Стекло (Apple Glass)", "Компактный", "Неоновый контур", "Минимализм"));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета",
            "Цвет эффекта", "Акцент темы", "Радуга", "Свой цвет"));
    public final BooleanSetting showAmplifier = add(new BooleanSetting("Уровень (Римские цифры)", true));
    public final BooleanSetting showDuration = add(new BooleanSetting("Время действия (MM:SS)", true));
    public final BooleanSetting showProgressLine = add(new BooleanSetting("Индикатор времени (Полоса)", true));
    public final BooleanSetting blinkWarning = add(new BooleanSetting("Пульсация при < 10 сек", true));
    public final BooleanSetting hideVanilla = add(new BooleanSetting("Скрыть ванильные иконки", true));
    public final ColorSetting customColor = add(new ColorSetting("Свой цвет", 0xFF6C5CE7));

    public PotionsHudModule() {
        super("Эффекты зелий", "Отображение активных эффектов зелий, таймеров и полос действия в Apple Glass дизайне", Category.HUD);
    }
}