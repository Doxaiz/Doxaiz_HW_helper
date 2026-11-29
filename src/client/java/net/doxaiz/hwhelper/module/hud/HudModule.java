package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;

public class HudModule extends Module {

    public final ModeSetting themePreset = addSetting(new ModeSetting("Стиль панелей",
            "Apple Acrylic (Стекло)", "Кибер-Неон", "Минимализм"));
    public final ModeSetting cornerStyle = addSetting(new ModeSetting("Скругление углов",
            "Скругленные (Apple R7)", "Классические (R4)", "Прямые (R0)"));
    public final BooleanSetting watermark = addSetting(new BooleanSetting("Водяной знак", true));
    public final BooleanSetting coordinates = addSetting(new BooleanSetting("Координаты", true));
    public final BooleanSetting armorHud = addSetting(new BooleanSetting("Броня", true));
    public final BooleanSetting targetHud = addSetting(new BooleanSetting("Цель (TargetHUD)", true));
    public final BooleanSetting notifications = addSetting(new BooleanSetting("Уведомления", true));
    public final BooleanSetting zoneTimers = addSetting(new BooleanSetting("Таймеры зон", true));
    public final NumberSetting glass = addSetting(new NumberSetting("Прозрачность стекла", 0.75, 0.1, 1.0, 0.05));

    public HudModule() {
        super("Интерфейс HUD", "Управление отображением информационных оверлеев на экране: координаты, состояние брони, таймеры зон.", Category.CLIENT, true);
    }
}
