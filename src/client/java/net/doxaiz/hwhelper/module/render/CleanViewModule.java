package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.block.enums.CameraSubmersionType;

public final class CleanViewModule extends Module {

    // --- Огонь на экране (NoFire) ---
    public final BooleanSetting noFire = add(new BooleanSetting("Отключение огня", true));
    public final BooleanSetting hideEntityFire = add(new BooleanSetting("Скрыть огонь на игроках", true));

    // --- Тряска камеры при уроне (NoHurtCam) ---
    public final BooleanSetting noHurtCam = add(new BooleanSetting("Отключение тряски (NoHurtCam)", true));
    public final NumberSetting hurtCamIntensity = add(new NumberSetting("Интенсивность тряски", 0.0, 0.0, 1.0, 0.05));

    // --- Туман (NoFog) ---
    public final BooleanSetting noFog = add(new BooleanSetting("Отключение тумана", true));

    public CleanViewModule() {
        super("Чистый обзор", "Комплексная очистка экрана: отключение огня, тряски от урона и тумана", Category.RENDER, true);
    }

    public float getEffectiveFireHeight() {
        if (!isEnabled() || !noFire.get()) return 1.0f;
        return 0.0f;
    }

    public boolean isHideEntityFire() {
        return isEnabled() && noFire.get() && hideEntityFire.get();
    }

    public float getEffectiveHurtCamIntensity() {
        if (!isEnabled() || !noHurtCam.get()) return 1.0f;
        return hurtCamIntensity.getFloat();
    }

    public boolean shouldCancelFog(CameraSubmersionType sub) {
        return isEnabled() && noFog.get();
    }
}
