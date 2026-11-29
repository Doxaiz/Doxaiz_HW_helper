package net.doxaiz.hwhelper.gui.component;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.gui.Widgets;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;

import java.util.Locale;

public class SliderComponent extends SettingComponent {

    private final NumberSetting setting;
    private final Anim hoverAnim = new Anim(14f);
    private boolean dragging;
    private float x, y, w;

    public SliderComponent(NumberSetting setting) {
        this.setting = setting;
    }

    @Override
    public float height() {
        return 18f;
    }

    @Override
    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;

        boolean over = interactive && Widgets.inside(mx, my, x, y, w, height());
        float hv = hoverAnim.to(over || dragging).get();

        if (dragging) {
            updateValue(mx);
        }

        Fonts.REGULAR.drawCentered(ctx, setting.getName(), x + 4f, y + 5f, 6.0f, Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, hv));

        String valStr = (setting.getStep() >= 1.0) ? String.valueOf(setting.getInt()) : String.format(Locale.US, "%.2f", setting.get());
        float valW = Fonts.REGULAR.width(valStr, 5.4f);
        float pillW = valW + 7f;
        float pillX = x + w - pillW - 4f;

        // Apple Translucent Value Pill
        Render2D.rect(ctx, pillX, y + 0.5f, pillW, 9f, 3f, 0x18FFFFFF);
        Render2D.outline(ctx, pillX, y + 0.5f, pillW, 9f, 3f, 0.6f, 0x12FFFFFF);
        Fonts.REGULAR.drawCentered(ctx, valStr, pillX + (pillW - valW) / 2f, y + 5f, 5.4f, Theme.TEXT);

        float barY = y + 12f;
        float barH = 3.5f;
        float barW = w - 8f;
        float barX = x + 4f;

        // Apple Neutral Capsule Track
        Render2D.rect(ctx, barX, barY, barW, barH, 1.75f, Theme.TRACK);

        float pct = (float) ((setting.get() - setting.getMin()) / (setting.getMax() - setting.getMin()));
        pct = Math.clamp(pct, 0f, 1f);

        if (pct > 0.001f) {
            float fillW = barW * pct;
            Render2D.rect(ctx, barX, barY, fillW, barH, 1.75f, Theme.accent());
            Render2D.shadow(ctx, barX, barY, fillW, barH, 1.75f, 5f, Theme.accent(0.28f));
        }

        // Apple Tactile White Thumb
        float kx = barX + barW * pct;
        Render2D.shadow(ctx, kx - 4f, barY + barH / 2f - 4f, 8f, 8f, 4f, 3f, 0x45000000);
        Render2D.circle(ctx, kx, barY + barH / 2f, 4.0f, 0xFFFFFFFF);
    }

    private void updateValue(float mx) {
        float barW = w - 8f;
        float barX = x + 4f;
        float pct = Math.clamp((mx - barX) / barW, 0f, 1f);
        double prev = setting.get();
        double val = setting.getMin() + pct * (setting.getMax() - setting.getMin());
        setting.set(val);
        if (Math.abs(setting.get() - prev) > 0.0001) {
            if (net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS != null) {
                net.doxaiz.hwhelper.module.ModuleManager.CLIENT_SOUNDS.playSliderStep();
            }
        }
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && Widgets.inside(mx, my, x, y, w, height())) {
            dragging = true;
            updateValue(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(float mx, float my, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return false;
    }
}
