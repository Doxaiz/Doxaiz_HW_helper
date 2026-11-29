package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.gui.component.*;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.*;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class ModuleCard {

    public static final float HEADER_H = 26f;
    private static final float RADIUS = 8f;
    private static final float PAD = 9f;
    private static final float INSET = 6f;
    private static final float ROW_GAP = 4f;

    private record Row(Setting<?> setting, SettingComponent component) {
    }

    public final Module module;
    private final List<Row> rows = new ArrayList<>();
    private final Anim enabled;
    private final Anim hover = new Anim(14f);
    private final Anim expand = new Anim(12f);
    private final Anim chevronHover = new Anim(16f);
    private final Anim helpHover = new Anim(16f);
    private boolean expanded;

    public float x, y, w, h;
    private float lastHelpX, lastHelpY, lastHelpSize = 12f;

    public ModuleCard(Module module) {
        this.module = module;
        this.enabled = new Anim(module.isEnabled() ? 1f : 0f, 14f);
        for (Setting<?> setting : module.getSettings()) {
            SettingComponent component = switch (setting) {
                case BooleanSetting b -> new BooleanComponent(b);
                case NumberSetting n -> new SliderComponent(n);
                case ModeSetting m -> new ModeComponent(m);
                case BindSetting b -> new BindComponent(b.getName(), b::get, b::set);
                case ColorSetting c -> new ColorComponent(c);
                default -> null;
            };
            if (component != null) rows.add(new Row(setting, component));
        }
        if (module.isToggleable()) {
            rows.add(new Row(null, new BindComponent("Бинд", module::getKey, module::setKey)));
        }
    }

    public boolean hasSettings() {
        return !rows.isEmpty();
    }

    private List<Row> visibleRows() {
        List<Row> list = new ArrayList<>(rows.size());
        for (Row row : rows) if (row.setting == null || row.setting.isVisible()) list.add(row);
        return list;
    }

    private float rowsHeight() {
        float total = 0;
        for (Row row : visibleRows()) total += row.component.height() + ROW_GAP;
        return total;
    }

    private float expandProgress() {
        return Anim.easeOutCubic(expand.to(expanded).get());
    }

    public float height() {
        float e = expandProgress();
        return e <= 0.001f ? HEADER_H : HEADER_H + (rowsHeight() + INSET - ROW_GAP + 2f) * e;
    }

    private float switchX() {
        return x + w - PAD - Widgets.SWITCH_W;
    }

    private float chevronX() {
        return module.isToggleable() ? switchX() - 12f : x + w - PAD - 8f;
    }

    private boolean overChevron(float mx, float my) {
        return hasSettings() && Widgets.inside(mx, my, chevronX() - 4f, y + 4f, 16f, HEADER_H - 8f);
    }

    public boolean isOverHelp(float mx, float my) {
        return Widgets.inside(mx, my, lastHelpX - 2f, lastHelpY - 2f, lastHelpSize + 4f, lastHelpSize + 4f);
    }

    public boolean isOverHeader(float mx, float my) {
        return Widgets.inside(mx, my, x, y, w, HEADER_H);
    }

    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = height();

        float e = enabled.to(module.isEnabled()).get();
        float hv = hover.to(interactive && isOverHeader(mx, my)).get();
        float ex = expandProgress();

        // Apple Glass Card Elevation & Soft Drop Shadow
        if (e > 0.01f) {
            Render2D.shadow(ctx, x, y, w, h, RADIUS, 10f, Theme.accent(0.14f * e));
        } else {
            Render2D.shadow(ctx, x, y, w, h, RADIUS, 7f, 0x38000000);
        }

        // Frosted Glass Base (subtle calm elevation instead of harsh neon boxes)
        Render2D.rect(ctx, x, y, w, h, RADIUS, Colors.lerp(Theme.BG_CARD, 0xD21F2536, Math.max(hv * 0.7f, Math.max(e * 0.5f, ex * 0.4f))));

        if (e > 0.01f) {
            Render2D.rect(ctx, x, y, w, h, RADIUS, Colors.withAlpha(Theme.accent(), 0.07f * e));
            Render2D.outline(ctx, x, y, w, h, RADIUS, 0.8f, Colors.lerp(0x18FFFFFF, Colors.withAlpha(Theme.accent(), 0.34f), e));
        } else {
            Render2D.outline(ctx, x, y, w, h, RADIUS, 0.7f, 0x16FFFFFF);
        }

        float right = (hasSettings() ? chevronX() : module.isToggleable() ? switchX() : x + w - PAD) - 6f;

        // Keybind Apple Keycap Badge
        if (module.getKey() != GLFW.GLFW_KEY_UNKNOWN) {
            String key = BindComponent.keyName(module.getKey());
            float keyTextW = Fonts.REGULAR.width(key, 5.2f);
            float kw = keyTextW + 8f;
            right -= kw;
            Render2D.shadow(ctx, right, y + 6.5f, kw, 11f, 3f, 2f, 0x25000000);
            Render2D.rect(ctx, right, y + 6.5f, kw, 11f, 3f, 0x22FFFFFF);
            Render2D.outline(ctx, right, y + 6.5f, kw, 11f, 3f, 0.6f, 0x20FFFFFF);
            Fonts.REGULAR.drawCentered(ctx, key, right + (kw - keyTextW) / 2f, y + 12f, 5.2f, Theme.TEXT);
            right -= 5f;
        }

        // Title (guaranteed space for "?" badge before keycap/chevron)
        float maxTitleW = Math.max(20f, right - (x + PAD) - 18f);
        String name = Fonts.SEMIBOLD.trim(module.getName(), 6.8f, maxTitleW);
        Fonts.SEMIBOLD.drawCentered(ctx, name, x + PAD, y + HEADER_H / 2f, 6.8f,
                Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, Math.max(e, Math.max(hv * 0.6f, module.isToggleable() ? 0f : 0.8f))));

        // Help "?" icon button
        float nameW = Fonts.SEMIBOLD.width(name, 6.8f);
        this.lastHelpX = x + PAD + nameW + 5f;
        this.lastHelpSize = 11f;
        this.lastHelpY = y + (HEADER_H - lastHelpSize) / 2f;

        boolean overHelp = interactive && isOverHelp(mx, my);
        float hhv = helpHover.to(overHelp).get();

        Render2D.circle(ctx, lastHelpX + lastHelpSize / 2f, lastHelpY + lastHelpSize / 2f, lastHelpSize / 2f,
                Colors.lerp(0x10FFFFFF, Theme.accent(0.35f), hhv));
        Render2D.circleOutline(ctx, lastHelpX + lastHelpSize / 2f, lastHelpY + lastHelpSize / 2f, lastHelpSize / 2f, 0.7f,
                Colors.lerp(0x22FFFFFF, Theme.accent(), hhv));
        Fonts.SEMIBOLD.drawCentered(ctx, "?", lastHelpX + 4.2f, lastHelpY + lastHelpSize / 2f, 5.4f,
                Colors.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, hhv));

        // Switch toggle
        if (module.isToggleable()) {
            Widgets.toggle(ctx, switchX(), y + (HEADER_H - Widgets.SWITCH_H) / 2f, e, hv);
        }

        // Expand chevron
        if (hasSettings()) {
            float ch = chevronHover.to(interactive && overChevron(mx, my)).get();
            float cx = chevronX() + 4f, cy = y + HEADER_H / 2f;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(cx, cy);
            ctx.getMatrices().rotate((float) Math.PI * ex);
            Icons.CHEVRON.drawCentered(ctx, 0, 0, 8f, Colors.lerp(Colors.lerp(Theme.TEXT_MUTE, Theme.TEXT, ch), Theme.accent(), ex));
            ctx.getMatrices().popMatrix();
        }

        // Expand settings rows
        if (ex > 0.001f) {
            float rowY = y + HEADER_H + 2f;
            float rowW = w - INSET * 2f;
            Render2D.scissor(ctx, x + INSET, y + HEADER_H, rowW, height() - HEADER_H, () -> {
                float cy = rowY;
                for (Row row : visibleRows()) {
                    row.component.render(ctx, x + INSET, cy, rowW, mx, my, interactive);
                    cy += row.component.height() + ROW_GAP;
                }
            });
        }
    }

    public boolean mouseClicked(float mx, float my, int button) {
        if (isOverHelp(mx, my)) {
            return true;
        }

        if (Widgets.inside(mx, my, switchX(), y + (HEADER_H - Widgets.SWITCH_H) / 2f, Widgets.SWITCH_W, Widgets.SWITCH_H)) {
            if (module.isToggleable() && button == 0) {
                module.toggle();
                return true;
            }
        }

        if (overChevron(mx, my)) {
            if (button == 0) {
                expanded = !expanded;
                if (net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS != null) {
                    net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS.playCategoryChange();
                }
                return true;
            }
        }

        if (isOverHeader(mx, my)) {
            if (button == 0) {
                if (module.isToggleable()) {
                    module.toggle();
                    if (net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS != null) {
                        net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS.playToggle(module.isEnabled());
                    }
                }
                return true;
            } else if (button == 1 && hasSettings()) {
                expanded = !expanded;
                if (net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS != null) {
                    net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS.playCategoryChange();
                }
                return true;
            }
        }

        if (expanded) {
            float cy = y + HEADER_H + 2f;
            float rowW = w - INSET * 2f;
            for (Row row : visibleRows()) {
                if (row.component.mouseClicked(mx, my, button)) return true;
                cy += row.component.height() + ROW_GAP;
            }
        }

        return false;
    }

    public boolean mouseReleased(float mx, float my, int button) {
        if (expanded) {
            for (Row row : visibleRows()) {
                if (row.component.mouseReleased(mx, my, button)) return true;
            }
        }
        return false;
    }

    public boolean mouseDragged(float mx, float my, int button, double dx, double dy) {
        if (expanded) {
            for (Row row : visibleRows()) {
                if (row.component.mouseDragged(mx, my, button, dx, dy)) return true;
            }
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (expanded) {
            for (Row row : visibleRows()) {
                if (row.component.keyPressed(keyCode, scanCode, modifiers)) return true;
            }
        }
        return false;
    }
}
