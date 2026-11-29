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

public final class KillSoundsModule extends Module {

    public final ModeSetting sound = add(new ModeSetting("Звук убийства",
            "Final Pok", "Headshot Rust", "Neptune", "Abmiss", "Whii",
            "Critow", "Final Blink", "Молния", "Опыт", "Крит", "Trinket", "Bonk"));
    public final ModeSetting notification = add(new ModeSetting("Оповещение о фраге",
            "Apple Glass бейдж", "Чат с префиксом", "Компактный чат", "Выкл"));
    public final ModeSetting pitchMode = add(new ModeSetting("Режим тональности",
            "Повышать со стриком", "Фиксированный", "Случайный разброс"));
    public final NumberSetting volume = add(new NumberSetting("Громкость", 0.9f, 0.1f, 1.0f, 0.05f));
    public final NumberSetting pitch = add(new NumberSetting("Базовый тон (Pitch)", 1.0f, 0.5f, 1.8f, 0.05f));
    public final BooleanSetting chatAlert = add(new BooleanSetting("Дублировать в чат", false));

    private int killStreak = 0;
    private long lastKillTime = 0;

    public KillSoundsModule() {
        super("Звуки убийств", "Кастомные победные звуки при ликвидации противников с Apple Glass бейджами и стриками", Category.SOUNDS);
    }

    public void playKillSound(LivingEntity victim) {
        if (!isEnabled()) return;
        long now = System.currentTimeMillis();
        if (now - lastKillTime < 12000L) {
            killStreak++;
        } else {
            killStreak = 1;
        }
        lastKillTime = now;

        float p = pitch.get();
        String pMode = pitchMode.get();
        if (pMode.contains("стриком")) {
            p = Math.min(2.0f, p + (killStreak - 1) * 0.12f);
        } else if (pMode.contains("Случайный")) {
            p += (float) ((Math.random() - 0.5) * 0.15);
        }
        SoundPreview.play(sound.get(), volume.get(), p);

        MinecraftClient mc = MinecraftClient.getInstance();
        String victimName = victim != null ? victim.getName().getString() : "противник";
        String notifMode = notification.get();

        if (notifMode.contains("Apple Glass")) {
            String streakText = killStreak > 1 ? "  ✦ Серия x" + killStreak : "";
            Notifications.push("⚔ Убит: " + victimName + streakText, true);
        } else if (notifMode.contains("Чат с префиксом") || chatAlert.get()) {
            if (mc.player != null) {
                String msg = "§6⚔ §fУбит: §c" + victimName + (killStreak > 1 ? " §e(Серия x" + killStreak + "!)" : "");
                mc.player.sendMessage(Text.literal(msg), false);
            }
        } else if (notifMode.contains("Компактный")) {
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal("§c⚔ " + victimName + (killStreak > 1 ? " §e[x" + killStreak + "]" : "")), false);
            }
        }
    }

    public void playKillSound() {
        playKillSound(null);
    }
}
