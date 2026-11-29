package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.misc.LockSlotModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void svintus$preventLockedItemDrop(boolean dropEntireStack, CallbackInfoReturnable<Boolean> cir) {
        LockSlotModule lockSlot = ModuleManager.get(LockSlotModule.class);
        if (lockSlot != null && lockSlot.isEnabled()) {
            ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
            if (player.getInventory() != null) {
                int selected = player.getInventory().getSelectedSlot();
                if (lockSlot.isSlotLocked(selected)) {
                    cir.setReturnValue(false);
                    lockSlot.onBlockedDrop(selected);
                }
            }
        }
    }
}
