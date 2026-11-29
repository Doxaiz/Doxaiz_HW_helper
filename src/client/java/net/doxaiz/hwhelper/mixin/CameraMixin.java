package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.render.FreeLookModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Environment(EnvType.CLIENT)
@Mixin(Camera.class)
public abstract class CameraMixin {

    @ModifyVariable(
        method = "setRotation",
        at = @At("HEAD"),
        ordinal = 0,
        argsOnly = true
    )
    private float svintus$modifyYaw(float yaw) {
        FreeLookModule freeLook = ModuleManager.get(FreeLookModule.class);
        if (freeLook != null && freeLook.isActive()) {
            return freeLook.getFreeYaw();
        }
        return yaw;
    }

    @ModifyVariable(
        method = "setRotation",
        at = @At("HEAD"),
        ordinal = 1,
        argsOnly = true
    )
    private float svintus$modifyPitch(float pitch) {
        FreeLookModule freeLook = ModuleManager.get(FreeLookModule.class);
        if (freeLook != null && freeLook.isActive()) {
            return freeLook.getFreePitch();
        }
        return pitch;
    }
}