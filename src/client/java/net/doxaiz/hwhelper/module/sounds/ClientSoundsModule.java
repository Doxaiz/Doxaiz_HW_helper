package net.doxaiz.hwhelper.module.sounds;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.util.SoundPreview;

public final class ClientSoundsModule extends Module {

    public final ModeSetting toggleSound = add(new ModeSetting("Звук переключения",
            "Adaptive", "Soup (On/Off)", "Клик", "Пузырь", "Поп", "Выкл"));
    public final ModeSetting guiSoundMode = add(new ModeSetting("Звук GUI",
            "Soup GUI", "Adaptive GUI", "Клик", "Выкл"));
    public final NumberSetting volume = add(new NumberSetting("Громкость звуков", 0.7f, 0.1f, 1.0f, 0.05f));
    public final BooleanSetting sliderTick = add(new BooleanSetting("Звук слайдеров", true));
    public final BooleanSetting categoryChange = add(new BooleanSetting("Звук смены вкладок", true));

    public ClientSoundsModule() {
        super("Звуки интерфейса", "Звуки кликов, переключений и слайдеров в интерфейсе мода", Category.SOUNDS);
        enableByDefault();
    }

    public void playToggle(boolean enabled) {
        if (!isEnabled() || toggleSound.is("Выкл")) return;
        String s = toggleSound.get();
        if ("Soup (On/Off)".equals(s)) {
            SoundPreview.playPreview(enabled ? "Soup On" : "Soup Off", volume.get());
        } else if ("Adaptive".equals(s)) {
            SoundPreview.playPreview(enabled ? "Adaptive Enable" : "Adaptive Disable", volume.get());
        } else if ("Клик".equals(s)) {
            SoundPreview.playPreview("Клик", volume.get());
        } else if ("Пузырь".equals(s)) {
            SoundPreview.playPreview("Пузырь", volume.get());
        } else if ("Поп".equals(s)) {
            SoundPreview.playPreview("Поп", volume.get());
        }
    }

    public void playGui(boolean open) {
        if (!isEnabled() || guiSoundMode.is("Выкл")) return;
        String s = guiSoundMode.get();
        if ("Soup GUI".equals(s)) {
            SoundPreview.playPreview(open ? "GUI Open" : "GUI Close", volume.get());
        } else if ("Adaptive GUI".equals(s)) {
            SoundPreview.playPreview("Adaptive GUI", volume.get());
        } else if ("Клик".equals(s)) {
            SoundPreview.playPreview("Клик", volume.get());
        }
    }

    public void playSliderStep() {
        if (!isEnabled() || !sliderTick.get()) return;
        SoundPreview.playPreview("Slider Step", volume.get() * 0.75f);
    }

    public void playCategoryChange() {
        if (!isEnabled() || !categoryChange.get()) return;
        SoundPreview.playPreview("Blip", volume.get() * 0.85f);
    }
}
