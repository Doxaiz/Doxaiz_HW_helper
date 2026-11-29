package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @org.spongepowered.asm.mixin.Unique
    private static final org.joml.Matrix4f doxaiz$reusableProj = new org.joml.Matrix4f();

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void onTiltViewWhenHurt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (ModuleManager.CLEAN_VIEW.isEnabled()) {
            float intensity = ModuleManager.CLEAN_VIEW.getEffectiveHurtCamIntensity();
            if (intensity <= 0.01f) {
                ci.cancel();
            } else if (intensity < 0.99f) {
                matrices.scale(intensity, intensity, intensity);
            }
        }
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (ModuleManager.AUTO_SPRINT.isEnabled() && ModuleManager.AUTO_SPRINT.staticFov.get()) {
            net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
            if (client != null && client.options != null) {
                cir.setReturnValue((float) client.options.getFov().getValue().intValue());
            }
        }
        if (ModuleManager.ZOOM.isEnabled()) {
            float multiplier = (float) ModuleManager.ZOOM.getFovMultiplier();
            if (Math.abs(multiplier - 1.0f) > 0.001f) {
                cir.setReturnValue(cir.getReturnValue() * multiplier);
            }
        }
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true, require = 0)
    private void onGetBasicProjectionMatrix(float fov, CallbackInfoReturnable<org.joml.Matrix4f> cir) {
        if (ModuleManager.ASPECT_SIZE.isEnabled()) {
            org.joml.Matrix4f matrix = cir.getReturnValue();
            if (matrix != null) {
                net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                if (client != null && client.getWindow() != null) {
                    int fbW = client.getWindow().getFramebufferWidth();
                    int fbH = client.getWindow().getFramebufferHeight();
                    if (fbW > 0 && fbH > 0) {
                        float defaultAspect = (float) fbW / (float) fbH;
                        float targetAspect = ModuleManager.ASPECT_SIZE.getAspectRatio(defaultAspect);
                        if (targetAspect > 0.01f && Math.abs(defaultAspect - targetAspect) > 0.01f) {
                            float rawScaleX = defaultAspect / targetAspect;
                            float str = ModuleManager.ASPECT_SIZE.strength.getFloat();
                            float scaleX = 1.0f + (rawScaleX - 1.0f) * str;
                            doxaiz$reusableProj.set(matrix);
                            doxaiz$reusableProj.scale(scaleX, 1.0f, 1.0f);
                            cir.setReturnValue(doxaiz$reusableProj);
                        }
                    }
                }
            }
        }
    }
}
