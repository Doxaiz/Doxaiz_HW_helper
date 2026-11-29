package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @org.spongepowered.asm.mixin.Unique
    private boolean doxaiz$scoreboardPushed = false;

    @org.spongepowered.asm.mixin.Unique
    private boolean doxaiz$chatLiftPushed = false;

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (ModuleManager.CROSSHAIR.isEnabled()) {
            ci.cancel();
            ModuleManager.CROSSHAIR.render(context);
        }
    }

    @Inject(method = "renderHealthBar", at = @At("TAIL"))
    private void onRenderHealthBar(DrawContext context, PlayerEntity player, int x, int y, int lines, int regeneratingHeartIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
        if (ModuleManager.APPLE_SKIN.isEnabled()) {
            ModuleManager.APPLE_SKIN.renderHealthOverlay(context, player, x, y, lines, regeneratingHeartIndex, maxHealth, lastHealth, health, absorption, blinking);
        }
    }

    @Inject(method = "renderFood", at = @At("TAIL"), require = 0)
    private void onRenderFood(DrawContext context, PlayerEntity player, int top, int right, CallbackInfo ci) {
        if (ModuleManager.APPLE_SKIN.isEnabled()) {
            ModuleManager.APPLE_SKIN.renderFoodOverlay(context, player, top, right);
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$onRenderScoreboard(DrawContext context, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        doxaiz$scoreboardPushed = false;
        net.doxaiz.hwhelper.module.render.CustomScoreboardModule scoreboard = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomScoreboardModule.class);
        if (scoreboard != null && scoreboard.isEnabled()) {
            if (scoreboard.hide.get()) {
                ci.cancel();
                return;
            }
            net.doxaiz.hwhelper.hud.widget.ScoreboardWidget sw = net.doxaiz.hwhelper.hud.HudManager.SCOREBOARD;
            if (!net.doxaiz.hwhelper.hud.HudEditor.isDragging(sw)) {
                sw.ensurePlaced(context.getScaledWindowWidth(), context.getScaledWindowHeight());
            }
            float swX = sw.getX();
            float swY = sw.getY();
            float scale = sw.getScale();
            float defaultRight = context.getScaledWindowWidth() - 4.0f;
            float defaultCenterY = context.getScaledWindowHeight() / 2.0f;
            float offsetX = swX - (defaultRight - 110.0f);
            float offsetY = swY - (defaultCenterY - 65.0f);
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(offsetX + defaultRight, offsetY + defaultCenterY);
            if (Math.abs(scale - 1.0f) > 0.01f) {
                context.getMatrices().scale(scale, scale);
            }
            context.getMatrices().translate(-defaultRight, -defaultCenterY);
            doxaiz$scoreboardPushed = true;

            String st = scoreboard.style.get();
            if (!"Ванильный (Vanilla)".equals(st) && !"Без фона (No Background)".equals(st)) {
                doxaiz$renderCustomScoreboardCard(context, objective, scoreboard, st);
            }
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private void doxaiz$renderCustomScoreboardCard(DrawContext context, net.minecraft.scoreboard.ScoreboardObjective objective, net.doxaiz.hwhelper.module.render.CustomScoreboardModule scoreboard, String style) {
        net.minecraft.scoreboard.Scoreboard scoreboardObj = objective.getScoreboard();
        if (scoreboardObj == null) return;
        java.util.Collection<net.minecraft.scoreboard.ScoreboardEntry> collection = scoreboardObj.getScoreboardEntries(objective);
        if (collection == null || collection.isEmpty()) return;

        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        net.minecraft.client.font.TextRenderer tr = mc.textRenderer;
        int maxW = tr.getWidth(objective.getDisplayName());
        int colonW = tr.getWidth(":");
        int count = 0;

        for (net.minecraft.scoreboard.ScoreboardEntry entry : collection) {
            if (entry.hidden()) continue;
            count++;
            if (count > 15) { count = 15; break; }

            net.minecraft.scoreboard.Team team = scoreboardObj.getScoreHolderTeam(entry.owner());
            net.minecraft.text.Text name = net.minecraft.scoreboard.Team.decorateName(team, net.minecraft.text.Text.literal(entry.owner()));
            int w = tr.getWidth(name);

            if (!scoreboard.hideScores.get()) {
                net.minecraft.scoreboard.number.NumberFormat nf = objective.getNumberFormatOr(net.minecraft.scoreboard.number.StyledNumberFormat.RED);
                net.minecraft.text.MutableText scoreText = entry.formatted(nf);
                int scoreW = tr.getWidth(scoreText);
                if (scoreW > 0) {
                    w += colonW + scoreW;
                }
            }
            if (w > maxW) maxW = w;
        }
        if (count == 0) return;

        int totalTextHeight = count * 9;
        int bottom = context.getScaledWindowHeight() / 2 + totalTextHeight / 3;
        int topY = bottom - totalTextHeight;
        int headerTop = topY - 9 - 1;

        int left = context.getScaledWindowWidth() - maxW - 3;
        int right = context.getScaledWindowWidth() - 3 + 2;

        float padX = 6.0f;
        float padY = 5.0f;
        float cardX = (left - 2) - padX;
        float cardY = headerTop - padY;
        float cardW = (right - (left - 2)) + padX * 2.0f;
        float cardH = (bottom - headerTop) + padY * 2.0f;

        if ("Неон (Neon)".equals(style)) {
            int accent = scoreboard.getResolvedAccent();
            net.doxaiz.hwhelper.render.Render2D.shadow(context, cardX, cardY, cardW, cardH, 8f, 18f, net.doxaiz.hwhelper.util.Colors.withAlpha(accent, 0.40f));
            net.doxaiz.hwhelper.render.Render2D.rect(context, cardX, cardY, cardW, cardH, 8f, 0xEE0B0F18);
            net.doxaiz.hwhelper.render.Render2D.outline(context, cardX, cardY, cardW, cardH, 8f, 1.2f, accent);
            net.doxaiz.hwhelper.render.Render2D.rect(context, cardX + 8f, cardY, cardW - 16f, 1.5f, 0.75f, accent);
        } else if ("Минималистичный (Minimal)".equals(style)) {
            net.doxaiz.hwhelper.render.Render2D.shadow(context, cardX, cardY, cardW, cardH, 6f, 10f, 0x40000000);
            net.doxaiz.hwhelper.render.Render2D.rect(context, cardX, cardY, cardW, cardH, 6f, 0x35000000);
            net.doxaiz.hwhelper.render.Render2D.outline(context, cardX, cardY, cardW, cardH, 6f, 0.8f, 0x14FFFFFF);
        } else {
            // "Стеклянный (Glass)" - Signature Apple Liquid Glass Plate
            int accent = scoreboard.getResolvedAccent();
            net.doxaiz.hwhelper.render.Render2D.shadow(context, cardX, cardY, cardW, cardH, 8f, 16f, 0x90000000);
            net.doxaiz.hwhelper.render.Render2D.rect(context, cardX, cardY, cardW, cardH, 8f, 0xD8121626);
            net.doxaiz.hwhelper.render.Render2D.outline(context, cardX, cardY, cardW, cardH, 8f, 1.2f, net.doxaiz.hwhelper.gui.Theme.BORDER);
            net.doxaiz.hwhelper.render.Render2D.rect(context, cardX + 8f, cardY, cardW - 16f, 1.5f, 0.75f, net.doxaiz.hwhelper.util.Colors.withAlpha(accent, 0.70f));
            // Subtle hairline separator under title
            net.doxaiz.hwhelper.render.Render2D.line(context, cardX + 5f, topY - 1f, cardX + cardW - 5f, topY - 1f, 0x18FFFFFF);
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("TAIL"), require = 0)
    private void svintus$afterRenderScoreboard(DrawContext context, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        if (doxaiz$scoreboardPushed) {
            context.getMatrices().popMatrix();
            doxaiz$scoreboardPushed = false;
        }
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"),
        require = 0
    )
    private void svintus$redirectScoreboardSidebarFill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        net.doxaiz.hwhelper.module.render.CustomScoreboardModule scoreboard = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomScoreboardModule.class);
        if (scoreboard != null && scoreboard.isEnabled()) {
            String st = scoreboard.style.get();
            if ("Стеклянный (Glass)".equals(st) || "Неон (Neon)".equals(st) || "Минималистичный (Minimal)".equals(st) || "Без фона (No Background)".equals(st)) {
                return;
            }
        }
        context.fill(x1, y1, x2, y2, color);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "method_55439",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"),
        require = 0
    )
    private void svintus$redirectScoreboardRowFill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        net.doxaiz.hwhelper.module.render.CustomScoreboardModule scoreboard = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomScoreboardModule.class);
        if (scoreboard != null && scoreboard.isEnabled()) {
            String st = scoreboard.style.get();
            if ("Стеклянный (Glass)".equals(st) || "Неон (Neon)".equals(st) || "Минималистичный (Minimal)".equals(st) || "Без фона (No Background)".equals(st)) {
                return;
            }
        }
        context.fill(x1, y1, x2, y2, color);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "method_55439",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/scoreboard/ScoreboardEntry;formatted(Lnet/minecraft/scoreboard/number/NumberFormat;)Lnet/minecraft/text/MutableText;"),
        require = 0
    )
    private net.minecraft.text.MutableText svintus$hideScoreNumber(net.minecraft.scoreboard.ScoreboardEntry entry, net.minecraft.scoreboard.number.NumberFormat format) {
        net.doxaiz.hwhelper.module.render.CustomScoreboardModule scoreboard = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomScoreboardModule.class);
        if (scoreboard != null && scoreboard.isEnabled() && scoreboard.hideScores.get()) {
            return net.minecraft.text.Text.empty();
        }
        return entry.formatted(format);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "method_55439",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/scoreboard/Team;decorateName(Lnet/minecraft/scoreboard/AbstractTeam;Lnet/minecraft/text/Text;)Lnet/minecraft/text/MutableText;"),
        require = 0
    )
    private net.minecraft.text.MutableText svintus$decorateScoreboardName(net.minecraft.scoreboard.AbstractTeam team, net.minecraft.text.Text name, net.minecraft.scoreboard.Scoreboard scoreboardObj, net.minecraft.scoreboard.number.NumberFormat numberFormat, net.minecraft.scoreboard.ScoreboardEntry scoreboardEntry) {
        net.minecraft.text.MutableText base = net.minecraft.scoreboard.Team.decorateName(team, name);

        net.doxaiz.hwhelper.module.client.StreamerModeModule sm = ModuleManager.get(net.doxaiz.hwhelper.module.client.StreamerModeModule.class);
        if (sm != null && sm.shouldProtectScoreboard()) {
            return net.minecraft.text.Text.literal(sm.replaceName(base.getString()));
        }

        return base;
    }

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$hideVanillaPotionOverlay(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        net.doxaiz.hwhelper.module.hud.PotionsHudModule phm = ModuleManager.get(net.doxaiz.hwhelper.module.hud.PotionsHudModule.class);
        if (phm != null && phm.isEnabled() && phm.hideVanilla.get()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), require = 0)
    private void svintus$beforeRenderHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        net.doxaiz.hwhelper.module.render.CustomHotbarModule chm = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomHotbarModule.class);
        if (chm != null && chm.isEnabled()) {
            chm.renderBackground(context, context.getScaledWindowWidth(), context.getScaledWindowHeight());
        }

        doxaiz$chatLiftPushed = false;
        if (net.doxaiz.hwhelper.module.misc.BetterMinecraftModule.isChatLift()) {
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            if (mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen) {
                context.getMatrices().pushMatrix();
                context.getMatrices().translate(0.0f, -14.0f);
                doxaiz$chatLiftPushed = true;
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "renderHotbar",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"),
        require = 0
    )
    private void svintus$redirectHotbarTextures(DrawContext context, com.mojang.blaze3d.pipeline.RenderPipeline pipeline, net.minecraft.util.Identifier texture, int x, int y, int width, int height) {
        net.doxaiz.hwhelper.module.render.CustomHotbarModule chm = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomHotbarModule.class);
        if (chm != null && chm.isEnabled() && texture != null) {
            String path = texture.getPath();
            if (chm.glowBorder.get() && path.contains("hotbar_selection")) {
                return; // Suppress vanilla harsh white selection square
            }
            if (chm.glassBackground.get() && (path.endsWith("/hotbar") || path.equals("hud/hotbar") || path.contains("hotbar_offhand"))) {
                return; // Suppress vanilla grey hotbar/offhand texture so Apple Liquid Glass renders cleanly
            }
        }
        context.drawGuiTexture(pipeline, texture, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"), require = 0)
    private void svintus$afterRenderHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        net.doxaiz.hwhelper.module.render.CustomHotbarModule chm = ModuleManager.get(net.doxaiz.hwhelper.module.render.CustomHotbarModule.class);
        if (chm != null && chm.isEnabled()) {
            chm.renderOverlay(context, context.getScaledWindowWidth(), context.getScaledWindowHeight());
        }

        // Durability overlay & Lock indicators on hotbar
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.player != null) {
            int midX = context.getScaledWindowWidth() / 2;
            int startX = midX - 91;
            int slotY = context.getScaledWindowHeight() - 22;

            net.doxaiz.hwhelper.module.render.ItemDurabilityOverlayModule idom = ModuleManager.ITEM_DURABILITY_OVERLAY;
            boolean durEnabled = idom != null && idom.isEnabled();

            net.doxaiz.hwhelper.module.misc.LockSlotModule lsm = ModuleManager.LOCK_SLOT;
            boolean lockEnabled = lsm != null && lsm.isEnabled() && lsm.lockIcon.get();

            if (durEnabled || lockEnabled) {
                for (int i = 0; i < 9; i++) {
                    int sx = startX + i * 20 + 3;
                    net.minecraft.item.ItemStack stack = mc.player.getInventory().getStack(i);
                    if (durEnabled && stack != null && !stack.isEmpty()) {
                        idom.renderSlotOverlay(context, stack, sx, slotY + 3, false);
                    }
                    if (lockEnabled && lsm.isSlotLocked(i)) {
                        context.fill(sx, slotY + 16, sx + 3, slotY + 19, 0xCCFF4757);
                    }
                }
            }
        }

        if (doxaiz$chatLiftPushed) {
            context.getMatrices().popMatrix();
            doxaiz$chatLiftPushed = false;
        }
    }
}
