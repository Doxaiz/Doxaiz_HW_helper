package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class KeybindsWidget extends HudWidget {

    private static final float SIZE = 6.0f, LINE_H = 13f, PAD = 6f;

    private final BooleanSetting onlyEnabled = option("Только включённые", true);

    public record KeyEntry(String keyName, String moduleName, boolean enabled) {}
    private final List<KeyEntry> entries = new ArrayList<>();

    public KeybindsWidget() {
        super("keybinds", "Бинды клавиш", 0f, 0.6f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.KEYBINDS_HUD != null && ModuleManager.KEYBINDS_HUD.isEnabled();
    }

    @Override
    public void setVisible(boolean visible) {
        if (ModuleManager.KEYBINDS_HUD != null) ModuleManager.KEYBINDS_HUD.setEnabled(visible);
    }

    @Override
    protected void layout(boolean editing) {
        entries.clear();
        net.doxaiz.hwhelper.module.hud.KeybindsHudModule khm = ModuleManager.get(net.doxaiz.hwhelper.module.hud.KeybindsHudModule.class);
        boolean useOnlyEn = khm != null ? khm.onlyActive.get() : onlyEnabled.get();

        for (Module m : ModuleManager.all()) {
            if (m.getKey() > 0) {
                if (useOnlyEn && !m.isEnabled()) continue;
                String kName = getKeyName(m.getKey());
                entries.add(new KeyEntry(kName, m.getName(), m.isEnabled()));
            }
        }

        if (entries.isEmpty() && editing) {
            entries.add(new KeyEntry("R", "Trails", true));
            entries.add(new KeyEntry("G", "Jump Circles", true));
            entries.add(new KeyEntry("V", "Crosshair", false));
        }

        float maxW = 85f;
        for (KeyEntry ke : entries) {
            float keyW = Math.max(14f, Fonts.SEMIBOLD.width(ke.keyName, SIZE - 0.5f) + 8f);
            float lineW = PAD * 2f + keyW + 8f + Fonts.REGULAR.width(ke.moduleName, SIZE) + 24f;
            if (lineW > maxW) maxW = lineW;
        }

        w = maxW;
        h = Math.max(LINE_H + PAD, entries.size() * LINE_H + PAD + 12f);
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        if (entries.isEmpty() && !editing) return;

        net.doxaiz.hwhelper.module.hud.KeybindsHudModule khm = ModuleManager.get(net.doxaiz.hwhelper.module.hud.KeybindsHudModule.class);
        String st = khm != null ? khm.style.get() : "Apple Glass";
        String kStyle = khm != null ? khm.keycapStyle.get() : "Apple Keycap (Кейкап)";
        String cMode = khm != null ? khm.colorMode.get() : "Акцент темы";

        int accColor;
        if ("Радуга".equals(cMode)) {
            float hue = (System.currentTimeMillis() % 3500L) / 3500.0f;
            accColor = java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        } else if ("Белый".equals(cMode)) {
            accColor = 0xFFFFFFFF;
        } else if ("Неоновый циановый".equals(cMode)) {
            accColor = 0xFF00E5FF;
        } else if ("Свой цвет".equals(cMode) && khm != null) {
            accColor = khm.customColor.getEffectiveColor();
        } else {
            accColor = Theme.accent();
        }

        if ("Неоновый контур".equals(st) || "Неон".equals(st)) {
            HudDraw.glass(ctx, x, y, w, h, 6f);
            Render2D.outline(ctx, x, y, w, h, 6f, 1.2f, accColor);
        } else if ("Компактный".equals(st)) {
            Render2D.rect(ctx, x, y, w, h, 4f, 0xDD0D111A);
            Render2D.outline(ctx, x, y, w, h, 4f, 0.8f, 0x22FFFFFF);
        } else if ("Минимализм".equals(st) || "Минимал".equals(st)) {
            Render2D.rect(ctx, x, y, w, h, 3.5f, 0xAA0B0D14);
        } else {
            // Apple Glass
            HudDraw.glass(ctx, x, y, w, h, 6f);
        }

        // Header
        float curY = y + 4f;
        Render2D.rect(ctx, x + PAD, curY + 2f, 3f, 7f, 1.5f, accColor);
        Fonts.SEMIBOLD.draw(ctx, "Бинды", x + PAD + 6f, curY + 1f, SIZE + 0.4f, Theme.TEXT);
        curY += 13f;

        for (KeyEntry ke : entries) {
            float textOffset;

            if ("Apple Keycap (Кейкап)".equals(kStyle)) {
                float kw = Math.max(14f, Fonts.SEMIBOLD.width(ke.keyName, SIZE - 0.5f) + 8f);
                float kh = 10f;
                float kx = x + PAD;
                float ky = curY + 1.5f;

                // Keycap body (translucent dark with frosted border)
                Render2D.rect(ctx, kx, ky, kw, kh, 2.5f, 0xFF181C26);
                Render2D.outline(ctx, kx, ky, kw, kh, 2.5f, 0.7f, 0x35FFFFFF);

                float keyTextW = Fonts.SEMIBOLD.width(ke.keyName, SIZE - 0.6f);
                Fonts.SEMIBOLD.drawCentered(ctx, ke.keyName, kx + (kw - keyTextW) / 2.0f, ky + kh / 2.0f, SIZE - 0.6f, accColor);
                textOffset = kw + 6f;
            } else if ("Квадратные скобки [R]".equals(kStyle)) {
                String kTag = "[" + ke.keyName + "]";
                Fonts.SEMIBOLD.draw(ctx, kTag, x + PAD, curY + 2f, SIZE, accColor);
                textOffset = Fonts.SEMIBOLD.width(kTag, SIZE) + 6f;
            } else {
                // Минимал
                Fonts.SEMIBOLD.draw(ctx, ke.keyName, x + PAD, curY + 2f, SIZE, accColor);
                textOffset = Fonts.SEMIBOLD.width(ke.keyName, SIZE) + 6f;
            }

            // Module name
            Fonts.REGULAR.draw(ctx, ke.moduleName, x + PAD + textOffset, curY + 2.5f, SIZE, Theme.TEXT);

            // State pill [ВКЛ / ВЫКЛ]
            String stateTag = ke.enabled ? "ВКЛ" : "ВЫКЛ";
            int stateColor = ke.enabled ? 0xFF2ED573 : 0xFFFF4757;
            float stateW = Fonts.SEMIBOLD.width(stateTag, SIZE - 0.8f);
            float pillW = stateW + 8f;
            float pillH = 9f;
            float px = x + w - PAD - pillW;
            float py = curY + 2.0f;

            Render2D.rect(ctx, px, py, pillW, pillH, 2.0f, ke.enabled ? 0x252ED573 : 0x25FF4757);
            float stateTextW = Fonts.SEMIBOLD.width(stateTag, SIZE - 0.8f);
            Fonts.SEMIBOLD.drawCentered(ctx, stateTag, px + (pillW - stateTextW) / 2.0f, py + pillH / 2.0f, SIZE - 0.8f, stateColor);

            curY += LINE_H;
        }
    }

    private static String getKeyName(int key) {
        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null && !name.isEmpty()) {
            return name.toUpperCase();
        }
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            default -> "KEY_" + key;
        };
    }
}