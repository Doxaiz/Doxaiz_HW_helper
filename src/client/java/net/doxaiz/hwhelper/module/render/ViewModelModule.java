package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.ViewModelEditorScreen;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BindSetting;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

public class ViewModelModule extends Module implements TickListener {

    public final BooleanSetting openEditor = addSetting(new BooleanSetting("Настроить на экране", false));
    public final BindSetting editorBind = addSetting(new BindSetting("Бинд редактора рук", GLFW.GLFW_KEY_UNKNOWN));

    public final ModeSetting preset = addSetting(
            new ModeSetting("Пресет положения",
                    "Кастом", "Apple Minimal", "Small (1.8 Style)", "CS:GO View", "Shield Lowered"));

    public final NumberSetting mainX = addSetting(new NumberSetting("Смещение X (Основная)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting mainY = addSetting(new NumberSetting("Смещение Y (Основная)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting mainZ = addSetting(new NumberSetting("Смещение Z (Основная)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting mainScale = addSetting(new NumberSetting("Масштаб (Основная)", 1.0, 0.2, 2.5, 0.02));
    public final NumberSetting mainRotX = addSetting(new NumberSetting("Вращение X (Основная)", 0.0, -180.0, 180.0, 2.0));
    public final NumberSetting mainRotY = addSetting(new NumberSetting("Вращение Y (Основная)", 0.0, -180.0, 180.0, 2.0));
    public final NumberSetting mainRotZ = addSetting(new NumberSetting("Вращение Z (Основная)", 0.0, -180.0, 180.0, 2.0));

    public final NumberSetting offX = addSetting(new NumberSetting("Смещение X (Вторая)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting offY = addSetting(new NumberSetting("Смещение Y (Вторая)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting offZ = addSetting(new NumberSetting("Смещение Z (Вторая)", 0.0, -1.5, 1.5, 0.02));
    public final NumberSetting offScale = addSetting(new NumberSetting("Масштаб (Вторая)", 1.0, 0.2, 2.5, 0.02));
    public final NumberSetting offRotX = addSetting(new NumberSetting("Вращение X (Вторая)", 0.0, -180.0, 180.0, 2.0));
    public final NumberSetting offRotY = addSetting(new NumberSetting("Вращение Y (Вторая)", 0.0, -180.0, 180.0, 2.0));
    public final NumberSetting offRotZ = addSetting(new NumberSetting("Вращение Z (Вторая)", 0.0, -180.0, 180.0, 2.0));

    private boolean editorBindWasDown = false;

    public ViewModelModule() {
        super("Вид от первого лица", "Настройка кастомного положения, наклона и масштаба рук/предметов прямо на экране", Category.RENDER, false);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (openEditor.get()) {
            openEditor.set(false);
            if (!isEnabled()) setEnabled(true);
            if (mc.player != null) {
                mc.setScreen(new ViewModelEditorScreen(mc.currentScreen));
            }
        }
        int key = editorBind.get();
        if (key != GLFW.GLFW_KEY_UNKNOWN && mc.getWindow() != null) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), key) == GLFW.GLFW_PRESS;
            if (down && !editorBindWasDown && mc.currentScreen == null && mc.player != null) {
                if (!isEnabled()) setEnabled(true);
                mc.setScreen(new ViewModelEditorScreen(null));
            }
            editorBindWasDown = down;
        } else {
            editorBindWasDown = false;
        }
    }

    public void applyPosition(MatrixStack matrices, Hand hand) {
        if (!isEnabled()) return;
        boolean main = (hand == Hand.MAIN_HAND);
        float x = main ? mainX.getFloat() : offX.getFloat();
        float y = main ? mainY.getFloat() : offY.getFloat();
        float z = main ? mainZ.getFloat() : offZ.getFloat();

        String p = preset.get();
        if ("Apple Minimal".equals(p)) {
            x += main ? 0.05f : -0.05f;
            y -= 0.05f;
        } else if ("Small (1.8 Style)".equals(p)) {
            y -= 0.08f;
        } else if ("CS:GO View".equals(p)) {
            x += main ? 0.12f : -0.12f;
            y -= 0.12f;
            z -= 0.15f;
        } else if ("Shield Lowered".equals(p) && !main) {
            y -= 0.35f;
        }

        if (x != 0f || y != 0f || z != 0f) {
            matrices.translate(x, y, z);
        }
    }

    public void applyRotationAndScale(MatrixStack matrices, Hand hand) {
        if (!isEnabled()) return;
        boolean main = (hand == Hand.MAIN_HAND);
        float s = main ? mainScale.getFloat() : offScale.getFloat();

        String p = preset.get();
        if ("Apple Minimal".equals(p)) {
            s *= 0.88f;
        } else if ("Small (1.8 Style)".equals(p)) {
            s *= 0.82f;
        } else if ("Shield Lowered".equals(p) && !main) {
            s *= 0.85f;
        }

        float rx = main ? mainRotX.getFloat() : offRotX.getFloat();
        float ry = main ? mainRotY.getFloat() : offRotY.getFloat();
        float rz = main ? mainRotZ.getFloat() : offRotZ.getFloat();

        if (rx != 0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
        if (ry != 0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
        if (rz != 0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));
        if (s != 1.0f) {
            matrices.scale(s, s, s);
        }
    }

    public void resetHand(boolean main) {
        if (main) {
            mainX.set(0.0);
            mainY.set(0.0);
            mainZ.set(0.0);
            mainScale.set(1.0);
            mainRotX.set(0.0);
            mainRotY.set(0.0);
            mainRotZ.set(0.0);
        } else {
            offX.set(0.0);
            offY.set(0.0);
            offZ.set(0.0);
            offScale.set(1.0);
            offRotX.set(0.0);
            offRotY.set(0.0);
            offRotZ.set(0.0);
        }
    }
}
