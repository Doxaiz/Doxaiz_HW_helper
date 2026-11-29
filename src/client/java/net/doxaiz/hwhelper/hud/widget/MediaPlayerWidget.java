package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.hud.MediaPlayerHudModule;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.gui.DrawContext;

public class MediaPlayerWidget extends HudWidget {

    public MediaPlayerWidget() {
        super("mediaplayer", "Медиаплеер", 0.5f, 0.08f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.MEDIA_PLAYER_HUD != null && ModuleManager.MEDIA_PLAYER_HUD.isEnabled();
    }

    @Override
    public void setVisible(boolean visible) {
        if (ModuleManager.MEDIA_PLAYER_HUD != null) {
            ModuleManager.MEDIA_PLAYER_HUD.setEnabled(visible);
        }
    }

    @Override
    protected void layout(boolean editing) {
        MediaPlayerHudModule module = ModuleManager.MEDIA_PLAYER_HUD;
        String st = module != null ? module.style.get() : "Apple Dynamic Island";
        this.w = "Компактный".equals(st) ? 122f : 152f;
        this.h = 32f;
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        MediaPlayerHudModule module = ModuleManager.MEDIA_PLAYER_HUD;
        if (module == null) return;

        String st = module.style.get();
        int activeColor = Theme.accent();

        if ("Минимализм".equals(st)) {
            Render2D.rect(ctx, x, y, w, h, 4f, 0xCC141419);
            Render2D.outline(ctx, x, y, w, h, 4f, 1f, 0x30FFFFFF);
        } else if ("Apple Dynamic Island".equals(st)) {
            Render2D.shadow(ctx, x, y, w, h, 8f, 10f, 0x55000000);
            Render2D.rect(ctx, x, y, w, h, 8f, 0xF5000000);
            Render2D.outline(ctx, x, y, w, h, 8f, 0.8f, 0x28FFFFFF);
        } else {
            // Стеклянная капсула (Glass) / Компактный
            HudDraw.glass(ctx, x, y, w, h, 7f);
        }

        // Playback icon badge
        float iconSize = 16f;
        float iconX = x + 6f;
        float iconY = y + 4.5f;
        Render2D.rect(ctx, iconX, iconY, iconSize, iconSize, 4f, 0x22FFFFFF);
        Render2D.outline(ctx, iconX, iconY, iconSize, iconSize, 4f, 0.6f, 0x20FFFFFF);
        if (module.isPlaying()) {
            net.doxaiz.hwhelper.render.icon.Icons.PLAY.draw(ctx, iconX + 3.5f, iconY + 3.5f, 9f, activeColor);
        } else {
            Render2D.rect(ctx, iconX + 4.5f, iconY + 4.5f, 2.2f, 7.0f, 1.0f, activeColor);
            Render2D.rect(ctx, iconX + 9.3f, iconY + 4.5f, 2.2f, 7.0f, 1.0f, activeColor);
        }

        // Track title and artist
        String track = module.getCurrentTrack();
        String artist = module.getCurrentArtist();
        if (editing && (track == null || track.isEmpty())) {
            track = "Doxaiz - Ambient Beats";
            artist = "Svintus Lo-Fi";
        }

        boolean showEq = module.showEqualizer.get();
        float textX = iconX + iconSize + 6f;
        float maxTextW = showEq ? w - 48f : w - 30f;
        Fonts.SEMIBOLD.draw(ctx, Fonts.SEMIBOLD.trim(track, 6.2f, maxTextW), textX, y + 5f, 6.2f, Theme.TEXT);
        Fonts.REGULAR.draw(ctx, Fonts.REGULAR.trim(artist, 5.2f, maxTextW), textX, y + 14.5f, 5.2f, Theme.TEXT_MUTE);

        // Equalizer spectrum
        if (showEq) {
            float eqX = x + w - 19f;
            float eqY = y + 8f;
            long t = System.currentTimeMillis();
            boolean playing = module.isPlaying();

            for (int b = 0; b < 4; b++) {
                float barH;
                if (playing) {
                    float wave = (float) (0.30 + 0.70 * Math.sin(t * 0.007 + b * 1.5));
                    barH = Math.max(2.0f, 9.5f * wave);
                } else {
                    barH = 2.0f; // Calm, resting state when not playing
                }
                Render2D.rect(ctx, eqX + b * 3.5f, eqY + (9.5f - barH), 2.0f, barH, 1.0f, activeColor);
            }
        }

        // Track progress bar ALWAYS present at bottom
        float barX = x + 6f;
        float barY = y + h - 5.5f;
        float barW = w - 12f;
        float barH = 2.0f;

        float prog = module.isPlaying() ? (float) ((System.currentTimeMillis() / 70L) % 300L) / 300.0f : 0.45f;
        Render2D.rect(ctx, barX, barY, barW, barH, 1.0f, 0x25FFFFFF);
        Render2D.rect(ctx, barX, barY, barW * prog, barH, 1.0f, activeColor);
    }
}
