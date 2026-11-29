package net.doxaiz.hwhelper.module.navigation;

import net.doxaiz.hwhelper.Config;
import net.doxaiz.hwhelper.HwHelperClient;
import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.Notifications;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ColorSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.Render3D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.SoundPreview;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public final class WaypointsModule extends Module implements Render3DListener, TickListener {

    public final BooleanSetting openMenu = add(new BooleanSetting("Открыть меню меток (GUI)", false));
    public final BooleanSetting showDeathPoint = add(new BooleanSetting("Точка смерти в мире", true));
    public final BooleanSetting showSpawnPoint = add(new BooleanSetting("Точка спавна в мире", true));
    public final BooleanSetting beaconBeam = add(new BooleanSetting("Световой луч (Маяк)", true));
    public final NumberSetting beamRadius = add(new NumberSetting("Радиус луча", 0.45f, 0.2f, 1.5f, 0.05f));
    public final ColorSetting deathColor = add(new ColorSetting("Цвет точки смерти", 0xFFFF4757));
    public final ColorSetting spawnColor = add(new ColorSetting("Цвет спавна", 0xFF2ED573));

    public final BooleanSetting showGps = add(new BooleanSetting("GPS Стрелка на экране", true));
    public final ModeSetting targetMode = add(new ModeSetting("Цель GPS",
            "Точка смерти", "Спавн мира (0, 0)", "Кастомные XYZ", "Ближайшая метка"));
    public final NumberSetting customX = add(new NumberSetting("Цель X", 0.0f, -10000.0f, 10000.0f, 10.0f));
    public final NumberSetting customZ = add(new NumberSetting("Цель Z", 0.0f, -10000.0f, 10000.0f, 10.0f));
    public final NumberSetting gpsRadius = add(new NumberSetting("Радиус от прицела", 65.0f, 30.0f, 140.0f, 5.0f));
    public final NumberSetting arrowSize = add(new NumberSetting("Размер стрелки", 18.0f, 10.0f, 36.0f, 2.0f));
    public final BooleanSetting showDistance = add(new BooleanSetting("Дистанция (метры)", true));
    public final ModeSetting colorMode = add(new ModeSetting("Цвет стрелки", "Акцент темы", "Кастом"));
    public final ColorSetting customColor = add(new ColorSetting("Свой цвет стрелки", 0xFF00F0FF));

    public final BooleanSetting chatDeathAlert = add(new BooleanSetting("Координаты смерти в чат", true));
    public final BooleanSetting deathSound = add(new BooleanSetting("Звук при смерти", true));

    public record Waypoint(String name, BlockPos pos, int color) {}

    private static final List<Waypoint> CUSTOM_WAYPOINTS = new ArrayList<>();
    private static final BlockPos SPAWN_POS = new BlockPos(0, 64, 0);
    private static BlockPos deathPos = null;
    private static String deathDimension = "";
    private static final Identifier ARROW_TEX = Identifier.of(HwHelperClient.MOD_ID, "textures/particles/gui/gps_arrow.png");
    private boolean wasDead = false;

    public WaypointsModule() {
        super("Метки и маяки", "Создание 3D меток в мире, GPS навигация и отображение расстояния", Category.NAVIGATION);
        enableByDefault();
    }

    public static void setDeathPos(BlockPos pos) {
        deathPos = pos;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.world != null) {
            deathDimension = mc.world.getRegistryKey().getValue().getPath();
        }
        WaypointsModule mod = ModuleManager.get(WaypointsModule.class);
        if (mod != null && mod.isEnabled() && pos != null) {
            DeathCoordsModule dcm = ModuleManager.get(DeathCoordsModule.class);
            boolean dcmAlerts = dcm != null && dcm.isEnabled() && dcm.chatAlert.get();
            if (!dcmAlerts && mod.chatDeathAlert.get() && mc.player != null) {
                String msg = "§c[Doxaiz] §fТочка гибели: §eX: " + pos.getX() +
                        " Y: " + pos.getY() + " Z: " + pos.getZ() +
                        " §7(" + deathDimension + ")";
                mc.player.sendMessage(Text.literal(msg), false);
            }
            if (mod.deathSound.get() && (dcm == null || !dcm.isEnabled() || !dcm.deathSound.get())) {
                SoundPreview.play("Колокольчик", 0.9f, 1.0f);
            }
        }
    }

    public static BlockPos getDeathPos() {
        return deathPos;
    }

    public static void addWaypoint(String name, BlockPos pos, int color) {
        CUSTOM_WAYPOINTS.add(new Waypoint(name, pos, color));
        Config.save();
    }

    public static void addWaypointSilently(String name, BlockPos pos, int color) {
        CUSTOM_WAYPOINTS.add(new Waypoint(name, pos, color));
    }

    public static void updateWaypoint(int index, String name, BlockPos pos, int color) {
        if (index >= 0 && index < CUSTOM_WAYPOINTS.size()) {
            CUSTOM_WAYPOINTS.set(index, new Waypoint(name, pos, color));
            Config.save();
        }
    }

    public void setGpsTargetCustom(double x, double z) {
        targetMode.set("Кастомные XYZ");
        customX.set((float) x);
        customZ.set((float) z);
    }

    public static List<Waypoint> getWaypoints() {
        return CUSTOM_WAYPOINTS;
    }

    public static void removeWaypoint(int index) {
        if (index >= 0 && index < CUSTOM_WAYPOINTS.size()) {
            CUSTOM_WAYPOINTS.remove(index);
            Config.save();
        }
    }

    public static void clearWaypoints() {
        CUSTOM_WAYPOINTS.clear();
    }

    public static void quickWaypoint() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            BlockPos pos = mc.player.getBlockPos();
            int idx = CUSTOM_WAYPOINTS.size() + 1;
            addWaypoint("Метка #" + idx, pos, Theme.accent());
            Notifications.push("Метка #" + idx + " сохранена", true);
        }
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        if (openMenu.get()) {
            openMenu.set(false);
            mc.setScreen(new net.doxaiz.hwhelper.gui.WaypointScreen());
            return;
        }

        boolean isDead = !mc.player.isAlive() || mc.player.getHealth() <= 0.0f;
        if (isDead && !wasDead) {
            wasDead = true;
            setDeathPos(mc.player.getBlockPos());
        } else if (!isDead && wasDead) {
            wasDead = false;
        }
    }

    public void renderGps(DrawContext ctx, float screenW, float screenH) {
        if (!isEnabled() || !showGps.get()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        double targetX = 0;
        double targetZ = 0;
        String mode = targetMode.get();

        if ("Спавн мира (0, 0)".equals(mode)) {
            targetX = 0;
            targetZ = 0;
        } else if ("Точка смерти".equals(mode)) {
            if (deathPos == null) return;
            targetX = deathPos.getX();
            targetZ = deathPos.getZ();
        } else if ("Ближайшая метка".equals(mode)) {
            if (CUSTOM_WAYPOINTS.isEmpty() && deathPos == null) return;
            Waypoint closest = null;
            double minDist = Double.MAX_VALUE;
            for (Waypoint wp : CUSTOM_WAYPOINTS) {
                double d = mc.player.squaredDistanceTo(wp.pos.getX(), wp.pos.getY(), wp.pos.getZ());
                if (d < minDist) {
                    minDist = d;
                    closest = wp;
                }
            }
            if (closest != null) {
                targetX = closest.pos.getX();
                targetZ = closest.pos.getZ();
            } else if (deathPos != null) {
                targetX = deathPos.getX();
                targetZ = deathPos.getZ();
            } else {
                return;
            }
        } else {
            targetX = customX.get();
            targetZ = customZ.get();
        }

        double dx = targetX - mc.player.getX();
        double dz = targetZ - mc.player.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq < 16.0) return;

        int distMeters = (int) Math.sqrt(distSq);
        double targetAngle = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
        double diffAngle = MathHelper.wrapDegrees(targetAngle - mc.player.getYaw());
        double rad = Math.toRadians(diffAngle - 90.0);

        float cx = screenW / 2.0f;
        float cy = screenH / 2.0f;
        float r = gpsRadius.get();
        float sz = arrowSize.get();

        float arrowX = MathHelper.clamp(cx + (float) (Math.cos(rad) * r), sz + 4f, screenW - sz - 4f);
        float arrowY = MathHelper.clamp(cy + (float) (Math.sin(rad) * r), sz + 4f, screenH - sz - 14f);
        int col = "Акцент темы".equals(colorMode.get()) ? Theme.accent() : customColor.getEffectiveColor();

        try {
            AbstractTexture texture = mc.getTextureManager().getTexture(ARROW_TEX);
            if (texture != null && texture.getGlTextureView() != null) {
                TextureSetup setup = TextureSetup.of(texture.getGlTextureView(), RenderSystem.getSamplerCache().get(FilterMode.LINEAR));

                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(arrowX, arrowY);
                ctx.getMatrices().rotate((float) Math.toRadians(diffAngle));

                Render2D.texture(ctx, setup, -sz / 2.0f, -sz / 2.0f, sz, sz, 0.0f, 0.0f, 1.0f, 1.0f, col);
                ctx.getMatrices().popMatrix();

                if (showDistance.get()) {
                    String distStr = distMeters + "m";
                    float tw = Fonts.REGULAR.width(distStr, 6.0f);
                    float tx = arrowX - tw / 2.0f;
                    float ty = arrowY + sz / 2.0f + 3.0f;
                    Render2D.rect(ctx, tx - 4f, ty - 2f, tw + 8f, 10f, 3f, 0xDD0B0D14);
                    Render2D.outline(ctx, tx - 4f, ty - 2f, tw + 8f, 10f, 3f, 0.7f, 0x25FFFFFF);
                    Fonts.REGULAR.draw(ctx, distStr, tx, ty, 6.0f, 0xFFFFFFFF);
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!isEnabled() || mc.world == null || mc.player == null) return;

        float bRadius = beamRadius.get();
        for (int i = 0; i < CUSTOM_WAYPOINTS.size(); i++) {
            Waypoint wp = CUSTOM_WAYPOINTS.get(i);
            renderWaypoint(matrices, consumers, camera, wp.name(), wp.pos(), wp.color(), bRadius);
        }
        if (showDeathPoint.get() && deathPos != null) {
            renderWaypoint(matrices, consumers, camera, "Точка смерти", deathPos, deathColor.getEffectiveColor(), bRadius);
        }
        if (showSpawnPoint.get()) {
            renderWaypoint(matrices, consumers, camera, "Спавн мира (0, 0)", SPAWN_POS, spawnColor.getEffectiveColor(), bRadius);
        }
    }

    private void renderWaypoint(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera,
                                String name, BlockPos pos, int col, float bRadius) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d camPos = camera.getCameraPos();
        TextRenderer textRenderer = mc.textRenderer;

        double bx = pos.getX() + 0.5;
        double by = pos.getY();
        double bz = pos.getZ() + 0.5;
        double dist = mc.player.getEntityPos().distanceTo(new Vec3d(bx, by, bz));

        // 1. Отрисовка вертикального светового луча в небо
        if (beaconBeam.get()) {
            int beamFill = (0x33000000) | (col & 0x00FFFFFF);
            int beamLine = (0xCC000000) | (col & 0x00FFFFFF);

            Render3D.drawCircle(new Vec3d(bx, by + 0.05, bz), bRadius * 2.0, 24, beamLine, 2.0f);
            Render3D.drawCircle(new Vec3d(bx, by + 0.05, bz), bRadius, 16, beamFill, 1.5f);

            Vec3d p1 = new Vec3d(bx - bRadius, by, bz - bRadius);
            Vec3d p2 = new Vec3d(bx + bRadius, by, bz - bRadius);
            Vec3d p3 = new Vec3d(bx + bRadius, by, bz + bRadius);
            Vec3d p4 = new Vec3d(bx - bRadius, by, bz + bRadius);

            double topY = by + 256.0;
            Vec3d t1 = new Vec3d(bx - bRadius, topY, bz - bRadius);
            Vec3d t2 = new Vec3d(bx + bRadius, topY, bz - bRadius);
            Vec3d t3 = new Vec3d(bx + bRadius, topY, bz + bRadius);
            Vec3d t4 = new Vec3d(bx - bRadius, topY, bz + bRadius);

            Render3D.drawGradientQuad(p1, p2, t2, t1, beamFill, beamFill, 0, 0);
            Render3D.drawGradientQuad(p2, p3, t3, t2, beamFill, beamFill, 0, 0);
            Render3D.drawGradientQuad(p3, p4, t4, t3, beamFill, beamFill, 0, 0);
            Render3D.drawGradientQuad(p4, p1, t1, t4, beamFill, beamFill, 0, 0);
        }

        // 2. 3D билборд с названием и дистанцией
        matrices.push();
        double tagY = by + 2.0;
        matrices.translate(bx - camPos.x, tagY - camPos.y, bz - camPos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

        float scale = Math.max(0.025f, (float) (dist * 0.0022));
        matrices.scale(-scale, -scale, scale);

        String label = name + " §7[" + ((int) dist) + "м]";
        int textW = textRenderer.getWidth(label);
        float padX = 6.0f;
        float x0 = -textW / 2.0f - padX;
        float y0 = -3.0f;
        float x1 = textW / 2.0f + padX;
        float y1 = 11.0f;

        org.joml.Matrix4f mat = matrices.peek().getPositionMatrix();
        net.minecraft.client.render.VertexConsumer quads = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lightning());
        drawFlatQuad(quads, mat, x0, y0, x1, y1, 0xDD0B0D16);
        drawFlatQuad(quads, mat, x0, y0, x1, y0 + 0.7f, 0x55FFFFFF);
        drawFlatQuad(quads, mat, x0, y1 - 1.0f, x1, y1, (0xEE000000) | (col & 0x00FFFFFF));

        textRenderer.draw(label, -textW / 2.0f, 0, col, false, mat, consumers, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);

        matrices.pop();
    }

    private static void drawFlatQuad(net.minecraft.client.render.VertexConsumer c, org.joml.Matrix4f mat, float x1, float y1, float x2, float y2, int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        c.vertex(mat, x1, y1, 0.0f).color(r, g, b, a);
        c.vertex(mat, x1, y2, 0.0f).color(r, g, b, a);
        c.vertex(mat, x2, y2, 0.0f).color(r, g, b, a);
        c.vertex(mat, x2, y1, 0.0f).color(r, g, b, a);
    }
}
