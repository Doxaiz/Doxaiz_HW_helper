package net.doxaiz.hwhelper.module.misc;

import net.doxaiz.hwhelper.mixin.MinecraftClientAccessor;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

public final class FastExpModule extends Module implements TickListener {

    public final NumberSetting delay = add(new NumberSetting("Задержка (тики)", 0.0f, 0.0f, 4.0f, 1.0f));
    public final ModeSetting expSound = add(new ModeSetting("Звук пузырьков", "8-бит", "Опыт", "Поп", "Клик", "Выкл"));
    public final BooleanSetting autoThrow = add(new BooleanSetting("Авто-сброс при ПКМ", true));
    public final BooleanSetting autoPitch = add(new BooleanSetting("Наклон под ноги (AutoPitch)", true));
    public final BooleanSetting soundAlert = add(new BooleanSetting("Звуковой сигнал", false));

    private int tickCount = 0;

    public FastExpModule() {
        super("Быстрый опыт", "Быстрое выбрасывание пузырьков опыта при зажатии ПКМ", Category.UTILITIES);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.interactionManager == null) return;

        boolean mainExp = mc.player.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE);
        boolean offExp = mc.player.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE);

        if (mainExp || offExp) {
            int d = delay.get().intValue();
            if (mc instanceof MinecraftClientAccessor accessor) {
                accessor.setItemUseCooldown(0);
            }
            if (autoThrow.get() && mc.options.useKey.isPressed()) {
                if (autoPitch.get() && mc.player != null) {
                    mc.player.setPitch(90.0f);
                }
                tickCount++;
                if (tickCount > d) {
                    tickCount = 0;
                    net.minecraft.util.Hand hand = mainExp ? net.minecraft.util.Hand.MAIN_HAND : net.minecraft.util.Hand.OFF_HAND;
                    mc.interactionManager.interactItem(mc.player, hand);
                    if (soundAlert.get() && !expSound.is("Выкл") && mc.player.age % 2 == 0) {
                        SoundPreview.playPreview(expSound.get(), 0.5f);
                    }
                }
            } else {
                tickCount = 0;
            }
        }
    }
}