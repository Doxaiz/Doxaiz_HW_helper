package net.doxaiz.hwhelper.module.holyworld;

import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.*;

public class ZonePredictModule extends Module implements Render3DListener {

    public final net.doxaiz.hwhelper.module.setting.ModeSetting boxStyle = addSetting(
            new net.doxaiz.hwhelper.module.setting.ModeSetting("Стиль зон",
                    "Apple Glass Неон", "Голограмма", "Только контур", "Сплошная заливка"));
    public final BooleanSetting pulseEffect = addSetting(new BooleanSetting("Пульсация контура", true));
    public final BooleanSetting countdownTag = addSetting(new BooleanSetting("3D Таймер над зоной", true));
    public final BooleanSetting renderBoxes = addSetting(new BooleanSetting("Рендер зон в мире", true));
    public final BooleanSetting renderPreview = addSetting(new BooleanSetting("Превью в руках", true));
    public final BooleanSetting hudTimers = addSetting(new BooleanSetting("Таймер HUD", true));
    public final NumberSetting opacity = addSetting(new NumberSetting("Прозрачность", 0.35, 0.1, 1.0, 0.05));

    public enum PyroType {
        STUN_STAR("STUN_STAR", "Стан", 30, 30, 30, -15, -15, -15, 15000L, false, 0x5588FF),
        ALTERNATIVE_TRAP("ALTERNATIVE_TRAP", "Трапка", 5, 4, 5, -2, 0, -2, 11000L, true, 0xFF5555),
        EXPLOSIVE_TRAP("EXPLOSIVE_TRAP", "Взрывная трапка", 7, 2, 7, -3, -2, -3, 11000L, true, 0xFFAA00);

        public final String nbtId;
        public final String title;
        public final int sizeX, sizeY, sizeZ;
        public final int offX, offY, offZ;
        public final long durationMs;
        public final boolean blockAligned;
        public final int color;

        PyroType(String nbtId, String title, int sx, int sy, int sz, int ox, int oy, int oz, long dur, boolean aligned, int color) {
            this.nbtId = nbtId;
            this.title = title;
            this.sizeX = sx;
            this.sizeY = sy;
            this.sizeZ = sz;
            this.offX = ox;
            this.offY = oy;
            this.offZ = oz;
            this.durationMs = dur;
            this.blockAligned = aligned;
            this.color = color;
        }

        public Box createBox(Vec3d pos) {
            if (blockAligned) {
                double bx = Math.floor(pos.x);
                double by = Math.floor(pos.y);
                double bz = Math.floor(pos.z);
                return new Box(bx + offX, by + offY, bz + offZ, bx + offX + sizeX, by + offY + sizeY, bz + offZ + sizeZ);
            }
            return new Box(pos.x + offX, pos.y + offY, pos.z + offZ, pos.x + offX + sizeX, pos.y + offY + sizeY, pos.z + offZ + sizeZ);
        }

        public static PyroType fromStack(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return null;
            NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (custom == null) return null;
            NbtCompound nbt = custom.copyNbt();
            if (!nbt.contains("pyrotechnic-item")) return null;
            NbtCompound pyro = nbt.getCompoundOrEmpty("pyrotechnic-item");
            String name = pyro.getString("name", "");
            for (PyroType t : values()) {
                if (t.nbtId.equalsIgnoreCase(name)) return t;
            }
            return null;
        }
    }

    public record ActiveZone(PyroType type, Vec3d center, Box box, long expiresAt) {
        public long remainingMs() {
            return Math.max(0L, expiresAt - System.currentTimeMillis());
        }

        public boolean isExpired() {
            return System.currentTimeMillis() >= expiresAt;
        }
    }

    private static final List<ActiveZone> ACTIVE_ZONES = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final Map<PyroType, Integer> previousCounts = new EnumMap<>(PyroType.class);
    private int tickCounter = 0;

    public ZonePredictModule() {
        super("Предикт зон", "Визуализирует зоны действия пиротехники (стан, трапка, взрывная трапка) в 3D мире и выводит таймеры обратного отсчета.", Category.HOLYWORLD, true);
    }

    public static void addZone(PyroType type, Vec3d pos) {
        Box box = type.createBox(pos);
        ACTIVE_ZONES.add(new ActiveZone(type, pos, box, System.currentTimeMillis() + type.durationMs));
    }

    public static List<ActiveZone> getZones() {
        long now = System.currentTimeMillis();
        ACTIVE_ZONES.removeIf(z -> z.expiresAt() <= now);
        return ACTIVE_ZONES;
    }

    public static PyroType getHeldType(MinecraftClient client) {
        if (client.player == null) return null;
        PyroType type = PyroType.fromStack(client.player.getMainHandStack());
        if (type == null) type = PyroType.fromStack(client.player.getOffHandStack());
        return type;
    }

    public static boolean hasAnyEnemyInZone(MinecraftClient client, Box zoneBox) {
        if (client.player == null || client.world == null) return false;
        for (PlayerEntity p : client.world.getPlayers()) {
            if (p == client.player) continue;
            if (p.hasStatusEffect(StatusEffects.INVISIBILITY) && !hasVisibleArmor(p)) continue;
            if (zoneBox.intersects(p.getBoundingBox())) return true;
        }
        return false;
    }

    private static boolean hasVisibleArmor(PlayerEntity p) {
        return !p.getEquippedStack(EquipmentSlot.HEAD).isEmpty()
                || !p.getEquippedStack(EquipmentSlot.CHEST).isEmpty()
                || !p.getEquippedStack(EquipmentSlot.LEGS).isEmpty()
                || !p.getEquippedStack(EquipmentSlot.FEET).isEmpty();
    }

    @Override
    public void onTick() {
        long now = System.currentTimeMillis();
        ACTIVE_ZONES.removeIf(z -> z.expiresAt() <= now);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            previousCounts.clear();
            return;
        }

        tickCounter++;
        if (tickCounter % 2 == 0) {
            Map<PyroType, Integer> currentCounts = countInventory(client.player);
            for (Map.Entry<PyroType, Integer> entry : previousCounts.entrySet()) {
                PyroType type = entry.getKey();
                int prev = entry.getValue();
                int cur = currentCounts.getOrDefault(type, 0);
                if (cur < prev && client.currentScreen == null) {
                    // Item was used / thrown! Spawn active zone
                    Vec3d pPos = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
                    addZone(type, pPos);
                }
            }
            previousCounts.clear();
            previousCounts.putAll(currentCounts);
        }
    }

    private static Map<PyroType, Integer> countInventory(PlayerEntity player) {
        Map<PyroType, Integer> map = new EnumMap<>(PyroType.class);
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            PyroType t = PyroType.fromStack(s);
            if (t != null) map.merge(t, s.getCount(), Integer::sum);
        }
        return map;
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || camera == null) return;
        Vec3d camPos = camera.getCameraPos();
        long now = System.currentTimeMillis();

        // 1. Render active zones in 3D world
        if (renderBoxes.get()) {
            List<ActiveZone> zones = getZones();
            float pulse = pulseEffect.get() ? (float) (0.82 + 0.18 * Math.sin(now * 0.007)) : 1.0f;
            float baseOp = opacity.get().floatValue();
            String style = boxStyle.get();

            for (ActiveZone z : zones) {
                long rem = z.remainingMs();
                if (rem <= 0) continue;
                Box box = z.box();
                int baseColor = z.type().color;
                boolean trapped = hasAnyEnemyInZone(mc, box);
                int effectiveColor = trapped ? 0xFFFF3344 : baseColor;

                int fillAlpha = (int) (baseOp * 255.0f * pulse);
                int outlineAlpha = (int) (Math.min(1.0f, baseOp * 2.5f) * 255.0f * pulse);

                int fillColor = (fillAlpha << 24) | (effectiveColor & 0x00FFFFFF);
                int outlineColor = (outlineAlpha << 24) | (effectiveColor & 0x00FFFFFF);

                boolean doFill = !"Только контур".equals(style);
                boolean doOutline = !"Сплошная заливка".equals(style);

                Render3D.drawBox(box, fillColor, outlineColor, doFill, doOutline, 2.0f);

                // 3D Apple Glass Billboard Tag
                if (countdownTag.get()) {
                    double midX = (box.minX + box.maxX) / 2.0;
                    double topY = box.maxY + 0.45;
                    double midZ = (box.minZ + box.maxZ) / 2.0;

                    String remText = String.format(Locale.US, "%.1fс", rem / 1000.0f);
                    String tag = z.type().title + " [" + remText + "]";
                    if (trapped) tag += " ⚠ В ЛОВУШКЕ";

                    matrices.push();
                    matrices.translate(midX - camPos.x, topY - camPos.y, midZ - camPos.z);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

                    float textScale = 0.025f;
                    matrices.scale(-textScale, -textScale, textScale);

                    TextRenderer tr = mc.textRenderer;
                    int textW = tr.getWidth(tag);
                    float x0 = -textW / 2.0f - 4f;
                    float y0 = -3f;
                    float x1 = textW / 2.0f + 4f;
                    float y1 = 10f;

                    Matrix4f mat = matrices.peek().getPositionMatrix();
                    VertexConsumer quads = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lightning());
                    drawFlatQuad(quads, mat, x0, y0, x1, y1, 0xDD0B0D16);
                    drawFlatQuad(quads, mat, x0, y0, x1, y0 + 0.7f, 0x55FFFFFF);
                    drawFlatQuad(quads, mat, x0, y1 - 0.8f, x1, y1, (0xEE000000) | (effectiveColor & 0x00FFFFFF));

                    tr.draw(tag, -textW / 2.0f, 0, effectiveColor, false, mat, consumers, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
                    matrices.pop();
                }
            }
        }

        // 2. Render Hand Preview
        if (renderPreview.get() && mc.player != null) {
            PyroType held = getHeldType(mc);
            if (held != null) {
                Box previewBox = held.createBox(new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
                float previewPulse = (float) (0.6 + 0.4 * Math.sin(now * 0.01));
                int pAlpha = (int) (45 * previewPulse);
                int pOutlineAlpha = (int) (180 * previewPulse);
                int pFill = (pAlpha << 24) | (held.color & 0x00FFFFFF);
                int pOut = (pOutlineAlpha << 24) | (held.color & 0x00FFFFFF);
                Render3D.drawBox(previewBox, pFill, pOut, true, true, 1.5f);
            }
        }
    }

    private static void drawFlatQuad(VertexConsumer quads, Matrix4f mat, float x0, float y0, float x1, float y1, int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        quads.vertex(mat, x0, y1, 0.0f).color(r, g, b, a);
        quads.vertex(mat, x1, y1, 0.0f).color(r, g, b, a);
        quads.vertex(mat, x1, y0, 0.0f).color(r, g, b, a);
        quads.vertex(mat, x0, y0, 0.0f).color(r, g, b, a);
    }
}
