package net.doxaiz.hwhelper.module.setting;

import org.lwjgl.glfw.GLFW;

public class BindSetting extends Setting<Integer> {

    public BindSetting(String name, int defaultKey) {
        super(name, defaultKey);
    }

    public BindSetting(String name) {
        this(name, GLFW.GLFW_KEY_UNKNOWN);
    }
}
