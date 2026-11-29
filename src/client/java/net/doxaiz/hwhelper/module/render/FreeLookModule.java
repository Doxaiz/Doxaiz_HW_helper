package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import org.lwjgl.glfw.GLFW;

public final class FreeLookModule extends Module {

    public final BooleanSetting autoThirdPerson = add(new BooleanSetting("Вид от 3-го лица при зажатии", true));
    public final BooleanSetting smooth = add(new BooleanSetting("Плавность", true));
    public final BooleanSetting invertPitch = add(new BooleanSetting("Инверсия по вертикали", false));
    public final ModeSetting defaultView = add(new ModeSetting("Режим обзора", "Сзади", "Спереди", "Сверху"));

    private boolean active;
    private float freeYaw;
    private float freePitch;
    private float targetYaw;
    private float targetPitch;
    private Perspective prevPerspective = Perspective.FIRST_PERSON;

    public FreeLookModule() {
        super("Свободная камера", "Свободный кинематографический обзор на 360° по удержанию бинда без поворота тела", Category.RENDER);
        setKey(GLFW.GLFW_KEY_LEFT_ALT);
    }

    public boolean isActive() {
        return isEnabled() && active;
    }

    public float getFreeYaw() {
        if (smooth.get()) {
            float dYaw = targetYaw - freeYaw;
            while (dYaw > 180f) dYaw -= 360f;
            while (dYaw < -180f) dYaw += 360f;
            freeYaw += dYaw * 0.45f;
            return freeYaw;
        }
        return targetYaw;
    }

    public float getFreePitch() {
        if (smooth.get()) {
            freePitch += (targetPitch - freePitch) * 0.45f;
            return freePitch;
        }
        return targetPitch;
    }

    public void updateActiveState(boolean pressed) {
        if (!isEnabled()) {
            if (active) onDisable();
            active = false;
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (pressed && !active) {
            active = true;
            if (mc.player != null) {
                freeYaw = mc.player.getYaw();
                freePitch = mc.player.getPitch();
                targetYaw = freeYaw;
                targetPitch = freePitch;
            }
            if (autoThirdPerson.get() && mc.options != null) {
                prevPerspective = mc.options.getPerspective();
                Perspective p = "Спереди".equals(defaultView.get()) ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK;
                mc.options.setPerspective(p);
                if ("Сверху".equals(defaultView.get())) {
                    targetPitch = 85.0f;
                    freePitch = 85.0f;
                }
            }
        } else if (!pressed && active) {
            active = false;
            if (autoThirdPerson.get() && mc.options != null) {
                mc.options.setPerspective(prevPerspective);
            }
        }
    }

    @Override
    public void onDisable() {
        if (active) {
            active = false;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (autoThirdPerson.get() && mc.options != null) {
                mc.options.setPerspective(prevPerspective);
            }
        }
    }

    public void onMouseDelta(double dx, double dy) {
        if (!isActive()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        double mouseSens = (mc.options != null && mc.options.getMouseSensitivity() != null)
                ? mc.options.getMouseSensitivity().getValue()
                : 0.5;
        double s = mouseSens * 0.6 + 0.2;
        double mult = s * s * s * 8.0 * 0.15;
        targetYaw += (float) (dx * mult);
        float dySens = (float) (dy * mult);
        if (invertPitch.get()) dySens = -dySens;
        targetPitch = Math.max(-90.0f, Math.min(90.0f, targetPitch + dySens));
    }
}
