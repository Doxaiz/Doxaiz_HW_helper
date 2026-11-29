package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;

public class FullbrightModule extends Module {

    public static final double MAX_GAMMA = 16.0;

    public FullbrightModule() {
        super("Яркость", "Повышает гамму освещения до максимума, позволяя четко видеть в полной темноте и пещерах.", Category.RENDER, true);
    }
}
