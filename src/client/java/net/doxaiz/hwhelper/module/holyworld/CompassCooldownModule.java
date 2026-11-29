package net.doxaiz.hwhelper.module.holyworld;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CompassCooldownModule extends Module {

    public final net.doxaiz.hwhelper.module.setting.ModeSetting alertMode = addSetting(
            new net.doxaiz.hwhelper.module.setting.ModeSetting("Оповещение о готовности",
                    "Apple Glass + Звук", "Только Apple Glass", "Только звук", "Выкл"));
    public final net.doxaiz.hwhelper.module.setting.ModeSetting readySound = addSetting(
            new net.doxaiz.hwhelper.module.setting.ModeSetting("Звук готовности",
                    "Колокольчик", "Bonk", "8-бит", "AimBooster", "Поп", "Выкл"));
    private final BooleanSetting greenHighlight = addSetting(new BooleanSetting("Зеленый фон готовности", true));
    private static final Pattern DELAY_PATTERN = Pattern.compile("(?i)(?:\"?delay\"?)\\s*:\\s*([0-9]{12,})[lL]?");

    public CompassCooldownModule() {
        super("КД компаса", "[Аукцион HolyWorld] Отображает время перезарядки компаса радара регионов на аукционе и подсвечивает готовый компас зеленым фоном.", Category.HOLYWORLD, true);
    }

    public boolean isGreenHighlightEnabled() {
        return isEnabled() && greenHighlight.get();
    }

    public record CooldownResult(boolean relevant, boolean active, long remainingMs) {
    }

    public static final CooldownResult EMPTY_RESULT = new CooldownResult(false, false, 0);

    public static CooldownResult checkCooldown(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isOf(net.minecraft.item.Items.COMPASS)) {
            return EMPTY_RESULT;
        }
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) return EMPTY_RESULT;
        NbtCompound nbt = custom.copyNbt();
        String str = nbt.toString();
        boolean isRadar = str.toLowerCase(Locale.ROOT).contains("region-radar") || str.toLowerCase(Locale.ROOT).contains("regionradar");
        Matcher m = DELAY_PATTERN.matcher(str);
        long now = System.currentTimeMillis();
        long end = Long.MAX_VALUE;
        boolean foundDelay = false;
        while (m.find()) {
            foundDelay = true;
            try {
                long d = Long.parseLong(m.group(1));
                if (d > now && d < end) end = d;
            } catch (Exception ignored) {
            }
        }

        if (!isRadar && !foundDelay) return EMPTY_RESULT;
        if (end != Long.MAX_VALUE && end > now) {
            return new CooldownResult(true, true, end - now);
        }
        return new CooldownResult(true, false, 0);
    }

    public static Text formatCooldownText(CooldownResult res) {
        if (!res.relevant) return null;
        if (res.active) {
            String time = formatRemaining(res.remainingMs);
            return Text.literal(" [КД: " + time + "]").fillStyle(Style.EMPTY.withColor(0xFFFF55));
        } else {
            return Text.literal(" [КД нет]").fillStyle(Style.EMPTY.withColor(0x55FF55));
        }
    }

    public static String formatRemaining(long ms) {
        long s = Math.max(1L, (ms + 999L) / 1000L);
        long d = s / 86400L;
        long h = (s % 86400L) / 3600L;
        long m = (s % 3600L) / 60L;
        long sec = s % 60L;
        if (d > 0) return String.format(Locale.ROOT, "%dд %02dч %02dм", d, h, m);
        if (h > 0) return String.format(Locale.ROOT, "%02dч %02dм %02dс", h, m, sec);
        if (m > 0) return String.format(Locale.ROOT, "%02dм %02dс", m, sec);
        return sec + "с";
    }
}
