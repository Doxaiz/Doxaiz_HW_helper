package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.misc.NameTagsModule;
import net.doxaiz.hwhelper.module.render.CleanViewModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$cancelVanillaPlayerLabel(EntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue commandQueue, CameraRenderState cameraRenderState, CallbackInfo ci) {
        NameTagsModule nameTags = ModuleManager.get(NameTagsModule.class);
        if (nameTags != null && nameTags.isEnabled() && state instanceof PlayerEntityRenderState) {
            ci.cancel();
        }
    }

    @Inject(method = "updateRenderState", at = @At("TAIL"), require = 0)
    private void svintus$noEntityEffects(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        NameTagsModule nameTags = ModuleManager.get(NameTagsModule.class);
        if (nameTags != null && nameTags.isEnabled() && (entity instanceof net.minecraft.entity.player.PlayerEntity || state instanceof PlayerEntityRenderState)) {
            state.displayName = null;
            if (state instanceof PlayerEntityRenderState prs) {
                prs.playerName = null;
            }
        }

        CleanViewModule cleanView = ModuleManager.get(CleanViewModule.class);
        if (cleanView != null && cleanView.isHideEntityFire()) {
            state.onFire = false;
        }
    }
}
