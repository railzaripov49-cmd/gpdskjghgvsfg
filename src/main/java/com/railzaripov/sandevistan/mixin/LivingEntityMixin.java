package com.railzaripov.sandevistan.mixin;

import com.railzaripov.sandevistan.SandevistanMod;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Slow only the mob's movement/animation step. LivingEntity.tick itself is
     * never cancelled, so hurtTime, invulnerability frames and damage handling
     * keep advancing at the normal server rate.
     */
    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void sandevistan$timeDilateMobMovement(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof MobEntity mob
                && SandevistanMod.isMobInSlowField(mob)
                && !SandevistanMod.shouldRunSlowedMobStep(mob)) {
            ci.cancel();
        }
    }
}
