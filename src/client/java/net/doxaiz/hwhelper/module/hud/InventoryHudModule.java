package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;

public final class InventoryHudModule extends Module {

    public final ModeSetting style = add(new ModeSetting("Стиль слотов",
            "Apple Glass Matrix", "Компактный", "Неоновый контур", "Минимализм"));
    public final ModeSetting slotDesign = add(new ModeSetting("Сетка ячеек",
            "Скругленные ячейки (Apple R3)", "Стеклянные плитки", "Без сетки"));
    public final BooleanSetting showDurability = add(new BooleanSetting("Прочность предметов", true));
    public final BooleanSetting showEmptySlots = add(new BooleanSetting("Отображать сетку ячеек", true));
    public final NumberSetting opacity = add(new NumberSetting("Прозрачность стекла", 0.75f, 0.2f, 1.0f, 0.05f));
    public final BooleanSetting showItemCounts = add(new BooleanSetting("Количество предметов", true));
    public final BooleanSetting highlightSelected = add(new BooleanSetting("Подсветка предметов", true));

    public boolean shouldHighlightSelected() {
        return isEnabled() && highlightSelected.get();
    }

    public InventoryHudModule() {
        super("Инвентарь на экране", "Отображение содержимого инвентаря на экране с акриловым фоном в стиле Apple Glass", Category.HUD);
    }
}