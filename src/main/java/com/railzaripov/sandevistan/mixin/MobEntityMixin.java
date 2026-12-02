package com.railzaripov.sandevistan.mixin;

import com.railzaripov.sandevistan.SandevistanMod;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    /** Run goals/navigation only on the same 35%-rate time slices as movement. */
    @Inject(method = "mobTick", at = @At("HEAD"), cancellable = true)
    private void sandevistan$timeDilateMobAi(CallbackInfo ci) {
        MobEntity mob = (MobEntity) (Object) this;
        if (SandevistanMod.isMobInSlowField(mob)
                && !SandevistanMod.shouldRunSlowedMobStep(mob)) {
            ci.cancel();
        }
    }
}
