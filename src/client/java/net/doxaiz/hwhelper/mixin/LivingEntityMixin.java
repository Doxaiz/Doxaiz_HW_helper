package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.combat.DamageIndicatorModule;
import net.doxaiz.hwhelper.module.render.HitColorModule;
import net.doxaiz.hwhelper.module.render.JumpCirclesModule;
import net.doxaiz.hwhelper.module.sounds.HitSoundsModule;
import net.doxaiz.hwhelper.module.sounds.KillSoundsModule;
import net.doxaiz.hwhelper.module.sounds.TotemPopSoundModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow protected float lastDamageTaken;

    @Inject(method = "jump", at = @At("TAIL"))
    private void svintus$onJump(CallbackInfo ci) {
        if ((Object) this instanceof ClientPlayerEntity player) {
            JumpCirclesModule jumpCircles = ModuleManager.get(JumpCirclesModule.class);
            if (jumpCircles != null && jumpCircles.isEnabled()) {
                jumpCircles.onJump(player);
            }
        }
    }

    @Inject(method = "handleStatus", at = @At("HEAD"))
    private void svintus$onHandleStatus(byte status, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();

        if (status == 3) {
            if (entity == mc.player) {
                net.doxaiz.hwhelper.module.navigation.WaypointsModule.setDeathPos(entity.getBlockPos());
                net.doxaiz.hwhelper.module.navigation.DeathCoordsModule deathCoords = ModuleManager.get(net.doxaiz.hwhelper.module.navigation.DeathCoordsModule.class);
                if (deathCoords != null) deathCoords.recordDeath(entity.getBlockPos());
            }
            if (mc.player != null && entity != mc.player && (entity == mc.player.getAttacking() || entity.squaredDistanceTo(mc.player) <= 64)) {
                KillSoundsModule killSounds = ModuleManager.get(KillSoundsModule.class);
                if (killSounds != null && killSounds.isEnabled()) {
                    killSounds.playKillSound(entity);
                }
            }
        } else if (status == 35) {
            TotemPopSoundModule totemSound = ModuleManager.get(TotemPopSoundModule.class);
            if (totemSound != null && totemSound.isEnabled()) {
                totemSound.playPopSound(entity);
            }
        } else if (status == 30) {
            if (entity == mc.player) {
                net.doxaiz.hwhelper.hud.Notifications.push("🛡 Ваш щит пробит на 5 сек!", true);
                net.doxaiz.hwhelper.util.SoundPreview.play("Стекло", 0.9f, 0.75f);
            } else if (mc.player != null && (entity == mc.player.getAttacking() || entity.squaredDistanceTo(mc.player) <= 64)) {
                String enemyName = entity.getName().getString();
                net.doxaiz.hwhelper.hud.Notifications.push("🛡 Щит пробит: " + enemyName + " (5 сек)", true);
                net.doxaiz.hwhelper.util.SoundPreview.play("Bonk", 0.95f, 1.25f);
            }
        } else if (status == 2 || (status >= 46 && status <= 52)) {
            DamageIndicatorModule damageIndicator = ModuleManager.get(DamageIndicatorModule.class);
            boolean meleeRecently = damageIndicator != null && damageIndicator.isRecentlyAttacked(entity.getId());

            if (!meleeRecently && mc.player != null && entity != mc.player && entity.squaredDistanceTo(mc.player) <= 64) {
                HitSoundsModule hitSounds = ModuleManager.get(HitSoundsModule.class);
                if (hitSounds != null && hitSounds.isEnabled()) {
                    boolean isCrit = mc.player.getVelocity().y < -0.05 && !mc.player.isOnGround();
                    hitSounds.playHitSound(isCrit);
                }
            }
            HitColorModule hitColor = ModuleManager.get(HitColorModule.class);
            if (hitColor != null && hitColor.isEnabled()) {
                hitColor.onEntityHit(entity);
            }
            if (!meleeRecently && damageIndicator != null && damageIndicator.isEnabled() && mc.player != null) {
                if (entity != mc.player && entity.squaredDistanceTo(mc.player) <= 256) {
                    float dmg = this.lastDamageTaken > 0.0f ? this.lastDamageTaken : 1.5f;
                    boolean crit = mc.player.getVelocity().y < -0.05 && !mc.player.isOnGround();
                    Vec3d pos = new Vec3d(entity.getX(), entity.getY(), entity.getZ()).add(
                            (Math.random() - 0.5) * 0.3,
                            entity.getHeight() + 0.35 + Math.random() * 0.15,
                            (Math.random() - 0.5) * 0.3
                    );
                    damageIndicator.addDamage(pos, dmg, crit);
                }
            }
        }
    }
}