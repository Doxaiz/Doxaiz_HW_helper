package net.doxaiz.hwhelper.gui.component;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.gui.Widgets;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public class ModeComponent extends SettingComponent {

    private final ModeSetting setting;
    private final Anim hoverAnim = new Anim(14f);
    private final Anim playHoverAnim = new Anim(14f);
    private final Anim expandAnim = new Anim(16f);
    private boolean expanded;

    private float x, y, w;
    private float lastPlayX, lastPlayY, lastPlayW = 14f, lastPlayH = 12f;
    private float lastBx, lastBw;
    private final boolean isSound;

    public ModeComponent(ModeSetting setting) {
        this.setting = setting;
        this.isSound = SoundPreview.isSoundSetting(setting.getName());
    }

    @Override
    public float height() {
        float p = Anim.easeOutCubic(expandAnim.to(expanded ? 1.0f : 0.0f).get());
        if (p <= 0.001f) return 16f;
        float listH = setting.getModes().size() * 14f + 4f;
        return 16f + listH * p;
    }

    @Override
    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;

        boolean overHeader = interactive && Widgets.inside(mx, my, x, y, w, 16f);
        float hv = hoverAnim.to(overHeader).get();

        Fonts.REGULAR.drawCentered(ctx, setting.getName(), x + 4f, y + 8f, 6.0f, Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, hv));

        String mode = setting.get();
        float mw = Fonts.REGULAR.width(mode, 5.8f) + 16f;

        if (isSound) {
            lastPlayW = 14f;
            lastPlayH = 12f;
            lastPlayX = x + w - lastPlayW - 4f;
            lastPlayY = y + 2f;
            lastBw = mw;
            lastBx = lastPlayX - 4f - mw;

            // Apple macOS Style Popover Selector Button
            Render2D.rect(ctx, lastBx, y + 2f, lastBw, 12f, 3.5f, Colors.lerp(Theme.SURFACE_RAISED, Theme.TRACK, hv));
            Render2D.outline(ctx, lastBx, y + 2f, lastBw, 12f, 3.5f, 0.7f, Colors.lerp(Theme.BORDER, Theme.accent(0.6f), Math.max(hv, expanded ? 1f : 0f)));
            Fonts.REGULAR.drawCentered(ctx, mode, lastBx + 5f, y + 8f, 5.8f, Theme.TEXT);

            // Vector Chevron indicator
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(lastBx + lastBw - 6.5f, y + 8f);
            if (expanded) ctx.getMatrices().rotate((float) Math.PI);
            Icons.CHEVRON.drawCentered(ctx, 0, 0, 5.2f, Theme.TEXT_DIM);
            ctx.getMatrices().popMatrix();

            // Render Sound Play Preview Button (macOS Circular/Rounded Icon Button)
            boolean overPlay = interactive && Widgets.inside(mx, my, lastPlayX, lastPlayY, lastPlayW, lastPlayH);
            float phv = playHoverAnim.to(overPlay).get();

            int playBg = Colors.lerp(Theme.SURFACE_RAISED, Colors.withAlpha(Theme.accent(), 0.28f), phv);
            int playBorder = Colors.lerp(Theme.BORDER, Theme.accent(0.8f), phv);
            int playColor = Colors.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, phv);

            Render2D.rect(ctx, lastPlayX, lastPlayY, lastPlayW, lastPlayH, 3.5f, playBg);
            Render2D.outline(ctx, lastPlayX, lastPlayY, lastPlayW, lastPlayH, 3.5f, 0.7f, playBorder);
            Icons.PLAY.drawCentered(ctx, lastPlayX + lastPlayW / 2f + 0.5f, lastPlayY + lastPlayH / 2f, 6.0f, playColor);
        } else {
            lastBx = x + w - mw - 4f;
            lastBw = mw;
            Render2D.rect(ctx, lastBx, y + 2f, mw, 12f, 3.5f, Colors.lerp(Theme.SURFACE_RAISED, Theme.TRACK, hv));
            Render2D.outline(ctx, lastBx, y + 2f, mw, 12f, 3.5f, 0.7f, Colors.lerp(Theme.BORDER, Theme.accent(0.6f), Math.max(hv, expanded ? 1f : 0f)));
            Fonts.REGULAR.drawCentered(ctx, mode, lastBx + 5f, y + 8f, 5.8f, Theme.TEXT);

            // Vector Chevron indicator
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(lastBx + mw - 6.5f, y + 8f);
            if (expanded) ctx.getMatrices().rotate((float) Math.PI);
            Icons.CHEVRON.drawCentered(ctx, 0, 0, 5.2f, Theme.TEXT_DIM);
            ctx.getMatrices().popMatrix();
        }

        // Render Expanded Dropdown List (Apple Glass Popover Menu)
        float p = Anim.easeOutCubic(expandAnim.get());
        if (p > 0.01f) {
            List<String> modes = setting.getModes();
            float fullListH = modes.size() * 14f + 4f;
            float visibleListH = fullListH * p;
            float listX = x + 4f;
            float listY = y + 17f;
            float listW = w - 8f;

            Render2D.scissor(ctx, listX - 2f, listY - 1f, listW + 4f, visibleListH + 2f, () -> {
                // Frosted Glass Popover Slab
                Render2D.shadow(ctx, listX, listY, listW, fullListH, 5f, 10f, 0x85000000);
                Render2D.rect(ctx, listX, listY, listW, fullListH, 5f, 0xF2121522);
                Render2D.outline(ctx, listX, listY, listW, fullListH, 5f, 0.8f, Theme.BORDER);

                float curY = listY + 2f;
                for (String m : modes) {
                    boolean isCurrent = m.equalsIgnoreCase(setting.get());
                    boolean isItemHover = interactive && Widgets.inside(mx, my, listX + 2f, curY, listW - 4f, 13f);

                    if (isCurrent) {
                        Render2D.rect(ctx, listX + 2f, curY, listW - 4f, 13f, 3.5f, Colors.withAlpha(Theme.accent(), 0.18f));
                        Render2D.rect(ctx, listX + 3.5f, curY + 2.5f, 2f, 8f, 1f, Theme.accent());
                        Fonts.SEMIBOLD.drawCentered(ctx, m, listX + 10f, curY + 6.5f, 5.6f, 0xFFFFFFFF);
                        Fonts.REGULAR.drawCentered(ctx, "✓", listX + listW - 8f, curY + 6.5f, 5.5f, Theme.accent());
                    } else {
                        if (isItemHover) {
                            Render2D.rect(ctx, listX + 2f, curY, listW - 4f, 13f, 3.5f, 0x14FFFFFF);
                        }
                        int itemColor = isItemHover ? Theme.TEXT : Theme.TEXT_DIM;
                        Fonts.REGULAR.drawCentered(ctx, m, listX + 10f, curY + 6.5f, 5.6f, itemColor);
                    }
                    curY += 14f;
                }
            });
        }
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0) {
            // Sound preview button
            if (isSound && Widgets.inside(mx, my, lastPlayX, lastPlayY, lastPlayW, lastPlayH)) {
                SoundPreview.playPreview(setting.get(), 0.85f);
                return true;
            }

            // Click mode selector box to toggle dropdown expansion
            if (Widgets.inside(mx, my, lastBx, y + 2f, lastBw, 12f)) {
                expanded = !expanded;
                return true;
            }

            // Click inside dropdown items
            if (expanded) {
                List<String> modes = setting.getModes();
                float listX = x + 4f;
                float listY = y + 17f;
                float listW = w - 8f;
                float curY = listY + 2f;

                for (String m : modes) {
                    if (Widgets.inside(mx, my, listX + 2f, curY, listW - 4f, 13f)) {
                        setting.set(m);
                        if (isSound) {
                            SoundPreview.playPreview(m, 0.85f);
                        }
                        expanded = false;
                        return true;
                    }
                    curY += 14f;
                }
                // Clicked outside dropdown
                expanded = false;
            }
        }
        return false;
    }
}
