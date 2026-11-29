package net.doxaiz.hwhelper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudManager;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.*;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("doxaiz_hw_helper.json");

    private Config() {
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("theme", Theme.current().name());
            if (!Float.isNaN(net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelX)) {
                root.addProperty("guiX", net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelX);
            }
            if (!Float.isNaN(net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelY)) {
                root.addProperty("guiY", net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelY);
            }
            root.addProperty("guiW", net.doxaiz.hwhelper.gui.ClickGuiScreen.menuWidth);
            root.addProperty("guiH", net.doxaiz.hwhelper.gui.ClickGuiScreen.menuHeight);

            JsonObject modules = new JsonObject();
            for (Module module : ModuleManager.all()) {
                JsonObject m = new JsonObject();
                m.addProperty("enabled", module.isEnabled());
                m.addProperty("key", module.getKey());

                JsonObject settings = new JsonObject();
                for (Setting<?> setting : module.getSettings()) {
                    switch (setting) {
                        case BooleanSetting b -> settings.addProperty(b.getName(), b.get());
                        case NumberSetting n -> settings.addProperty(n.getName(), n.get());
                        case ModeSetting mode -> settings.addProperty(mode.getName(), mode.get());
                        case BindSetting bind -> settings.addProperty(bind.getName(), bind.get());
                        case ColorSetting color -> settings.addProperty(color.getName(), color.get());
                        default -> {}
                    }
                }
                m.add("settings", settings);
                modules.add(module.getName(), m);
            }
            root.add("modules", modules);

            JsonObject hud = new JsonObject();
            for (HudWidget w : HudManager.widgets()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("fx", w.getFx());
                obj.addProperty("fy", w.getFy());
                obj.addProperty("scale", w.getScale());
                hud.add(w.id, obj);
            }
            root.add("hud", hud);

            JsonArray waypointsArray = new JsonArray();
            for (net.doxaiz.hwhelper.module.navigation.WaypointsModule.Waypoint wp : net.doxaiz.hwhelper.module.navigation.WaypointsModule.getWaypoints()) {
                JsonObject wpObj = new JsonObject();
                wpObj.addProperty("name", wp.name());
                wpObj.addProperty("x", wp.pos().getX());
                wpObj.addProperty("y", wp.pos().getY());
                wpObj.addProperty("z", wp.pos().getZ());
                wpObj.addProperty("color", wp.color());
                waypointsArray.add(wpObj);
            }
            root.add("waypoints", waypointsArray);

            if (!Files.exists(FILE.getParent())) {
                Files.createDirectories(FILE.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (BufferedReader reader = Files.newBufferedReader(FILE)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("theme")) {
                try {
                    Theme.setInstant(Theme.Accent.valueOf(root.get("theme").getAsString()));
                } catch (Exception ignored) {
                }
            }
            if (root.has("guiX")) net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelX = root.get("guiX").getAsFloat();
            if (root.has("guiY")) net.doxaiz.hwhelper.gui.ClickGuiScreen.customPanelY = root.get("guiY").getAsFloat();
            if (root.has("guiW")) net.doxaiz.hwhelper.gui.ClickGuiScreen.menuWidth = Math.clamp(root.get("guiW").getAsFloat(), 460f, 800f);
            if (root.has("guiH")) net.doxaiz.hwhelper.gui.ClickGuiScreen.menuHeight = Math.clamp(root.get("guiH").getAsFloat(), 280f, 650f);

            if (root.has("modules")) {
                JsonObject modules = root.getAsJsonObject("modules");
                for (Module module : ModuleManager.all()) {
                    JsonObject m = null;
                    if (modules.has(module.getName())) {
                        m = modules.getAsJsonObject(module.getName());
                    } else {
                        for (String legacyName : getLegacyNames(module)) {
                            if (modules.has(legacyName)) {
                                m = modules.getAsJsonObject(legacyName);
                                break;
                            }
                        }
                    }
                    if (m == null) continue;
                    if (m.has("enabled")) module.setEnabled(m.get("enabled").getAsBoolean());
                    if (m.has("key")) module.setKey(m.get("key").getAsInt());

                    if (m.has("settings")) {
                        JsonObject settings = m.getAsJsonObject("settings");
                        for (Setting<?> setting : module.getSettings()) {
                            if (!settings.has(setting.getName())) continue;
                            JsonElement el = settings.get(setting.getName());
                            switch (setting) {
                                case BooleanSetting b -> b.set(el.getAsBoolean());
                                case NumberSetting n -> n.set(el.getAsFloat());
                                case ModeSetting mode -> mode.set(el.getAsString());
                                case BindSetting bind -> bind.set(el.getAsInt());
                                case ColorSetting color -> color.set(el.getAsInt());
                                default -> {}
                            }
                        }
                    }
                }
            }

            if (root.has("hud")) {
                JsonObject hud = root.getAsJsonObject("hud");
                for (HudWidget w : HudManager.widgets()) {
                    if (!hud.has(w.id)) continue;
                    JsonObject obj = hud.getAsJsonObject(w.id);
                    float fx = obj.has("fx") ? obj.get("fx").getAsFloat() : w.getFx();
                    float fy = obj.has("fy") ? obj.get("fy").getAsFloat() : w.getFy();
                    w.setPosition(fx, fy);
                    if (obj.has("scale")) w.setScale(obj.get("scale").getAsFloat());
                }
            }

            if (root.has("waypoints")) {
                net.doxaiz.hwhelper.module.navigation.WaypointsModule.clearWaypoints();
                JsonArray waypointsArray = root.getAsJsonArray("waypoints");
                for (JsonElement el : waypointsArray) {
                    if (el.isJsonObject()) {
                        JsonObject wpObj = el.getAsJsonObject();
                        String name = wpObj.has("name") ? wpObj.get("name").getAsString() : "Метка";
                        int x = wpObj.has("x") ? wpObj.get("x").getAsInt() : 0;
                        int y = wpObj.has("y") ? wpObj.get("y").getAsInt() : 64;
                        int z = wpObj.has("z") ? wpObj.get("z").getAsInt() : 0;
                        int color = wpObj.has("color") ? wpObj.get("color").getAsInt() : 0xFF00F0FF;
                        net.doxaiz.hwhelper.module.navigation.WaypointsModule.addWaypointSilently(name, new net.minecraft.util.math.BlockPos(x, y, z), color);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String[] getLegacyNames(Module module) {
        String simpleName = module.getClass().getSimpleName();
        return switch (simpleName) {
            case "DamageIndicatorModule" -> new String[]{"DamageIndicator", "Damage Indicator"};
            case "MaceVisualsModule" -> new String[]{"Mace Visuals", "MaceVisuals"};
            case "CustomHotbarModule" -> new String[]{"Custom Hotbar", "CustomHotbar"};
            case "CustomScoreboardModule" -> new String[]{"Scoreboard", "CustomScoreboard"};
            case "CustomSkyModule" -> new String[]{"Custom Sky", "Небо и Время", "CustomSky"};
            case "FreeLookModule" -> new String[]{"Perspective", "FreeLook"};
            case "ItemDurabilityOverlayModule" -> new String[]{"Item Durability", "ItemDurability"};
            case "ItemHighlightModule" -> new String[]{"Item Highlight", "ItemHighlight"};
            case "ItemPhysicsModule" -> new String[]{"Item Physics", "ItemPhysics"};
            case "ItemUseProgressModule" -> new String[]{"Item Use Progress", "ItemUseProgress"};
            case "CleanViewModule" -> new String[]{"CleanView", "Чистый обзор", "No Fire", "NoFire", "NoHurtCam", "No Hurt Cam", "No Fog", "NoFog"};
            case "TntTimerModule" -> new String[]{"TNT Timer", "TntTimer"};
            case "WorldAmbienceModule" -> new String[]{"World Ambience", "WorldAmbience"};
            case "WorldParticlesModule" -> new String[]{"World Particles", "Частицы в небе"};
            case "CooldownsHudModule" -> new String[]{"Cooldowns HUD", "CooldownsHud"};
            case "InventoryHudModule" -> new String[]{"Inventory HUD", "InventoryHud"};
            case "ItemPickupLogModule" -> new String[]{"Item Pickup Log", "ItemPickupLog"};
            case "KeybindsHudModule" -> new String[]{"Keybinds HUD", "KeybindsHud"};
            case "MediaPlayerHudModule" -> new String[]{"Media Player", "Media Player HUD", "MediaPlayer"};
            case "PotionsHudModule" -> new String[]{"Potions HUD", "PotionsHud"};
            case "TabPingModule" -> new String[]{"Пинг в Tab", "Tab Ping", "TabPing"};
            case "ClientSoundsModule" -> new String[]{"Client Sounds", "ClientSounds"};
            case "HitSoundsModule" -> new String[]{"Hit Sounds", "HitSounds"};
            case "KillSoundsModule" -> new String[]{"Kill Sounds", "KillSounds"};
            case "TotemPopSoundModule" -> new String[]{"Totem Pop Sounds", "Totem Pop Sound", "TotemPopSound"};
            case "DeathCoordsModule" -> new String[]{"Death Coords", "Death Coordinates", "DeathCoords"};
            case "WaypointsModule" -> new String[]{"Waypoints & GPS", "Waypoints & Beacons", "Waypoints"};
            case "AutoSprintModule" -> new String[]{"AutoSprint", "Auto Sprint"};
            case "FastExpModule" -> new String[]{"FastExp", "Fast Exp"};
            case "LockSlotModule" -> new String[]{"item.save", "Lock Slot", "LockSlot"};
            case "NameTagsModule" -> new String[]{"Name Tags", "NameTags"};
            case "StreamerModeModule" -> new String[]{"Streamer Mode & Name Protect", "Streamer Mode", "StreamerMode"};
            default -> new String[0];
        };
    }
}
