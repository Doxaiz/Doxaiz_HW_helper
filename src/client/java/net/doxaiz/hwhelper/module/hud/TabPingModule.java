package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;

public final class TabPingModule extends Module {

    public final ModeSetting format = add(new ModeSetting("Формат пинга",
            "Цветной пинг (45 ms)", "Компактный [45ms]", "Минимал (45)"));
    public final BooleanSetting showNumber = add(new BooleanSetting("Числовой пинг", true));
    public final BooleanSetting hideBars = add(new BooleanSetting("Скрыть стандартные полоски", true));

    public TabPingModule() {
        super("Пинг в табе", "Отображение точного пинга игроков в миллисекундах в списке Tab с динамическим цветом по задержке", Category.HUD);
    }
}