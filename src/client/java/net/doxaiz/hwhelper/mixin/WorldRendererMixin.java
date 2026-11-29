package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.BlockOverlayModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Inject(method = "renderTargetBlockOutline", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$cancelVanillaBlockOutline(VertexConsumerProvider.Immediate consumers, MatrixStack matrices, boolean translucent, WorldRenderState state, CallbackInfo ci) {
        BlockOverlayModule blockOverlay = ModuleManager.get(BlockOverlayModule.class);
        if (blockOverlay != null && blockOverlay.isEnabled() && blockOverlay.hideVanillaOutline.get()) {
            ci.cancel();
        }
    }
}
