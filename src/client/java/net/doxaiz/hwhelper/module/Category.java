package net.doxaiz.hwhelper.module;

import net.doxaiz.hwhelper.render.icon.Icon;
import net.doxaiz.hwhelper.render.icon.Icons;

public enum Category {
    HOLYWORLD("HolyWorld", "activity"),
    COMBAT("Бой", "combat"),
    RENDER("Визуал", "render"),
    HUD("Интерфейс", "client"),
    SOUNDS("Звуки", "signal"),
    NAVIGATION("Метки", "compass"),
    UTILITIES("Утилиты", "movement"),
    CLIENT("Настройки", "settings");

    public final String title;
    private final String iconName;

    Category(String title, String iconName) {
        this.title = title;
        this.iconName = iconName;
    }

    public Icon icon() {
        return Icons.get(iconName);
    }
}
