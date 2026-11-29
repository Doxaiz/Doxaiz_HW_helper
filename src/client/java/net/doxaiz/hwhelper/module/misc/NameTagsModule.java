package net.doxaiz.hwhelper.module.misc;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.Render3DListener;
import net.doxaiz.hwhelper.module.client.StreamerModeModule;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class NameTagsModule extends Module implements Render3DListener {

    public final BooleanSetting healthBar = add(new BooleanSetting("Полоса здоровья", true));
    public final BooleanSetting armor = add(new BooleanSetting("Отображать броню", true));
    public final BooleanSetting distance = add(new BooleanSetting("Дистанция (м)", true));
    public final BooleanSetting ping = add(new BooleanSetting("Числовой пинг (мс)", true));
    public final BooleanSetting background = add(new BooleanSetting("Акриловый фон (Apple Glass)", true));
    public final BooleanSetting lineOfSight = add(new BooleanSetting("Только в прямой видимости", false));
    public final NumberSetting scale = add(new NumberSetting("Масштаб", 1.0f, 0.6f, 1.8f, 0.1f));
    public final ModeSetting colorMode = add(new ModeSetting("Режим цвета",
            "Градиент здоровья", "Акцент темы", "Радуга", "Белый"));

    // Self Nametag (F5) integration
    public final BooleanSetting selfNametag = add(new BooleanSetting("Свой ник в F5", true));

    public NameTagsModule() {
        super("Кастомные ники", "Apple Glass никнеймы игроков: здоровье, броня, пинг и дистанция", Category.RENDER);
    }

    @Override
    public void onRender3D(MatrixStack matrices, VertexConsumerProvider.Immediate consumers, Camera camera, RenderTickCounter tickCounter) {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        Vec3d camPos = camera.getCameraPos();

        // 1. Other players
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (!p.isAlive() || p.isSpectator()) continue;
            if (lineOfSight.get() && !mc.player.canSee(p)) continue;

            double dx = p.getX() - camPos.x;
            double dy = (p.getY() + p.getHeight() + 0.55) - camPos.y;
            double dz = p.getZ() - camPos.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > 64.0 || dist < 0.5) continue;

            matrices.push();
            matrices.translate(dx, dy, dz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

            float sc = (float) (0.024 * Math.max(1.0, Math.min(2.8, dist * 0.12)) * scale.get());
            matrices.scale(-sc, -sc, sc);

            renderTag(matrices, p, (float) dist, consumers, false);

            matrices.pop();
        }

        // 2. Self nametag in third-person (F5)
        if (selfNametag.get() && !mc.options.getPerspective().isFirstPerson()) {
            PlayerEntity player = mc.player;
            float delta = tickCounter.getTickProgress(false);
            Vec3d playerPos = player.getLerpedPos(delta);

            matrices.push();
            double targetY = playerPos.y + player.getHeight() + 0.55;
            matrices.translate(playerPos.x - camPos.x, targetY - camPos.y, playerPos.z - camPos.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

            float textScale = 0.025f * scale.get();
            matrices.scale(-textScale, -textScale, textScale);

            renderTag(matrices, player, 0f, consumers, true);

            matrices.pop();
        }
    }

    private void renderTag(MatrixStack matrices, PlayerEntity p, float dist, VertexConsumerProvider consumers, boolean isSelf) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String name = StreamerModeModule.filter(p.getName().getString());
        if (!isSelf && mc.player != null && p.isTeammate(mc.player)) {
            name = "§e★ §f§l" + name;
        } else {
            name = "§f§l" + name;
        }
        if (!isSelf && distance.get()) {
            name += " §7" + String.format("%.0fm", dist);
        }

        int pingVal = 0;
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if (entry != null) pingVal = entry.getLatency();
        }
        if (ping.get()) {
            String pCol = pingVal < 60 ? "§a" : pingVal < 130 ? "§e" : "§c";
            name += " " + pCol + pingVal + "ms";
        }

        float hp = p.getHealth() + p.getAbsorptionAmount();
        float maxHp = Math.max(1.0f, p.getMaxHealth() + p.getAbsorptionAmount());
        float ratio = Math.max(0.0f, Math.min(1.0f, hp / maxHp));

        String hpCol = "§c";
        String cm = colorMode.get();
        if ("Градиент здоровья".equals(cm)) {
            hpCol = ratio > 0.75f ? "§a" : ratio > 0.5f ? "§2" : ratio > 0.25f ? "§e" : "§c";
        } else if ("Акцент темы".equals(cm)) {
            hpCol = "§b";
        } else if ("Радуга".equals(cm)) {
            hpCol = "§d";
        } else if ("Белый".equals(cm)) {
            hpCol = "§f";
        }

        String hpStr = " " + hpCol + String.format("%.0f", hp) + "HP";

        // Compact tactical armor & weapon summary
        if (armor.get()) {
            ItemStack chest = p.getEquippedStack(EquipmentSlot.CHEST);
            if (!chest.isEmpty()) {
                String itemKey = chest.getItem().toString().toLowerCase();
                if (itemKey.contains("netherite")) hpStr += " §8[N]";
                else if (itemKey.contains("diamond")) hpStr += " §b[D]";
                else if (itemKey.contains("iron")) hpStr += " §f[Fe]";
                else if (itemKey.contains("elytra")) hpStr += " §e[Элитры]";
            }
            ItemStack main = p.getMainHandStack();
            if (!main.isEmpty()) {
                if (main.isIn(net.minecraft.registry.tag.ItemTags.SWORDS)) hpStr += " §c🗡";
                else if (main.isOf(net.minecraft.item.Items.MACE)) hpStr += " §6🔨";
                else if (main.isIn(net.minecraft.registry.tag.ItemTags.AXES)) hpStr += " §e🪓";
                else if (main.isOf(net.minecraft.item.Items.BOW) || main.isOf(net.minecraft.item.Items.CROSSBOW)) hpStr += " §a🏹";
            }
            ItemStack off = p.getOffHandStack();
            if (!off.isEmpty()) {
                if (off.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
                    hpStr += " §6[Тотем]";
                } else if (off.isOf(net.minecraft.item.Items.SHIELD)) {
                    hpStr += " §9[Щит]";
                }
            }
        }

        String fullStr = name + hpStr;
        int textW = mc.textRenderer.getWidth(fullStr);
        Matrix4f mat = matrices.peek().getPositionMatrix();

        if (background.get()) {
            float padX = 7.0f;
            float padY = 4.0f;
            boolean hasHpBar = healthBar.get();
            float barH = hasHpBar ? 3.5f : 0f;
            float barGap = hasHpBar ? 3.0f : 0f;
            float h = 9.0f + padY * 2.0f + barH + barGap;
            float w = textW + padX * 2.0f;
            float x0 = -w / 2.0f;
            float y0 = -padY;
            float x1 = w / 2.0f;
            float y1 = y0 + h;
            float cardRadius = 3.5f;

            VertexConsumer quads = consumers.getBuffer(RenderLayers.debugQuads());

            // 1. Soft Ambient Drop Shadow Quad
            drawRoundedQuad(quads, mat, x0 - 1.0f, y0 - 1.0f, x1 + 1.0f, y1 + 1.0f, cardRadius + 1.0f, 0.003f, 0x55000000);

            // 2. Dark Acrylic Glass Base (Subtle Frosted Obsidian, no disconnected specular lines)
            drawRoundedQuad(quads, mat, x0, y0, x1, y1, cardRadius, 0.0f, 0xD8121626);

            // 3. Elegant Rounded Health Capsule Bar at bottom
            if (hasHpBar) {
                float barX = x0 + 5.0f;
                float barY = 9.0f + barGap;
                float barW = w - 10.0f;
                float barR = barH / 2.0f;

                // Dark inset track background
                drawRoundedQuad(quads, mat, barX, barY, barX + barW, barY + barH, barR, -0.006f, 0x90000000);

                // Bar filled progress with Apple Health Gradient
                int hpColorVal = getHpColorInt(ratio, cm);
                float fillW = Math.max(barH, barW * ratio);
                drawRoundedQuad(quads, mat, barX, barY, barX + fillW, barY + barH, barR, -0.008f, hpColorVal);

                // Golden Hearts (Absorption) overlay
                float abs = p.getAbsorptionAmount();
                if (abs > 0) {
                    float absRatio = Math.min(1.0f, abs / maxHp);
                    float absW = Math.max(barH, barW * absRatio);
                    drawRoundedQuad(quads, mat, barX, barY + barH - 1.4f, barX + absW, barY + barH, 0.7f, -0.010f, 0xFFFFD60A);
                }
            }
        }

        // Draw crisp text with shadow and slight Z offset to prevent z-fighting
        matrices.push();
        matrices.translate(0, 0, -0.02f);
        TextRenderer.TextLayerType layerType = lineOfSight.get() ? TextRenderer.TextLayerType.NORMAL : TextRenderer.TextLayerType.SEE_THROUGH;
        mc.textRenderer.draw(fullStr, -textW / 2.0f, 0.0f, 0xFFFFFFFF, true, matrices.peek().getPositionMatrix(), consumers, layerType, 0, 0xF000F0);
        matrices.pop();
    }

    private static int getHpColorInt(float ratio, String colorMode) {
        if ("Акцент темы".equals(colorMode)) return Theme.accent();
        if ("Радуга".equals(colorMode)) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
        }
        if ("Белый".equals(colorMode)) return 0xFFFFFFFF;
        // Dynamic Apple Health Gradient: Green (#34C759) -> Yellow (#FFCC00) -> Red (#FF3B30)
        if (ratio > 0.5f) {
            float t = (ratio - 0.5f) / 0.5f;
            return lerpColor(0xFFFFCC00, 0xFF34C759, t);
        } else {
            float t = Math.max(0.0f, ratio / 0.5f);
            return lerpColor(0xFFFF3B30, 0xFFFFCC00, t);
        }
    }

    private static int lerpColor(int c1, int c2, float t) {
        t = Math.clamp(t, 0.0f, 1.0f);
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void drawRoundedQuad(VertexConsumer c, Matrix4f mat, float x0, float y0, float x1, float y1, float r, float z, int color) {
        if (r <= 0.5f) {
            drawFlatQuad(c, mat, x0, y0, x1, y1, z, color);
            return;
        }
        float w = x1 - x0;
        float h = y1 - y0;
        r = Math.min(r, Math.min(w / 2f, h / 2f));

        // Center body
        drawFlatQuad(c, mat, x0 + r, y0, x1 - r, y1, z, color);
        // Left side
        drawFlatQuad(c, mat, x0, y0 + r, x0 + r, y1 - r, z, color);
        // Right side
        drawFlatQuad(c, mat, x1 - r, y0 + r, x1, y1 - r, z, color);

        // 4 Corner bevel quads (clean rectangular steps, zero degenerate triangles)
        float cr = r * 0.707f;
        drawFlatQuad(c, mat, x0 + r - cr, y0 + r - cr, x0 + r, y0 + r, z, color);
        drawFlatQuad(c, mat, x1 - r, y0 + r - cr, x1 - r + cr, y0 + r, z, color);
        drawFlatQuad(c, mat, x1 - r, y1 - r, x1 - r + cr, y1 - r + cr, z, color);
        drawFlatQuad(c, mat, x0 + r - cr, y1 - r, x0 + r, y1 - r + cr, z, color);
    }

    private static void drawFlatQuad(VertexConsumer c, Matrix4f mat, float x1, float y1, float x2, float y2, float z, int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        c.vertex(mat, x1, y1, z).color(r, g, b, a);
        c.vertex(mat, x1, y2, z).color(r, g, b, a);
        c.vertex(mat, x2, y2, z).color(r, g, b, a);
        c.vertex(mat, x2, y1, z).color(r, g, b, a);
    }
}
