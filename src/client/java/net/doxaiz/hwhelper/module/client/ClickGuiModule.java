package net.doxaiz.hwhelper.module.client;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import org.lwjgl.glfw.GLFW;

public class ClickGuiModule extends Module {

    public final BooleanSetting blur = addSetting(new BooleanSetting("Размытие фона", false));
    public final BooleanSetting animations = addSetting(new BooleanSetting("Анимации", true));

    public ClickGuiModule() {
        super("ClickGUI", "Главное графическое меню управления чит-хелпером. Открывается по умолчанию на правый Shift.", Category.CLIENT, true);
        setKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }
}
