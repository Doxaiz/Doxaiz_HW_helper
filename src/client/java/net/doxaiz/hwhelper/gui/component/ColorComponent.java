package net.doxaiz.hwhelper.gui.component;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.gui.Widgets;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;

public class ColorComponent extends SettingComponent {

    private final ColorSetting setting;
    private final Anim hoverAnim = new Anim(14f);
    private final Anim expandAnim = new Anim(16f);
    private boolean expanded;

    private float x, y, w;
    private float lastBx, lastBw;

    // Official Apple System Palette (WWDC SF Pro Design System)
    private static final int[] PRESETS = {
            Theme.Accent.APPLE_BLUE.primary,   // #007AFF
            Theme.Accent.APPLE_PURPLE.primary, // #AF52DE
            Theme.Accent.APPLE_INDIGO.primary, // #5856D6
            Theme.Accent.APPLE_PINK.primary,   // #FF2D55
            Theme.Accent.APPLE_ORANGE.primary, // #FF9500
            Theme.Accent.APPLE_MINT.primary,   // #30B0C7
            Theme.Accent.APPLE_CYAN.primary,   // #32ADE6
            Theme.Accent.APPLE_GREEN.primary,  // #34C759
            0xFFFFFFFF                         // Pure White
    };

    public ColorComponent(ColorSetting setting) {
        this.setting = setting;
    }

    @Override
    public float height() {
        float p = Anim.easeOutCubic(expandAnim.to(expanded ? 1.0f : 0.0f).get());
        return 16f + (22f * p);
    }

    @Override
    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;

        boolean overHeader = interactive && Widgets.inside(mx, my, x, y, w, 16f);
        float hv = hoverAnim.to(overHeader).get();

        Fonts.REGULAR.drawCentered(ctx, setting.getName(), x + 4f, y + 8f, 6.0f, Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, hv));

        int curCol = setting.getEffectiveColor();
        boolean isRainbow = setting.isRainbow();

        // Hex representation: #RRGGBB
        String hexStr = isRainbow ? "Радуга 🌈" : String.format("#%06X", (curCol & 0x00FFFFFF));
        float textW = Fonts.REGULAR.width(hexStr, 5.5f);
        float btnW = textW + 18f;
        float btnH = 12f;
        float btnX = x + w - btnW - 4f;
        float btnY = y + 2f;

        this.lastBx = btnX;
        this.lastBw = btnW;

        // Apple Swatch Pill Button
        Render2D.rect(ctx, btnX, btnY, btnW, btnH, 3.5f, Colors.lerp(Theme.SURFACE_RAISED, Theme.TRACK, hv));
        Render2D.outline(ctx, btnX, btnY, btnW, btnH, 3.5f, 0.7f, Colors.lerp(Theme.BORDER, Theme.accent(0.6f), Math.max(hv, expanded ? 1f : 0f)));

        // Color Swatch Circle with Hairline Border
        Render2D.circle(ctx, btnX + 7f, btnY + 6f, 3.5f, curCol);
        Render2D.circleOutline(ctx, btnX + 7f, btnY + 6f, 3.5f, 0.6f, 0x66FFFFFF);

        // Text
        Fonts.REGULAR.drawCentered(ctx, hexStr, btnX + 13f, btnY + 6f, 5.5f, Theme.TEXT);

        // Expanded Apple Palette Popover
        float p = Anim.easeOutCubic(expandAnim.get());
        if (p > 0.01f) {
            float palX = x + 4f;
            float palY = y + 17f;
            float palW = w - 8f;
            float palH = 20f;
            float visH = palH * p;

            Render2D.scissor(ctx, palX - 2f, palY - 1f, palW + 4f, visH + 2f, () -> {
                // Frosted Glass Popover Slab with Specular Catch-light
                Render2D.shadow(ctx, palX, palY, palW, palH, 5f, 10f, 0x85000000);
                Render2D.rect(ctx, palX, palY, palW, palH, 5f, 0xF2121522);
                Render2D.outline(ctx, palX, palY, palW, palH, 5f, 0.8f, Theme.BORDER);

                float curDotX = palX + 8f;
                float dotY = palY + 10f;

                for (int col : PRESETS) {
                    boolean dotHover = interactive && Widgets.inside(mx, my, curDotX - 5f, dotY - 5f, 10f, 10f);
                    boolean isCur = !isRainbow && (setting.get() == col);
                    float r = isCur ? 4.2f : (dotHover ? 3.8f : 3.2f);

                    Render2D.circle(ctx, curDotX, dotY, r, col);
                    if (isCur) {
                        Render2D.circleOutline(ctx, curDotX, dotY, r + 1.2f, 0.8f, 0xFFFFFFFF);
                    } else if (dotHover) {
                        Render2D.circleOutline(ctx, curDotX, dotY, r + 1.0f, 0.6f, 0x88FFFFFF);
                    }
                    curDotX += 13f;
                }

                // Rainbow toggle badge at the end of the palette
                float rainX = palX + palW - 24f;
                float rainY = palY + 3.5f;
                boolean rainHover = interactive && Widgets.inside(mx, my, rainX, rainY, 20f, 13f);
                int rainBg = isRainbow ? Colors.withAlpha(Theme.accent(), 0.35f) : (rainHover ? 0x22FFFFFF : 0x11FFFFFF);
                int rainBorder = isRainbow ? Theme.accent() : 0x25FFFFFF;

                Render2D.rect(ctx, rainX, rainY, 20f, 13f, 3.5f, rainBg);
                Render2D.outline(ctx, rainX, rainY, 20f, 13f, 3.5f, 0.7f, rainBorder);
                Render2D.circle(ctx, rainX + 5.5f, rainY + 6.5f, 2.1f, 0xFFFF3B30);
                Render2D.circle(ctx, rainX + 10.0f, rainY + 6.5f, 2.1f, 0xFF30D158);
                Render2D.circle(ctx, rainX + 14.5f, rainY + 6.5f, 2.1f, 0xFF0A84FF);
            });
        }
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0) {
            // Click header swatch button to expand/collapse
            if (Widgets.inside(mx, my, lastBx, y + 2f, lastBw, 12f)) {
                expanded = !expanded;
                return true;
            }

            // Click inside palette
            if (expanded) {
                float palX = x + 4f;
                float palY = y + 17f;
                float palW = w - 8f;
                float palH = 20f;

                if (Widgets.inside(mx, my, palX, palY, palW, palH)) {
                    float curDotX = palX + 8f;
                    float dotY = palY + 10f;

                    for (int col : PRESETS) {
                        if (Widgets.inside(mx, my, curDotX - 5f, dotY - 5f, 10f, 10f)) {
                            setting.set(col);
                            setting.setRainbow(false);
                            expanded = false;
                            return true;
                        }
                        curDotX += 13f;
                    }

                    // Rainbow toggle click
                    float rainX = palX + palW - 24f;
                    float rainY = palY + 3.5f;
                    if (Widgets.inside(mx, my, rainX, rainY, 20f, 13f)) {
                        setting.setRainbow(!setting.isRainbow());
                        expanded = false;
                        return true;
                    }
                    return true;
                }
                // Clicked outside palette
                expanded = false;
            }
        }
        return false;
    }
}
