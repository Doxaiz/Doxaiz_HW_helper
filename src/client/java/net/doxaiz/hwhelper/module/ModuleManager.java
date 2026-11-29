package net.doxaiz.hwhelper.module;

import net.doxaiz.hwhelper.module.client.*;
import net.doxaiz.hwhelper.module.combat.*;
import net.doxaiz.hwhelper.module.holyworld.*;
import net.doxaiz.hwhelper.module.hud.*;
import net.doxaiz.hwhelper.module.misc.*;
import net.doxaiz.hwhelper.module.navigation.*;
import net.doxaiz.hwhelper.module.render.*;
import net.doxaiz.hwhelper.module.sounds.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();

    // HolyWorld (do not touch / keep intact)
    public static final AuctionPriceModule AUCTION_PRICE = register(new AuctionPriceModule());
    public static final SpawnerTooltipModule SPAWNER_TOOLTIP = register(new SpawnerTooltipModule());
    public static final CompassCooldownModule COMPASS_COOLDOWN = register(new CompassCooldownModule());
    public static final ZonePredictModule ZONE_PREDICT = register(new ZonePredictModule());
    public static final ViewModelModule VIEW_MODEL = register(new ViewModelModule());

    // Combat
    public static final DamageIndicatorModule DAMAGE_INDICATOR = register(new DamageIndicatorModule());
    public static final MaceVisualsModule MACE_VISUALS = register(new MaceVisualsModule());

    // Render
    public static final FullbrightModule FULLBRIGHT = register(new FullbrightModule());
    public static final CleanViewModule CLEAN_VIEW = register(new CleanViewModule());
    public static final HitColorModule HIT_COLOR = register(new HitColorModule());
    public static final AspectSizeModule ASPECT_SIZE = register(new AspectSizeModule());
    public static final CrosshairModule CROSSHAIR = register(new CrosshairModule());
    public static final JumpCirclesModule JUMP_CIRCLES = register(new JumpCirclesModule());
    public static final TrailModule TRAIL = register(new TrailModule());
    public static final BlockOverlayModule BLOCK_OVERLAY = register(new BlockOverlayModule());
    public static final CustomHotbarModule CUSTOM_HOTBAR = register(new CustomHotbarModule());
    public static final CustomScoreboardModule CUSTOM_SCOREBOARD = register(new CustomScoreboardModule());
    public static final CustomSkyModule CUSTOM_SKY = register(new CustomSkyModule());
    public static final FreeLookModule FREE_LOOK = register(new FreeLookModule());
    public static final ItemDurabilityOverlayModule ITEM_DURABILITY_OVERLAY = register(new ItemDurabilityOverlayModule());
    public static final ItemHighlightModule ITEM_HIGHLIGHT = register(new ItemHighlightModule());
    public static final ItemPhysicsModule ITEM_PHYSICS = register(new ItemPhysicsModule());
    public static final ItemUseProgressModule ITEM_USE_PROGRESS = register(new ItemUseProgressModule());
    public static final SwingAnimationModule SWING_ANIMATION = register(new SwingAnimationModule());
    public static final TntTimerModule TNT_TIMER = register(new TntTimerModule());
    public static final WorldAmbienceModule WORLD_AMBIENCE = register(new WorldAmbienceModule());

    // HUD
    public static final AppleSkinModule APPLE_SKIN = register(new AppleSkinModule());
    public static final HealthIndicatorModule HEALTH_INDICATOR = register(new HealthIndicatorModule());
    public static final PotionsHudModule POTIONS_HUD = register(new PotionsHudModule());
    public static final CooldownsHudModule COOLDOWNS_HUD = register(new CooldownsHudModule());
    public static final KeybindsHudModule KEYBINDS_HUD = register(new KeybindsHudModule());
    public static final InventoryHudModule INVENTORY_HUD = register(new InventoryHudModule());
    public static final ItemPickupLogModule ITEM_PICKUP_LOG = register(new ItemPickupLogModule());
    public static final MediaPlayerHudModule MEDIA_PLAYER_HUD = register(new MediaPlayerHudModule());
    public static final TabPingModule TAB_PING = register(new TabPingModule());

    // Sounds
    public static final ClientSoundsModule CLIENT_SOUNDS = register(new ClientSoundsModule());
    public static final HitSoundsModule HIT_SOUNDS = register(new HitSoundsModule());
    public static final KillSoundsModule KILL_SOUNDS = register(new KillSoundsModule());
    public static final TotemPopSoundModule TOTEM_POP_SOUND = register(new TotemPopSoundModule());

    // Navigation
    public static final WaypointsModule WAYPOINTS = register(new WaypointsModule());
    public static final DeathCoordsModule DEATH_COORDS = register(new DeathCoordsModule());

    // Utilities / Misc
    public static final AutoSprintModule AUTO_SPRINT = register(new AutoSprintModule());
    public static final BetterMinecraftModule BETTER_MINECRAFT = register(new BetterMinecraftModule());
    public static final FastExpModule FAST_EXP = register(new FastExpModule());
    public static final LockSlotModule LOCK_SLOT = register(new LockSlotModule());
    public static final ZoomModule ZOOM = register(new ZoomModule());
    public static final NameTagsModule NAME_TAGS = register(new NameTagsModule());

    // Client
    public static final HudModule HUD = register(new HudModule());
    public static final ClickGuiModule CLICK_GUI = register(new ClickGuiModule());
    public static final StreamerModeModule STREAMER_MODE = register(new StreamerModeModule());

    private ModuleManager() {
    }

    public static void init() {
    }

    public static <T extends Module> T register(T module) {
        MODULES.add(module);
        return module;
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Module> byCategory(Category category) {
        return MODULES.stream().filter(m -> m.getCategory() == category).toList();
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> clazz) {
        for (Module m : MODULES) {
            if (clazz.isInstance(m)) return (T) m;
        }
        return null;
    }

    public static Module byName(String name) {
        for (Module m : MODULES) {
            if (m.getName().equalsIgnoreCase(name)) return m;
        }
        return null;
    }
}
