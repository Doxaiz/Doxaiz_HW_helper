package net.doxaiz.hwhelper.gui.component;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.gui.Widgets;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;

public class BooleanComponent extends SettingComponent {

    private final BooleanSetting setting;
    private final Anim toggleAnim = new Anim(14f);
    private final Anim hoverAnim = new Anim(14f);
    private float x, y, w;

    public BooleanComponent(BooleanSetting setting) {
        this.setting = setting;
        this.toggleAnim.snap(setting.get() ? 1f : 0f);
    }

    @Override
    public float height() {
        return 14f;
    }

    @Override
    public void render(DrawContext ctx, float x, float y, float w, float mx, float my, boolean interactive) {
        this.x = x;
        this.y = y;
        this.w = w;

        boolean over = interactive && Widgets.inside(mx, my, x, y, w, height());
        float hv = hoverAnim.to(over).get();
        float t = toggleAnim.to(setting.get()).get();

        Fonts.REGULAR.drawCentered(ctx, setting.getName(), x + 4f, y + 7f, 6.2f, Colors.lerp(Theme.TEXT_DIM, Theme.TEXT, hv));
        Widgets.toggle(ctx, x + w - Widgets.SWITCH_W - 4f, y + (height() - Widgets.SWITCH_H) / 2f, t, hv);
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && Widgets.inside(mx, my, x, y, w, height())) {
            setting.toggle();
            return true;
        }
        return false;
    }
}
