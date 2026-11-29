package net.doxaiz.hwhelper.gui.component;

import net.minecraft.client.gui.DrawContext;

public abstract class SettingComponent {

    public abstract float height();

    public abstract void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive);

    public boolean mouseClicked(float mx, float my, int button) {
        return false;
    }

    public boolean mouseReleased(float mx, float my, int button) {
        return false;
    }

    public boolean mouseDragged(float mx, float my, int button, double dx, double dy) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }
}
