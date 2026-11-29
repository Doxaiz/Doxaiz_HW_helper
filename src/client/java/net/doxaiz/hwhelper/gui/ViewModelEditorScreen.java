package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.Config;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.ViewModelModule;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Interactive on-screen ViewModel editor: drag hands directly on screen, rotate with RMB, scale/depth with scroll.
 */
public class ViewModelEditorScreen extends Screen {

    private final Screen parent;
    private boolean editingMain = true;
    private boolean draggingPos = false;
    private boolean draggingRot = false;
    private double lastMouseX, lastMouseY;

    public ViewModelEditorScreen(Screen parent) {
        super(Text.literal("ViewModel Editor"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Keep world and hands 100% clear without blur or darkening
    }

    @Override
    protected void applyBlur(DrawContext context) {
    }

    @Override
    protected void renderDarkening(DrawContext context) {
    }

    @Override
    protected void renderDarkening(DrawContext context, int x, int y, int width, int height) {
    }

    @Override
    public void renderInGameBackground(DrawContext context) {
    }

    @Override
    public void close() {
        Config.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ViewModelModule vm = ModuleManager.VIEW_MODEL;
        float sw = width;
        float sh = height;

        // Top instructional capsule
        String hint = "ЛКМ: позиция X/Y  •  ПКМ: вращение  •  Колесо: размер  •  Shift+Колесо: глубина Z  •  Ctrl+Колесо: наклон Z";
        float hw = Fonts.REGULAR.width(hint, 5.4f) + 20f;
        float hx = (sw - hw) / 2f;
        float hy = 12f;
        Render2D.shadow(ctx, hx, hy, hw, 18f, 9f, 10f, 0x70000000);
        Render2D.rect(ctx, hx, hy, hw, 18f, 9f, 0xD80D111A);
        Render2D.outline(ctx, hx, hy, hw, 18f, 9f, 0.8f, 0x24FFFFFF);
        Fonts.REGULAR.drawCentered(ctx, hint, hx + 10f, hy + 9f, 5.4f, Theme.TEXT_DIM);

        // Bottom floating Apple Liquid Glass dock
        float dockW = 340f;
        float dockH = 66f;
        float dx = (sw - dockW) / 2f;
        float dy = sh - dockH - 16f;

        Render2D.shadow(ctx, dx, dy, dockW, dockH, 12f, 18f, 0x90000000);
        Render2D.rect(ctx, dx, dy, dockW, dockH, 12f, 0xE60D111A);
        Render2D.outline(ctx, dx, dy, dockW, dockH, 12f, 0.9f, 0x24FFFFFF);

        // Row 1: Hand Switcher + Preset + Reset + Done
        float r1Y = dy + 8f;
        float btnH = 17f;

        boolean overMain = Widgets.inside(mouseX, mouseY, dx + 10f, r1Y, 76f, btnH);
        drawPill(ctx, dx + 10f, r1Y, 76f, btnH, "Основная", editingMain, overMain);

        boolean overOff = Widgets.inside(mouseX, mouseY, dx + 90f, r1Y, 64f, btnH);
        drawPill(ctx, dx + 90f, r1Y, 64f, btnH, "Вторая", !editingMain, overOff);

        String presetLabel = "Пресет: " + vm.preset.get();
        float presetW = 104f;
        boolean overPreset = Widgets.inside(mouseX, mouseY, dx + 158f, r1Y, presetW, btnH);
        drawPill(ctx, dx + 158f, r1Y, presetW, btnH, Fonts.REGULAR.trim(presetLabel, 5.3f, presetW - 10f), false, overPreset);

        boolean overReset = Widgets.inside(mouseX, mouseY, dx + dockW - 68f, r1Y, 58f, btnH);
        drawPill(ctx, dx + dockW - 68f, r1Y, 58f, btnH, "Сброс", false, overReset);

        // Row 2: Live readouts + Done button
        float x = editingMain ? vm.mainX.getFloat() : vm.offX.getFloat();
        float y = editingMain ? vm.mainY.getFloat() : vm.offY.getFloat();
        float z = editingMain ? vm.mainZ.getFloat() : vm.offZ.getFloat();
        float s = editingMain ? vm.mainScale.getFloat() : vm.offScale.getFloat();
        float rx = editingMain ? vm.mainRotX.getFloat() : vm.offRotX.getFloat();
        float ry = editingMain ? vm.mainRotY.getFloat() : vm.offRotY.getFloat();
        float rz = editingMain ? vm.mainRotZ.getFloat() : vm.offRotZ.getFloat();

        String stats = String.format(Locale.ROOT,
                "X: %.2f   Y: %.2f   Z: %.2f   •   Размер: %.2fx   •   Вращ: %.0f° / %.0f° / %.0f°",
                x, y, z, s, rx, ry, rz);
        Fonts.SEMIBOLD.drawCentered(ctx, stats, dx + 12f, dy + 42f, 5.4f, Theme.TEXT);

        boolean overDone = Widgets.inside(mouseX, mouseY, dx + dockW - 68f, dy + dockH - 22f, 58f, 16f);
        drawPill(ctx, dx + dockW - 68f, dy + dockH - 22f, 58f, 16f, "Готово", true, overDone);
    }

    private void drawPill(DrawContext ctx, float x, float y, float w, float h, String label, boolean active, boolean hover) {
        int bg = active ? Theme.accent() : (hover ? 0x2EFFFFFF : 0x18FFFFFF);
        Render2D.rect(ctx, x, y, w, h, h / 2f, bg);
        if (!active) {
            Render2D.outline(ctx, x, y, w, h, h / 2f, 0.7f, 0x20FFFFFF);
        }
        float tw = Fonts.SEMIBOLD.width(label, 5.4f);
        Fonts.SEMIBOLD.drawCentered(ctx, label, x + (w - tw) / 2f, y + h / 2f, 5.4f, active ? 0xFFFFFFFF : Theme.TEXT);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        float dockW = 340f;
        float dockH = 66f;
        float dx = (width - dockW) / 2f;
        float dy = height - dockH - 16f;
        float r1Y = dy + 8f;
        float btnH = 17f;

        if (button == 0) {
            if (Widgets.inside((float) mx, (float) my, dx + 10f, r1Y, 76f, btnH)) {
                editingMain = true;
                return true;
            }
            if (Widgets.inside((float) mx, (float) my, dx + 90f, r1Y, 64f, btnH)) {
                editingMain = false;
                return true;
            }
            if (Widgets.inside((float) mx, (float) my, dx + 158f, r1Y, 104f, btnH)) {
                ModuleManager.VIEW_MODEL.preset.cycle();
                return true;
            }
            if (Widgets.inside((float) mx, (float) my, dx + dockW - 68f, r1Y, 58f, btnH)) {
                ModuleManager.VIEW_MODEL.resetHand(editingMain);
                return true;
            }
            if (Widgets.inside((float) mx, (float) my, dx + dockW - 68f, dy + dockH - 22f, 58f, 16f)) {
                close();
                return true;
            }
            if (!Widgets.inside((float) mx, (float) my, dx, dy, dockW, dockH)) {
                draggingPos = true;
                lastMouseX = mx;
                lastMouseY = my;
                return true;
            }
        } else if (button == 1 && !Widgets.inside((float) mx, (float) my, dx, dy, dockW, dockH)) {
            draggingRot = true;
            lastMouseX = mx;
            lastMouseY = my;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingPos = false;
        draggingRot = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        ViewModelModule vm = ModuleManager.VIEW_MODEL;
        double mx = click.x();
        double my = click.y();
        double dx = mx - lastMouseX;
        double dy = my - lastMouseY;
        lastMouseX = mx;
        lastMouseY = my;

        if (draggingPos) {
            float sens = 0.0045f;
            if (editingMain) {
                vm.mainX.set(Math.clamp(vm.mainX.get() + dx * sens, -1.5, 1.5));
                vm.mainY.set(Math.clamp(vm.mainY.get() - dy * sens, -1.5, 1.5));
            } else {
                vm.offX.set(Math.clamp(vm.offX.get() + dx * sens, -1.5, 1.5));
                vm.offY.set(Math.clamp(vm.offY.get() - dy * sens, -1.5, 1.5));
            }
            return true;
        }
        if (draggingRot) {
            float sens = 0.55f;
            if (editingMain) {
                vm.mainRotY.set(Math.clamp(vm.mainRotY.get() + dx * sens, -180.0, 180.0));
                vm.mainRotX.set(Math.clamp(vm.mainRotX.get() + dy * sens, -180.0, 180.0));
            } else {
                vm.offRotY.set(Math.clamp(vm.offRotY.get() + dx * sens, -180.0, 180.0));
                vm.offRotX.set(Math.clamp(vm.offRotX.get() + dy * sens, -180.0, 180.0));
            }
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        ViewModelModule vm = ModuleManager.VIEW_MODEL;
        long win = client != null && client.getWindow() != null ? client.getWindow().getHandle() : 0L;
        boolean shift = win != 0L && (GLFW.glfwGetKey(win, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS);
        boolean ctrl = win != 0L && (GLFW.glfwGetKey(win, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS);

        if (shift) {
            double dz = verticalAmount * 0.04;
            if (editingMain) vm.mainZ.set(Math.clamp(vm.mainZ.get() + dz, -1.5, 1.5));
            else vm.offZ.set(Math.clamp(vm.offZ.get() + dz, -1.5, 1.5));
        } else if (ctrl) {
            double drz = verticalAmount * 4.0;
            if (editingMain) vm.mainRotZ.set(Math.clamp(vm.mainRotZ.get() + drz, -180.0, 180.0));
            else vm.offRotZ.set(Math.clamp(vm.offRotZ.get() + drz, -180.0, 180.0));
        } else {
            double ds = verticalAmount * 0.05;
            if (editingMain) vm.mainScale.set(Math.clamp(vm.mainScale.get() + ds, 0.2, 2.5));
            else vm.offScale.set(Math.clamp(vm.offScale.get() + ds, 0.2, 2.5));
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
