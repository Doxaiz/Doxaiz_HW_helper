package net.doxaiz.hwhelper;

import com.mojang.blaze3d.systems.RenderSystem;
import net.doxaiz.hwhelper.gui.ClickGuiScreen;
import net.doxaiz.hwhelper.hud.HudManager;
import net.doxaiz.hwhelper.hud.widget.TargetHudWidget;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.ZonePredictModule;
import net.doxaiz.hwhelper.module.render.JumpCirclesModule;
import net.doxaiz.hwhelper.module.render.TrailModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HwHelperClient implements ClientModInitializer {

    public static final String MOD_ID = "doxaiz_hw_helper";
    public static final Logger LOGGER = LoggerFactory.getLogger("DoxaizHWHelper");

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
    private static final Set<Integer> HELD_KEYS = new HashSet<>();
    private static KeyBinding clickGuiKey;
    public static KeyBinding waypointMenuKey;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing Doxaiz HW Helper 1.21.11...");

        ModuleManager.init();
        HudManager.register();
        Config.load();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());

        clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.doxaiz_hw_helper.clickgui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        waypointMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.doxaiz_hw_helper.waypoints", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (clickGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            while (waypointMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new net.doxaiz.hwhelper.gui.WaypointScreen());
                }
            }
            handleModuleBinds(client);
            handleWorldTick(client);
        });

        WorldRenderEvents.BEFORE_ENTITIES.register(context -> {
            net.doxaiz.hwhelper.module.render.CustomSkyModule customSky = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomSkyModule.class);
            if (customSky != null && customSky.isEnabled()) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player == null || client.world == null) return;
                Camera camera = client.gameRenderer.getCamera();
                MatrixStack matrices = context.matrices();
                VertexConsumerProvider consumers = context.consumers();
                if (matrices != null && consumers instanceof VertexConsumerProvider.Immediate immediate) {
                    try {
                        customSky.onRender3D(matrices, immediate, camera, client.getRenderTickCounter());
                        immediate.draw();
                    } catch (Throwable t) {
                        LOGGER.error("Error rendering CustomSkyModule", t);
                    }
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(this::renderWorldEvents);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof LivingEntity living) {
                TargetHudWidget.setAttackTarget(living);
            }
            return ActionResult.PASS;
        });

        LOGGER.info("Doxaiz HW Helper initialized successfully!");
    }

    private static void handleModuleBinds(MinecraftClient client) {
        for (Module module : ModuleManager.all()) {
            if (module instanceof net.doxaiz.hwhelper.module.misc.ZoomModule || module instanceof net.doxaiz.hwhelper.module.render.FreeLookModule) {
                // Zoom and FreeLook are hold-to-activate via key bind, do not toggle module enabled state
                continue;
            }
            if (module instanceof net.doxaiz.hwhelper.module.navigation.WaypointsModule) {
                int key = module.getKey();
                if (key != GLFW.GLFW_KEY_UNKNOWN) {
                    boolean down = InputUtil.isKeyPressed(client.getWindow(), key);
                    if (down && HELD_KEYS.add(key)) {
                        if (client.currentScreen == null) {
                            client.setScreen(new net.doxaiz.hwhelper.gui.WaypointScreen());
                        }
                    } else if (!down) {
                        HELD_KEYS.remove(key);
                    }
                }
                continue;
            }
            int key = module.getKey();
            if (key == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = InputUtil.isKeyPressed(client.getWindow(), key);
            if (down && HELD_KEYS.add(key)) {
                if (client.currentScreen == null) {
                    module.toggle();
                }
            } else if (!down) {
                HELD_KEYS.remove(key);
            }
        }
    }

    private static void handleWorldTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        // Tick modules
        for (Module m : ModuleManager.all()) {
            if (m.isEnabled()) m.onTick();
        }

        // Update Zoom active state
        if (ModuleManager.ZOOM.isEnabled()) {
            int zoomKey = ModuleManager.ZOOM.getKey();
            boolean zoomHeld = client.currentScreen == null && (zoomKey != GLFW.GLFW_KEY_UNKNOWN) && InputUtil.isKeyPressed(client.getWindow(), zoomKey);
            ModuleManager.ZOOM.setActive(zoomHeld);
        } else {
            ModuleManager.ZOOM.setActive(false);
        }

        // Update FreeLook active state
        net.doxaiz.hwhelper.module.render.FreeLookModule freeLook = ModuleManager.get(net.doxaiz.hwhelper.module.render.FreeLookModule.class);
        if (freeLook != null && freeLook.isEnabled()) {
            int flKey = freeLook.getKey();
            boolean flHeld = client.currentScreen == null && (flKey != GLFW.GLFW_KEY_UNKNOWN) && InputUtil.isKeyPressed(client.getWindow(), flKey);
            freeLook.updateActiveState(flHeld);
        } else if (freeLook != null) {
            freeLook.updateActiveState(false);
        }
    }

    private void renderWorldEvents(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d camPos = camera.getCameraPos();
        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        VertexConsumerProvider.Immediate immediate = consumers instanceof VertexConsumerProvider.Immediate imm ? imm : null;
        RenderTickCounter tickCounter = client.getRenderTickCounter();
        float tickDelta = tickCounter.getTickProgress(false);

        // 1. Render 3D Listeners
        if (immediate != null) {
            for (Module m : ModuleManager.all()) {
                if (m instanceof net.doxaiz.hwhelper.module.render.CustomSkyModule) continue;
                if (m.isEnabled() && m instanceof net.doxaiz.hwhelper.module.Render3DListener r3d) {
                    try {
                        r3d.onRender3D(matrices, immediate, camera, tickCounter);
                    } catch (Throwable t) {
                        LOGGER.error("Error rendering 3D module: {}", m.getName(), t);
                    }
                }
            }

            net.doxaiz.hwhelper.render.Render3D.render(matrices, immediate, camPos);
        }


        // Flush all 3D buffers to GPU
        if (immediate != null) {
            immediate.draw();
        }
    }

    private static void renderPath(MatrixStack matrices, Vec3d camPos, List<Vec3d> path, int color, VertexConsumerProvider consumers) {
        if (consumers == null || path.size() < 2) return;
        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);

        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
        MatrixStack.Entry entry = matrices.peek();

        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        if (a == 0) a = 255;

        for (int i = 0; i < path.size() - 1; i++) {
            Vec3d p1 = path.get(i);
            Vec3d p2 = path.get(i + 1);
            float dx = (float) (p2.x - p1.x);
            float dy = (float) (p2.y - p1.y);
            float dz = (float) (p2.z - p1.z);
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > 0.0001f) {
                dx /= len; dy /= len; dz /= len;
            }
            buffer.vertex(entry, (float) p1.x, (float) p1.y, (float) p1.z).color(r, g, b, a).normal(entry, dx, dy, dz).lineWidth(2.0f);
            buffer.vertex(entry, (float) p2.x, (float) p2.y, (float) p2.z).color(r, g, b, a).normal(entry, dx, dy, dz).lineWidth(2.0f);
        }

        matrices.pop();
    }

    public static int clickGuiKey() {
        return KeyBindingHelper.getBoundKeyOf(clickGuiKey).getCode();
    }

    public static int waypointMenuKey() {
        return waypointMenuKey != null ? KeyBindingHelper.getBoundKeyOf(waypointMenuKey).getCode() : org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN;
    }
}
