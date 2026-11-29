package net.doxaiz.hwhelper.module.navigation;

import net.doxaiz.hwhelper.hud.Notifications;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;

public final class DeathCoordsModule extends Module implements TickListener {

    public final ModeSetting notification = add(new ModeSetting("Оповещение о гибели",
            "Apple Glass + Чат", "Только Apple Glass", "Интерактивный чат", "Выкл"));
    public final ModeSetting deathSoundPreset = add(new ModeSetting("Звук гибели",
            "Headshot Rust", "Final Blink", "Колокольчик", "Bonk", "Молния", "Выкл"));
    public final NumberSetting volume = add(new NumberSetting("Громкость звука", 0.9f, 0.1f, 1.0f, 0.05f));
    public final BooleanSetting copyToClipboard = add(new BooleanSetting("Копировать кликом", true));
    public final BooleanSetting autoWaypoint = add(new BooleanSetting("Ставить точку на GPS", true));
    public final BooleanSetting chatAlert = add(new BooleanSetting("Сообщение в чат", true));
    public final BooleanSetting deathSound = add(new BooleanSetting("Звук при смерти", true));
    public final BooleanSetting sendToTeam = add(new BooleanSetting("Отправка в чат команды", false));

    private boolean wasDead = false;
    private BlockPos lastDeathPos = null;

    public DeathCoordsModule() {
        super("Координаты смерти", "Сохраняет и выводит координаты смерти с Apple Glass бейджами и копированием в буфер", Category.NAVIGATION);
        enableByDefault();
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            wasDead = false;
            return;
        }

        boolean dead = mc.player.isDead() || mc.player.getHealth() <= 0.0f;
        if (dead && !wasDead) {
            recordDeath(mc.player.getBlockPos());
        }
        wasDead = dead;
    }

    public void recordDeath(BlockPos pos) {
        if (pos == null) return;
        this.lastDeathPos = pos;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !isEnabled()) return;

        String dim = "Мир";
        if (mc.world != null) {
            String path = mc.world.getRegistryKey().getValue().getPath();
            if (path.contains("nether")) dim = "Незер";
            else if (path.contains("end")) dim = "Энд";
            else dim = "Обычный мир";
        }

        String coordsStr = String.format(Locale.ROOT, "%d %d %d", pos.getX(), pos.getY(), pos.getZ());
        String notifMode = notification.get();

        if (notifMode.contains("Apple Glass")) {
            Notifications.push("☠ Точка смерти: " + coordsStr + " (" + dim + ")", true);
        }

        if (notifMode.contains("Чат") || chatAlert.get()) {
            MutableText text = Text.literal("§c[Смерть] §fКоординаты: §e" + coordsStr + " §7(" + dim + ") §a[Кликните для копирования]");
            if (copyToClipboard.get()) {
                text.styled(style -> style.withClickEvent(new ClickEvent.CopyToClipboard(coordsStr)));
            }
            mc.player.sendMessage(text, false);
        }

        if (deathSound.get() && !deathSoundPreset.is("Выкл")) {
            SoundPreview.play(deathSoundPreset.get(), volume.get(), 0.9f);
        }

        if (autoWaypoint.get()) {
            WaypointsModule.setDeathPos(pos);
        }

        if (sendToTeam.get() && mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendChatMessage("Моя смерть: " + coordsStr + " (" + dim + ")");
        }
    }

    public BlockPos getLastDeathPos() {
        return lastDeathPos;
    }
}