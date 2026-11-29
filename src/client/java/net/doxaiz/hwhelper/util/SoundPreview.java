package net.doxaiz.hwhelper.util;

import net.doxaiz.hwhelper.HwHelperClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public final class SoundPreview {

    public static float previewVolume = 0.85f;

    private SoundPreview() {
    }

    public static boolean isSoundSetting(String settingName) {
        if (settingName == null) return false;
        String s = settingName.toLowerCase();
        return s.contains("звук") || s.contains("sound") || s.contains("аудио");
    }

    public static SoundEvent resolveSound(String name) {
        if (name == null || name.equalsIgnoreCase("Выкл") || name.equalsIgnoreCase("None") || name.equalsIgnoreCase("Без звука")) return null;
        String modId = HwHelperClient.MOD_ID;
        return switch (name) {
            case "Колокольчик", "Bell" -> SoundEvent.of(Identifier.of(modId, "soup.bell"));
            case "Bonk" -> SoundEvent.of(Identifier.of(modId, "soup.bonk"));
            case "8-бит", "8bit" -> SoundEvent.of(Identifier.of(modId, "soup.8bit"));
            case "Пузырь", "Bubble" -> SoundEvent.of(Identifier.of(modId, "soup.bubble"));
            case "AimBooster", "Hit Tick" -> SoundEvent.of(Identifier.of(modId, "soup.aimbooster_hit"));
            case "Стекло", "Glass" -> SoundEvent.of(Identifier.of(modId, "soup.glass"));
            case "Magic Pok" -> SoundEvent.of(Identifier.of(modId, "soup.magic_pok"));
            case "Барабан", "Drum" -> SoundEvent.of(Identifier.of(modId, "soup.drum_bass"));
            case "Пластиковый мяч", "Plastic Ball" -> SoundEvent.of(Identifier.of(modId, "soup.plastic_ball"));
            case "Squish" -> SoundEvent.of(Identifier.of(modId, "soup.squish"));
            case "Trinket" -> SoundEvent.of(Identifier.of(modId, "soup.trinket_hit"));
            case "Кирпич", "Brick" -> SoundEvent.of(Identifier.of(modId, "soup.brick"));
            case "Клик", "Click" -> SoundEvent.of(Identifier.of(modId, "soup.click"));
            case "Blip" -> SoundEvent.of(Identifier.of(modId, "soup.blip"));
            case "Поп", "Soup Pop", "Pop" -> SoundEvent.of(Identifier.of(modId, "soup.pop"));
            case "Final Pok" -> SoundEvent.of(Identifier.of(modId, "soup.final_pok"));
            case "Headshot Rust" -> SoundEvent.of(Identifier.of(modId, "soup.rust_headshot"));
            case "Neptune" -> SoundEvent.of(Identifier.of(modId, "soup.neptune"));
            case "Abmiss" -> SoundEvent.of(Identifier.of(modId, "soup.abmiss"));
            case "Whii" -> SoundEvent.of(Identifier.of(modId, "soup.whii"));
            case "Critow" -> SoundEvent.of(Identifier.of(modId, "soup.critow"));
            case "Final Blink" -> SoundEvent.of(Identifier.of(modId, "soup.final_blink"));
            case "Soup On" -> SoundEvent.of(Identifier.of(modId, "soup.on"));
            case "Soup Off" -> SoundEvent.of(Identifier.of(modId, "soup.off"));
            case "GUI Open" -> SoundEvent.of(Identifier.of(modId, "soup.gui_open"));
            case "GUI Close" -> SoundEvent.of(Identifier.of(modId, "soup.gui_close"));
            case "Slider Step" -> SoundEvent.of(Identifier.of(modId, "soup.slider_step"));
            case "Adaptive GUI" -> SoundEvent.of(Identifier.of(modId, "adaptive.clickgui"));
            case "Adaptive Enable" -> SoundEvent.of(Identifier.of(modId, "adaptive.module_enable"));
            case "Adaptive Disable" -> SoundEvent.of(Identifier.of(modId, "adaptive.module_disable"));
            case "Shape Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.shape"));
            case "Anime Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.anime"));
            case "Rimuru Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.rimuru"));
            case "Furry Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.furry"));
            case "Mita Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.mita"));
            case "Omni Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.omni"));
            case "Skull Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.skull"));
            case "SweetieFox Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.sweetiefox"));
            case "Gryaznaya Totem" -> SoundEvent.of(Identifier.of(modId, "shape.totem.gryaznaya"));
            case "Metallic" -> SoundEvent.of(Identifier.of(modId, "shape.hitsound.metallic"));
            case "Rust" -> SoundEvent.of(Identifier.of(modId, "shape.hitsound.rust"));
            case "Crime" -> SoundEvent.of(Identifier.of(modId, "shape.hitsound.crime"));
            case "Moan" -> SoundEvent.of(Identifier.of(modId, "shape.hitsound.moan" + (1 + (int)(Math.random() * 4))));
            case "Молния" -> SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER;
            case "Опыт", "Сфера опыта" -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case "Крит" -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
            case "Ванильный" -> SoundEvents.ITEM_TOTEM_USE;
            default -> null;
        };
    }

    public static void play(String soundName, float volume, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSoundManager() == null) return;
        SoundEvent event = resolveSound(soundName);
        if (event != null) {
            mc.getSoundManager().play(PositionedSoundInstance.ambient(event, pitch, Math.max(0.01f, Math.min(1.0f, volume))));
        }
    }

    public static void playPreview(String soundName, float volume) {
        play(soundName, volume * previewVolume, 1.0f);
    }
}
