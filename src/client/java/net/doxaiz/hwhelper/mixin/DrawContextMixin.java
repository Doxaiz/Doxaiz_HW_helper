package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

    @Inject(method = "drawItemBar", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$cancelVanillaItemBar(ItemStack stack, int x, int y, CallbackInfo ci) {
        if (ModuleManager.ITEM_DURABILITY_OVERLAY.isEnabled()) {
            ci.cancel();
        }
    }
}
