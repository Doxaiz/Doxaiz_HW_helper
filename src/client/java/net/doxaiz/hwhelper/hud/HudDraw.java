package net.doxaiz.hwhelper.hud;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.util.Colors;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.joml.Vector2f;

public final class HudDraw {

    private HudDraw() {
    }

    public static void glass(DrawContext ctx, float x, float y, float w, float h, float r) {
        net.doxaiz.hwhelper.module.hud.HudModule hud = ModuleManager.HUD;
        float radius = r;
        float glassAlpha = 0.75f;
        String preset = "Apple Acrylic (Стекло)";

        if (hud != null) {
            String cs = hud.cornerStyle.get();
            if ("Прямые (R0)".equals(cs)) {
                radius = 0f;
            } else if ("Классические (R4)".equals(cs)) {
                radius = Math.min(r, 4f);
            }
            glassAlpha = Math.clamp(hud.glass.get(), 0.1f, 1.0f);
            preset = hud.themePreset.get();
        }

        if ("Кибер-Неон".equals(preset)) {
            int accent = net.doxaiz.hwhelper.gui.Theme.accent();
            Render2D.shadow(ctx, x, y, w, h, radius, 12f, Colors.withAlpha(accent, 0.30f));
            Render2D.rect(ctx, x, y, w, h, radius, Colors.withAlpha(0xFF0A0C14, glassAlpha * 0.92f));
            Render2D.outline(ctx, x, y, w, h, radius, 1.0f, Colors.withAlpha(accent, 0.65f));
        } else if ("Минимализм".equals(preset)) {
            Render2D.rect(ctx, x, y, w, h, radius, Colors.withAlpha(0xFF101218, glassAlpha * 0.88f));
            Render2D.outline(ctx, x, y, w, h, radius, 0.6f, 0x22FFFFFF);
        } else {
            // Apple Acrylic (Стекло)
            Render2D.shadow(ctx, x, y, w, h, radius, 14f, Colors.withAlpha(0xFF000000, glassAlpha * 0.68f));
            Render2D.rect(ctx, x, y, w, h, radius, Colors.withAlpha(net.doxaiz.hwhelper.gui.Theme.BG_PANEL, glassAlpha * 0.95f));
            Render2D.outline(ctx, x, y, w, h, radius, 0.8f, net.doxaiz.hwhelper.gui.Theme.BORDER);
        }
    }

    public static void item(DrawContext ctx, ItemStack stack, float x, float y, float size) {
        if (stack.isEmpty()) return;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(size / 16f, size / 16f);
        ctx.drawItem(stack, 0, 0);
        ctx.getMatrices().popMatrix();
    }

    public static void durability(DrawContext ctx, ItemStack stack, float x, float y, float w) {
        if (stack.isEmpty() || !stack.isItemBarVisible()) return;
        float t = stack.getItemBarStep() / 13f;
        int color = 0xFF000000 | stack.getItemBarColor();
        Render2D.rect(ctx, x, y, w, 1.6f, 0.8f, 0x50000000);
        Render2D.rect(ctx, x, y, Math.max(1.6f, w * t), 1.6f, 0.8f, color);
    }

    public static int durabilityPercent(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageable() || stack.getMaxDamage() <= 0) return -1;
        return Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
    }

    public static void head(DrawContext ctx, LivingEntity entity, float x, float y, float size) {
        if (entity instanceof AbstractClientPlayerEntity player) {
            Identifier skin = player.getSkin().body().texturePath();
            AbstractTexture texture = MinecraftClient.getInstance().getTextureManager().getTexture(skin);
            TextureSetup setup = TextureSetup.of(texture.getGlTextureView(), RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            float t = 1f / 64f;
            Render2D.texture(ctx, setup, x, y, size, size, 8 * t, 8 * t, 16 * t, 16 * t, 0xFFFFFFFF);
            float pad = size * 0.04f;
            Render2D.texture(ctx, setup, x - pad, y - pad, size + pad * 2f, size + pad * 2f, 40 * t, 8 * t, 48 * t, 16 * t, 0xFFFFFFFF);
            return;
        }
        Vector2f p = ctx.getMatrices().transformPosition(x, y, new Vector2f());
        float k = ctx.getMatrices().m00();
        int x1 = Math.round(p.x), y1 = Math.round(p.y), s = Math.round(size * k);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().identity();
        float extent = Math.max(entity.getHeight(), entity.getWidth());
        int scale = Math.max(4, Math.round(s * 0.9f / Math.max(0.6f, extent)));
        InventoryScreen.drawEntity(ctx, x1, y1, x1 + s, y1 + s, scale, 0.0625f, x1 + s / 2f + 6f, y1 + s * 0.35f, entity);
        ctx.getMatrices().popMatrix();
    }
}
