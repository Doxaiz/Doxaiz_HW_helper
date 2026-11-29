package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

public final class WorldAmbienceModule extends Module implements TickListener {

    public final ModeSetting timeMode = add(new ModeSetting("Время суток",
            "Ванильное", "День", "Закат", "Ночь", "Полночь", "Кастомное"));
    public final NumberSetting customTime = add(new NumberSetting("Время (тики)", 6000.0f, 0.0f, 24000.0f, 500.0f));
    public final ModeSetting weather = add(new ModeSetting("Погода",
            "Ванильная", "Ясно", "Дождь", "Гроза"));

    public final ModeSetting fogMode = add(new ModeSetting("Режим тумана",
            "Без тумана", "Кастомный", "Неоновая дымка", "Ванильный"));
    public final NumberSetting fogDistance = add(new NumberSetting("Дистанция тумана", 45.0f, 5.0f, 200.0f, 5.0f));
    public final ModeSetting fogColorMode = add(new ModeSetting("Цвет тумана", "Акцент темы", "Свой цвет", "Радуга"));
    public final ColorSetting fogColor = add(new ColorSetting("Свой цвет тумана", 0xFF6C5CE7));

    public WorldAmbienceModule() {
        super("Атмосфера мира", "Кастомизация атмосферы мира: время суток, погода, цвет и туман", Category.RENDER);
    }

    public int getEffectiveFogColor() {
        String cm = fogColorMode.get();
        if ("Акцент темы".equals(cm)) return Theme.accent();
        if ("Радуга".equals(cm)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        }
        return fogColor.getEffectiveColor();
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        String tm = timeMode.get();
        if (!"Ванильное".equals(tm)) {
            long t = switch (tm) {
                case "День" -> 1000L;
                case "Закат" -> 12000L;
                case "Ночь" -> 13000L;
                case "Полночь" -> 18000L;
                case "Кастомное" -> customTime.get().longValue();
                default -> -1L;
            };
            if (t >= 0) {
                mc.world.setTime(mc.world.getTime(), t, false);
            }
        }

        String w = weather.get();
        if ("Ясно".equals(w)) {
            mc.world.setRainGradient(0.0f);
            mc.world.setThunderGradient(0.0f);
        } else if ("Дождь".equals(w)) {
            mc.world.setRainGradient(1.0f);
            mc.world.setThunderGradient(0.0f);
        } else if ("Гроза".equals(w)) {
            mc.world.setRainGradient(1.0f);
            mc.world.setThunderGradient(1.0f);
        }
    }
}
