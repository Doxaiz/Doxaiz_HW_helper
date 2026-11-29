package net.doxaiz.hwhelper.module.sounds;

import net.doxaiz.hwhelper.hud.Notifications;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

public final class TotemPopSoundModule extends Module {

    public final ModeSetting sound = add(new ModeSetting("Звук сработки тотема",
            "Soup Pop", "Shape Totem", "Anime Totem", "Rimuru Totem", "Furry Totem",
            "Mita Totem", "Skull Totem", "SweetieFox Totem", "Gryaznaya Totem", "Final Blink", "Magic Pok", "Neptune", "8-бит", "Ванильный"));
    public final ModeSetting notification = add(new ModeSetting("Оповещение о попе",
            "Apple Glass бейдж", "Чат [Тотем -1]", "Компактный", "Выкл"));
    public final ModeSetting pitchMode = add(new ModeSetting("Режим тональности",
            "Повышать с каждым попом", "Фиксированный", "Случайный разброс"));
    public final NumberSetting volume = add(new NumberSetting("Громкость", 0.9f, 0.1f, 1.0f, 0.05f));
    public final NumberSetting pitch = add(new NumberSetting("Базовый тон (Pitch)", 1.0f, 0.5f, 1.8f, 0.05f));
    public final BooleanSetting chatAlert = add(new BooleanSetting("Дублировать в чат", false));

    private final Map<String, Integer> playerPops = new HashMap<>();
    private int totalPops = 0;
    private long lastPopTime = 0;

    public TotemPopSoundModule() {
        super("Звук тотема", "Кастомные звуки и Apple Glass уведомления при сбитии тотемов с подсчётом", Category.SOUNDS);
    }

    public void playPopSound(LivingEntity entity) {
        if (!isEnabled()) return;
        long now = System.currentTimeMillis();
        if (now - lastPopTime < 18000L) {
            totalPops++;
        } else {
            totalPops = 1;
            playerPops.clear();
        }
        lastPopTime = now;

        String name = entity != null ? entity.getName().getString() : "Противник";
        int pPop = playerPops.getOrDefault(name, 0) + 1;
        playerPops.put(name, pPop);

        float p = pitch.get();
        String pMode = pitchMode.get();
        if (pMode.contains("Повышать")) {
            p = Math.min(1.85f, p + (pPop - 1) * 0.1f);
        } else if (pMode.contains("Случайный")) {
            p += (float) ((Math.random() - 0.5) * 0.15);
        }
        SoundPreview.play(sound.get(), volume.get(), p);

        String nMode = notification.get();
        if (nMode.contains("Apple Glass")) {
            Notifications.push("🛡 " + name + " потратил тотем #" + pPop, true);
        } else if (nMode.contains("Чат") || chatAlert.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal("§6🛡 §fИгрок §c" + name + " §fпотратил тотем §e#" + pPop + "!"), false);
            }
        } else if (nMode.contains("Компактный")) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal("§c🛡 " + name + " §e[-" + pPop + "]"), false);
            }
        }
    }

    public void playPopSound() {
        playPopSound(null);
    }
}
