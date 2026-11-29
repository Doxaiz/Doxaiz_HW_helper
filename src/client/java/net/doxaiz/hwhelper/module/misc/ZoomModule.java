package net.doxaiz.hwhelper.module.misc;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.util.Anim;
import org.lwjgl.glfw.GLFW;

public class ZoomModule extends Module {

    public static final double MIN_ZOOM = 1.2;
    public static final double MAX_ZOOM = 50.0;

    private double zoomFactor = 4.0;
    private final Anim zoomAnim = new Anim(1.0f, 18.0f);
    private boolean active;

    public ZoomModule() {
        super("Приближение", "Плавное кинематографическое приближение камеры по удержанию бинда с изменением кратности колесиком мыши.", Category.UTILITIES, true);
        setKey(GLFW.GLFW_KEY_C);
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }

    public double getZoomFactor() {
        return zoomFactor;
    }

    public void setZoomFactor(double factor) {
        this.zoomFactor = Math.clamp(factor, MIN_ZOOM, MAX_ZOOM);
    }

    public double getFovMultiplier() {
        if (!isEnabled()) return 1.0;
        float target = active ? (float) (1.0 / zoomFactor) : 1.0f;
        return zoomAnim.to(target).get();
    }

    public void onMouseScroll(double vertical) {
        if (active && isEnabled()) {
            double step = Math.max(0.4, zoomFactor * 0.12);
            if (vertical > 0) {
                setZoomFactor(zoomFactor + step);
            } else {
                setZoomFactor(zoomFactor - step);
            }
        }
    }
}
