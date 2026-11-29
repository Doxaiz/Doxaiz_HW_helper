package net.doxaiz.hwhelper.module.misc;

import net.doxaiz.hwhelper.hud.Notifications;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class LockSlotModule extends Module {

    public final ModeSetting notification = add(new ModeSetting("Оповещение",
            "Apple Glass бейдж", "Панель действий (ActionBar)", "Чат", "Выкл"));
    public final ModeSetting lockSound = add(new ModeSetting("Звук защиты",
            "Стекло", "Клик"));
    public final BooleanSetting soundAlert = add(new BooleanSetting("Звуковой сигнал", true));
    public final BooleanSetting lockIcon = add(new BooleanSetting("Отображать замок на слоте", true));

    public final BooleanSetting slot1 = add(new BooleanSetting("Слот 1", true));
    public final BooleanSetting slot2 = add(new BooleanSetting("Слот 2", false));
    public final BooleanSetting slot3 = add(new BooleanSetting("Слот 3", false));
    public final BooleanSetting slot4 = add(new BooleanSetting("Слот 4", false));
    public final BooleanSetting slot5 = add(new BooleanSetting("Слот 5", false));
    public final BooleanSetting slot6 = add(new BooleanSetting("Слот 6", false));
    public final BooleanSetting slot7 = add(new BooleanSetting("Слот 7", false));
    public final BooleanSetting slot8 = add(new BooleanSetting("Слот 8", false));
    public final BooleanSetting slot9 = add(new BooleanSetting("Слот 9", true));

    public LockSlotModule() {
        super("Защита слотов", "Защита выбранных слотов хотбара от случайного выбрасывания на Q", Category.UTILITIES);
    }

    public boolean isSlotLocked(int slotIndex) {
        if (!isEnabled()) return false;
        return switch (slotIndex) {
            case 0 -> slot1.get();
            case 1 -> slot2.get();
            case 2 -> slot3.get();
            case 3 -> slot4.get();
            case 4 -> slot5.get();
            case 5 -> slot6.get();
            case 6 -> slot7.get();
            case 7 -> slot8.get();
            case 8 -> slot9.get();
            default -> false;
        };
    }

    public void onBlockedDrop(int slotIndex) {
        String nMode = notification.get();
        if (nMode.contains("Apple Glass")) {
            Notifications.push("🔒 Слот " + (slotIndex + 1) + " защищен от выброса", false);
        } else if (nMode.contains("ActionBar")) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal("§c🔒 Слот " + (slotIndex + 1) + " защищен от выброса"), true);
            }
        } else if (nMode.contains("Чат")) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal("§c🔒 Слот " + (slotIndex + 1) + " защищен от выброса"), false);
            }
        }

        if (soundAlert.get()) {
            SoundPreview.play(lockSound.get(), 0.85f, 1.2f);
        }
    }
}