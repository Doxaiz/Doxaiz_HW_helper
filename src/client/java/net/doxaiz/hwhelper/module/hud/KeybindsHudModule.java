package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;

public final class KeybindsHudModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль панели",
            "Apple Glass", "Компактный", "Неоновый контур", "Минимализм"));
    public final ModeSetting keycapStyle = add(new ModeSetting("Стиль клавиш",
            "Apple Keycap (Кейкап)", "Квадратные скобки [R]", "Минимал"));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета",
            "Акцент темы", "Белый", "Неоновый циановый", "Свой цвет"));
    public final BooleanSetting onlyActive = add(new BooleanSetting("Только включённые", true));
    public final BooleanSetting showKeyName = add(new BooleanSetting("Отображать клавишу", true));
    public final BooleanSetting showCategory = add(new BooleanSetting("Раздел модуля", false));
    public final ColorSetting customColor = add(new ColorSetting("Свой цвет", 0xFFFFA502));

    public boolean shouldShowKeyName() {
        return isEnabled() && showKeyName.get();
    }

    public boolean shouldShowCategory() {
        return isEnabled() && showCategory.get();
    }

    public KeybindsHudModule() {
        super("Список биндов", "Отображение панели назначенных горячих клавиш и активных модулей в Apple Glass дизайне", Category.HUD);
    }
}