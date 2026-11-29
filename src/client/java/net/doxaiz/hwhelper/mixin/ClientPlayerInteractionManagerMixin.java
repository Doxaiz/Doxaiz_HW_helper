package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$preventFriendAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (target instanceof net.minecraft.entity.LivingEntity living) {
            net.doxaiz.hwhelper.module.render.HitColorModule hcm = ModuleManager.get(net.doxaiz.hwhelper.module.render.HitColorModule.class);
            if (hcm != null && hcm.isEnabled()) {
                hcm.onEntityHit(living);
            }
            net.doxaiz.hwhelper.module.sounds.HitSoundsModule hsm = ModuleManager.get(net.doxaiz.hwhelper.module.sounds.HitSoundsModule.class);
            if (hsm != null && hsm.isEnabled()) {
                hsm.playHitSound();
            }
            net.doxaiz.hwhelper.module.combat.DamageIndicatorModule dim = ModuleManager.get(net.doxaiz.hwhelper.module.combat.DamageIndicatorModule.class);
            if (dim != null && dim.isEnabled()) {
                dim.recordMeleeHit(living.getId());
                boolean crit = player.getVelocity().y < -0.05 && !player.isOnGround();
                float estDmg = crit ? 6.5f : 4.0f;
                net.minecraft.item.ItemStack weapon = player.getMainHandStack();
                if (weapon != null && !weapon.isEmpty()) {
                    if (weapon.isIn(net.minecraft.registry.tag.ItemTags.SWORDS)) estDmg += 3.0f;
                    else if (weapon.isOf(net.minecraft.item.Items.MACE)) estDmg += 5.0f;
                    else if (weapon.isIn(net.minecraft.registry.tag.ItemTags.AXES)) estDmg += 4.0f;
                }
                net.minecraft.util.math.Vec3d pos = new net.minecraft.util.math.Vec3d(living.getX(), living.getY(), living.getZ()).add(
                        (Math.random() - 0.5) * 0.3,
                        living.getHeight() + 0.35 + Math.random() * 0.15,
                        (Math.random() - 0.5) * 0.3
                );
                dim.addDamage(pos, estDmg, crit);
            }
        }
    }
}