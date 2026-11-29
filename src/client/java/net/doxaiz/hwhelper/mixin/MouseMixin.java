package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {

    @Inject(method = "onMouseScroll", at = @At("HEAD"), require = 0, cancellable = true)
    private void onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (ModuleManager.ZOOM.isEnabled() && ModuleManager.ZOOM.isActive() && vertical != 0) {
            ModuleManager.ZOOM.onMouseScroll(vertical);
            ci.cancel();
        }
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "updateMouse",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"),
        require = 0
    )
    private void svintus$handleFreeLook(net.minecraft.client.network.ClientPlayerEntity player, double dx, double dy) {
        net.doxaiz.hwhelper.module.render.FreeLookModule freeLook = ModuleManager.get(net.doxaiz.hwhelper.module.render.FreeLookModule.class);
        if (freeLook != null && freeLook.isActive()) {
            freeLook.onMouseDelta(dx, dy);
            return;
        }
        player.changeLookDirection(dx, dy);
    }
}
