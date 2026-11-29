package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.CustomScoreboardModule;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.gui.DrawContext;

public class ScoreboardWidget extends HudWidget {

    public ScoreboardWidget() {
        super("scoreboard", "Скорборд", 1.0f, 0.5f);
    }

    @Override
    public boolean isVisible() {
        CustomScoreboardModule sm = ModuleManager.get(CustomScoreboardModule.class);
        return sm != null && sm.isEnabled() && !sm.hide.get();
    }

    @Override
    public void setVisible(boolean visible) {
        CustomScoreboardModule sm = ModuleManager.get(CustomScoreboardModule.class);
        if (sm != null) {
            sm.setEnabled(visible);
        }
    }

    @Override
    protected void layout(boolean editing) {
        w = 110f;
        h = 130f;
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        if (!editing) return;
        HudDraw.glass(ctx, x, y, w, h, 6f);
        Fonts.SEMIBOLD.drawCenteredXY(ctx, "Скорборд", x + w / 2f, y + 18f, 5.5f, 0xFFFFFFFF);
        Fonts.REGULAR.drawCenteredXY(ctx, "Перетащите для позиции", x + w / 2f, y + 36f, 4.2f, 0x80FFFFFF);
        Fonts.REGULAR.drawCenteredXY(ctx, "Колёсико мыши: масштаб", x + w / 2f, y + 48f, 4.0f, 0x60FFFFFF);
    }
}
