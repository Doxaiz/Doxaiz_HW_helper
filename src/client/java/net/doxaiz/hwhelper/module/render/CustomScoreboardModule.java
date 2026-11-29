package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.entity.player.PlayerEntity;

public final class CustomScoreboardModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль скорборда", "Стеклянный (Glass)", "Ванильный (Vanilla)", "Минималистичный (Minimal)", "Без фона (No Background)", "Неон (Neon)"));
    public final BooleanSetting hideScores = add(new BooleanSetting("Скрыть красные числа", true));
    public final BooleanSetting hide = add(new BooleanSetting("Полностью скрыть скорборд", false));
    public final ModeSetting colorMode = add(new ModeSetting("Цвет акцента", "Акцент темы", "Свой цвет", "Радуга"));
    public final ColorSetting accentColor = add(new ColorSetting("Свой цвет", 0xFF00CEC9));

    public CustomScoreboardModule() {
        super("Кастомный скорборд", "Кастомизация скорборда: стеклянный фон, перемещение через редактор HUD, скрытие очков", Category.RENDER);
        enableByDefault();
    }

    public int getResolvedAccent() {
        String cm = colorMode.get();
        if ("Акцент темы".equals(cm)) return Theme.accent();
        if ("Радуга".equals(cm)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        }
        return accentColor.getEffectiveColor();
    }
}
