package net.doxaiz.hwhelper.module.render;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.awt.Color;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public final class HitColorModule extends Module {

    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета",
            "Акцент темы", "Свой цвет", "Неоновый красный", "Кибер фиолетовый", "Золотой", "Радуга"));
    public final ColorSetting color = add(new ColorSetting("Цвет вспышки", 0xFFFF2255));
    public final ModeSetting flashStyle = add(new ModeSetting("Стиль вспышки",
            "Мягкий градиент", "Статичный"));
    public final NumberSetting intensity = add(new NumberSetting("Интенсивность (%)", 85.0f, 10.0f, 100.0f, 5.0f));
    public final ModeSetting targetFilter = add(new ModeSetting("Цели",
            "Все сущности", "Только игроки", "Только мобы"));

    private static final Map<LivingEntityRenderState, Integer> RENDER_TINTS = Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Integer, Long> clientHitTimes = new java.util.concurrent.ConcurrentHashMap<>();

    public HitColorModule() {
        super("Цвет удара", "Смена цвета и вспышка противника при получении урона вместо стандартного красного", Category.COMBAT);
    }

    public boolean shouldTint(LivingEntity entity) {
        if (!isEnabled() || entity == null) return false;
        long now = System.currentTimeMillis();
        Long lastHit = clientHitTimes.get(entity.getId());
        boolean clientHurt = (lastHit != null && now - lastHit < 420L);
        if (entity.hurtTime <= 0 && !clientHurt) return false;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity == mc.player) return false;

        String tf = targetFilter.get();
        if ("Только игроки".equals(tf)) {
            return entity instanceof PlayerEntity;
        } else if ("Только мобы".equals(tf)) {
            return !(entity instanceof PlayerEntity);
        }
        return true;
    }

    public void captureTint(LivingEntityRenderState state, LivingEntity entity) {
        if (!isEnabled()) {
            RENDER_TINTS.remove(state);
            return;
        }
        if (shouldTint(entity)) {
            RENDER_TINTS.put(state, getEffectiveTint(entity));
        } else {
            RENDER_TINTS.remove(state);
        }
    }

    public Integer tintFor(LivingEntityRenderState state) {
        return isEnabled() ? RENDER_TINTS.get(state) : null;
    }

    public int getEffectiveTint() {
        return getEffectiveTint(null);
    }

    public int getEffectiveTint(LivingEntity entity) {
        int baseRgb;
        String cm = colorMode.get();
        if ("Акцент темы".equals(cm)) {
            baseRgb = Theme.accent() & 0x00FFFFFF;
        } else if ("Неоновый красный".equals(cm)) {
            baseRgb = 0x00FF2255;
        } else if ("Кибер фиолетовый".equals(cm)) {
            baseRgb = 0x00B336FF;
        } else if ("Золотой".equals(cm)) {
            baseRgb = 0x00FFCC00;
        } else if ("Радуга".equals(cm)) {
            float hue = ((System.currentTimeMillis() % 3600L) / 3600.0f);
            baseRgb = Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0x00FFFFFF;
        } else {
            baseRgb = color.getEffectiveColor() & 0x00FFFFFF;
        }

        float factor = (intensity.get() / 100.0f);
        if ("Мягкий градиент".equals(flashStyle.get()) && entity != null) {
            long now = System.currentTimeMillis();
            Long lastHit = clientHitTimes.get(entity.getId());
            float hurtFactor;
            if (entity.hurtTime > 0) {
                hurtFactor = Math.clamp(entity.hurtTime / 10.0f, 0.25f, 1.0f);
            } else if (lastHit != null && now - lastHit < 420L) {
                hurtFactor = Math.clamp(1.0f - (float)(now - lastHit) / 420.0f, 0.25f, 1.0f);
            } else {
                hurtFactor = 1.0f;
            }
            factor *= hurtFactor;
        }
        factor = Math.clamp(factor, 0.0f, 1.0f);

        int targetR = (baseRgb >> 16) & 0xFF;
        int targetG = (baseRgb >> 8) & 0xFF;
        int targetB = baseRgb & 0xFF;

        int r = Math.clamp((int) (255 * (1.0f - factor) + targetR * factor), 0, 255);
        int g = Math.clamp((int) (255 * (1.0f - factor) + targetG * factor), 0, 255);
        int b = Math.clamp((int) (255 * (1.0f - factor) + targetB * factor), 0, 255);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public void onEntityHit(LivingEntity entity) {
        if (entity != null) {
            long now = System.currentTimeMillis();
            if (clientHitTimes.size() > 64) {
                clientHitTimes.entrySet().removeIf(e -> now - e.getValue() > 1000L);
            }
            clientHitTimes.put(entity.getId(), now);
        }
    }

    @Override
    public void onDisable() {
        RENDER_TINTS.clear();
        clientHitTimes.clear();
    }
}
