package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.SwingAnimationModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void onRenderFirstPersonItemHead(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue nodeCollector, int light, CallbackInfo ci) {
        if (ModuleManager.VIEW_MODEL.isEnabled()) {
            ModuleManager.VIEW_MODEL.applyPosition(matrices, hand);
        }
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"),
        require = 0
    )
    private void onRenderFirstPersonItemModel(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue nodeCollector, int light, CallbackInfo ci) {
        if (ModuleManager.VIEW_MODEL.isEnabled()) {
            ModuleManager.VIEW_MODEL.applyRotationAndScale(matrices, hand);
        }
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderArmHoldingItem(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;IFFLnet/minecraft/util/Arm;)V"),
        require = 0
    )
    private void onRenderFirstPersonArm(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue nodeCollector, int light, CallbackInfo ci) {
        if (ModuleManager.VIEW_MODEL.isEnabled()) {
            ModuleManager.VIEW_MODEL.applyRotationAndScale(matrices, hand);
        }
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true, require = 0)
    private void doxaiz$customSwing(float swingProgress, MatrixStack matrices, int armX, Arm arm, CallbackInfo ci) {
        SwingAnimationModule swing = ModuleManager.get(SwingAnimationModule.class);
        if (swing != null && swing.isEnabled()) {
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            Arm mainArm = mc.player != null ? mc.player.getMainArm() : Arm.RIGHT;
            if (swing.ignoreOffhand.get() && arm != mainArm) {
                return; // Let vanilla swing handle the offhand!
            }
            ci.cancel();
            swing.applySwing(matrices, swingProgress, arm, armX);
        }
    }

    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void doxaiz$cancelVanillaSwingOffset(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        SwingAnimationModule swing = ModuleManager.get(SwingAnimationModule.class);
        if (swing != null && swing.isEnabled()) {
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            Arm mainArm = mc.player != null ? mc.player.getMainArm() : Arm.RIGHT;
            if (swing.ignoreOffhand.get() && arm != mainArm) {
                return;
            }
            ci.cancel();
        }
    }
}
