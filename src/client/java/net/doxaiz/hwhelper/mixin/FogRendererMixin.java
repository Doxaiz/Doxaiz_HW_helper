package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.CleanViewModule;
import net.doxaiz.hwhelper.module.render.CustomSkyModule;
import net.doxaiz.hwhelper.module.render.WorldAmbienceModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.AtmosphericFogModifier;
import net.minecraft.client.render.fog.FogData;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(AtmosphericFogModifier.class)
public abstract class FogRendererMixin {

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void svintus$onGetFogColor(ClientWorld world, Camera camera, int viewDistance, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        CustomSkyModule csm = ModuleManager.get(CustomSkyModule.class);
        if (csm != null && csm.isEnabled()) {
            String fm = csm.fogMode.get();
            if ("Под цвет неба".equals(fm) || "Кастомный".equals(fm) || "Неоновая дымка".equals(fm)) {
                cir.setReturnValue(csm.getEffectiveFogColor());
                return;
            }
        }
        WorldAmbienceModule wAmbience = ModuleManager.get(WorldAmbienceModule.class);
        if (wAmbience != null && wAmbience.isEnabled()) {
            String fm = wAmbience.fogMode.get();
            if ("Кастомный".equals(fm) || "Неоновая дымка".equals(fm)) {
                cir.setReturnValue(wAmbience.getEffectiveFogColor());
            }
        }
    }

    @Inject(method = "applyStartEndModifier", at = @At("TAIL"))
    private void svintus$onApplyFog(FogData data, Camera camera, ClientWorld world, float viewDistance, RenderTickCounter tickCounter, CallbackInfo ci) {
        CustomSkyModule csm = ModuleManager.get(CustomSkyModule.class);
        if (csm != null && csm.isEnabled()) {
            String fm = csm.fogMode.get();
            if ("Без тумана".equals(fm)) {
                data.environmentalStart = 999999.0f;
                data.environmentalEnd = 999999.0f;
                data.renderDistanceStart = 999999.0f;
                data.renderDistanceEnd = 999999.0f;
                data.skyEnd = 999999.0f;
                data.cloudEnd = 999999.0f;
                return;
            } else if ("Под цвет неба".equals(fm) || "Кастомный".equals(fm) || "Неоновая дымка".equals(fm)) {
                float dist = csm.fogDistance.get();
                data.environmentalStart = dist * 0.35f;
                data.environmentalEnd = dist;
                data.renderDistanceStart = dist * 0.35f;
                data.renderDistanceEnd = dist;
                return;
            }
        }

        WorldAmbienceModule wAmbience = ModuleManager.get(WorldAmbienceModule.class);
        if (wAmbience != null && wAmbience.isEnabled()) {
            String fm = wAmbience.fogMode.get();
            if ("Без тумана".equals(fm)) {
                data.environmentalStart = 999999.0f;
                data.environmentalEnd = 999999.0f;
                data.renderDistanceStart = 999999.0f;
                data.renderDistanceEnd = 999999.0f;
                data.skyEnd = 999999.0f;
                data.cloudEnd = 999999.0f;
                return;
            } else if ("Под цвет неба".equals(fm) || "Кастомный".equals(fm) || "Неоновая дымка".equals(fm)) {
                float dist = wAmbience.fogDistance.get();
                data.environmentalStart = dist * 0.35f;
                data.environmentalEnd = dist;
                data.renderDistanceStart = dist * 0.35f;
                data.renderDistanceEnd = dist;
                return;
            }
        }

        CleanViewModule cleanView = ModuleManager.get(CleanViewModule.class);
        if (cleanView != null && cleanView.shouldCancelFog(camera.getSubmersionType())) {
            data.environmentalStart = 999999.0f;
            data.environmentalEnd = 999999.0f;
            data.renderDistanceStart = 999999.0f;
            data.renderDistanceEnd = 999999.0f;
            data.skyEnd = 999999.0f;
            data.cloudEnd = 999999.0f;
        }
    }
}
