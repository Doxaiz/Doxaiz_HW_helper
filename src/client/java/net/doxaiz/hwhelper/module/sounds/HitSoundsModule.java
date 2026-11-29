package net.doxaiz.hwhelper.module.sounds;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.util.SoundPreview;

public final class HitSoundsModule extends Module {

    public final ModeSetting sound = add(new ModeSetting("Звук попадания",
            "AimBooster", "Metallic", "Rust", "Crime", "Колокольчик", "Bonk", "8-бит", "Пузырь",
            "Стекло", "Magic Pok", "Барабан", "Пластиковый мяч", "Squish", "Trinket", "Кирпич", "Поп", "Moan"));
    public final ModeSetting pitchMode = add(new ModeSetting("Режим тональности",
            "Комбо-повышение", "Фиксированный", "Случайный разброс"));
    public final NumberSetting volume = add(new NumberSetting("Громкость", 0.85f, 0.1f, 1.0f, 0.05f));
    public final NumberSetting pitch = add(new NumberSetting("Базовый тон (Pitch)", 1.0f, 0.5f, 1.8f, 0.05f));
    public final BooleanSetting critOnly = add(new BooleanSetting("Только при крите", false));

    private long lastHitSoundTime = 0;
    private int comboCount = 0;
    private long lastComboTime = 0;

    public HitSoundsModule() {
        super("Звуки ударов", "Кастомные звуки при нанесении удара по противнику с комбо-повышением тональности", Category.SOUNDS);
    }

    public void playHitSound(boolean isCrit) {
        if (!isEnabled()) return;
        if (critOnly.get() && !isCrit) return;

        long now = System.currentTimeMillis();
        if (now - lastHitSoundTime < 45L) return;
        lastHitSoundTime = now;

        if (now - lastComboTime < 1400L) {
            comboCount++;
        } else {
            comboCount = 1;
        }
        lastComboTime = now;

        float p = pitch.get();
        String pMode = pitchMode.get();
        if (pMode.contains("Комбо")) {
            p = Math.min(1.85f, p + (comboCount - 1) * 0.06f);
        } else if (pMode.contains("Случайный")) {
            p += (float) ((Math.random() - 0.5) * 0.2);
        }

        SoundPreview.play(sound.get(), volume.get(), p);
    }

    public void playHitSound() {
        playHitSound(false);
    }
}
