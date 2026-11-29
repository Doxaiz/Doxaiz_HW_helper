package net.doxaiz.hwhelper.gui.component;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.gui.Widgets;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class BindComponent extends SettingComponent {

    private final String name;
    private final Supplier<Integer> getter;
    private final Consumer<Integer> setter;
    private final Anim hoverAnim = new Anim(14f);
    private boolean listening;
    private float x, y, w;

    public BindComponent(String name, Supplier<Integer> getter, Consumer<Integer> setter) {
        this.name = name;
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    public float height() {
        return 16f;
    }

    public static String keyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "НЕТ";
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RSHIFT";
        if (key == GLFW.GLFW_KEY_LEFT_SHIFT) return "LSHIFT";
        if (key == GLFW.GLFW_KEY_LEFT_ALT) return "LALT";
        if (key == GLFW.GLFW_KEY_RIGHT_ALT) return "RALT";
        if (key == GLFW.GLFW_KEY_LEFT_CONTROL) return "LCTRL";
        if (key == GLFW.GLFW_KEY_RIGHT_CONTROL) return "RCTRL";
        if (key == GLFW.GLFW_KEY_SPACE) return "SPACE";
        if (key == GLFW.GLFW_KEY_TAB) return "TAB";
        if (key == GLFW.GLFW_KEY_CAPS_LOCK) return "CAPS";
        String glfwName = GLFW.glfwGetKeyName(key, 0);
        if (glfwName != null && !glfwName.isEmpty()) return glfwName.toUpperCase();
        try {
            String n = InputUtil.fromKeyCode(new net.minecraft.client.input.KeyInput(key, 0, 0)).getLocalizedText().getString().toUpperCase();
            return n.isEmpty() ? "KEY_" + key : n;
        } catch (Exception e) {
            return "KEY_" + key;
        }
    }

    @Override
    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;

        boolean over = interactive && Widgets.inside(mx, my, x, y, w, height());
        float hv = hoverAnim.to(over || listening).get();

        Fonts.REGULAR.drawCentered(ctx, name, x + 4f, y + 8f, 6.0f, Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, hv));

        String keyStr = listening ? "..." : keyName(getter.get());
        float keyTextW = Fonts.REGULAR.width(keyStr, 5.5f);
        float kw = keyTextW + 10f;
        float bx = x + w - kw - 4f;

        // Apple SF Keycap
        int bg = listening ? Theme.accent() : Colors.lerp(0xFF1B1F2C, 0xFF242A3C, hv);
        Render2D.shadow(ctx, bx, y + 2f, kw, 12f, 3.5f, 3f, 0x35000000);
        Render2D.rect(ctx, bx, y + 2f, kw, 12f, 3.5f, bg);
        Render2D.outline(ctx, bx, y + 2f, kw, 12f, 3.5f, 0.7f, listening ? 0x80FFFFFF : 0x20FFFFFF);
        Fonts.REGULAR.drawCentered(ctx, keyStr, bx + (kw - keyTextW) / 2f, y + 8f, 5.5f, listening ? 0xFFFFFFFF : Theme.TEXT);
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && Widgets.inside(mx, my, x, y, w, height())) {
            listening = !listening;
            return true;
        } else if (listening) {
            listening = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                setter.accept(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                setter.accept(keyCode);
            }
            listening = false;
            return true;
        }
        return false;
    }
}
