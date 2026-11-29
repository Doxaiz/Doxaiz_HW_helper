package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;

public class AspectSizeModule extends Module {

    public final ModeSetting mode = addSetting(new ModeSetting("Режим", "4:3", "5:3", "16:10", "16:9", "19:9", "21:9", "1:1", "Свой"));
    public final NumberSetting strength = addSetting(new NumberSetting("Интенсивность растяга", 0.55, 0.1, 1.0, 0.05));
    public final NumberSetting customAspect = addSetting(new NumberSetting("Значение", 1.33, 1.0, 2.5, 0.05));

    public AspectSizeModule() {
        super("Соотношение сторон", "Позволяет изменять соотношение сторон экрана (например, растянутое 4:3 или 5:3) без смены разрешения монитора.", Category.RENDER, false);
    }

    public float getAspectRatio(float defaultAspect) {
        if (!isEnabled()) return defaultAspect;
        return switch (mode.get()) {
            case "4:3" -> 4f / 3f;
            case "5:3" -> 5f / 3f;
            case "16:10" -> 16f / 10f;
            case "16:9" -> 16f / 9f;
            case "19:9" -> 19f / 9f;
            case "21:9" -> 21f / 9f;
            case "1:1" -> 1.0f;
            default -> customAspect.getFloat();
        };
    }
}
