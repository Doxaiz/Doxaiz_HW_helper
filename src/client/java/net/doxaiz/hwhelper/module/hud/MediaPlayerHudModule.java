package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;

public final class MediaPlayerHudModule extends Module implements TickListener {

    public final ModeSetting style = add(new ModeSetting("Стиль плеера",
            "Apple Dynamic Island", "Стеклянная капсула (Glass)", "Компактный", "Минимализм"));
    public final BooleanSetting showEqualizer = add(new BooleanSetting("Анимированный эквалайзер", true));

    private String currentTrack = "Doxaiz - Ambient Beats";
    private String currentArtist = "Svintus Lo-Fi";
    private boolean playing = true;

    public MediaPlayerHudModule() {
        super("Медиаплеер", "Отображение текущего играющего трека (Apple Music, Яндекс.Музыка, Spotify, VK)", Category.HUD);
    }

    @Override
    public void onEnable() {
        setTrack("Doxaiz - Ambient Beats", "Svintus Lo-Fi");
        this.playing = true;
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
    }

    public void setTrack(String track, String artist) {
        if (track != null) this.currentTrack = track;
        if (artist != null) this.currentArtist = artist;
    }

    public String getCurrentTrack() {
        return currentTrack;
    }

    public String getCurrentArtist() {
        return currentArtist;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
    }
}
