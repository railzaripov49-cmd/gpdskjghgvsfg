package com.railzaripov.sandevistan.mixin;

import com.railzaripov.sandevistan.SandevistanMod;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PersistentProjectileEntity.class)
public abstract class PersistentProjectileEntityMixin {
    /**
     * Scale only the displacement passed to Entity.move. Projectile velocity,
     * gravity, drag and age still update normally; the arrow travels more slowly
     * without being frozen or having its velocity exponentially drained.
     */
    @ModifyArg(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V"
        ),
        index = 1
    )
    private Vec3d sandevistan$scaleProjectileDisplacement(Vec3d movement) {
        PersistentProjectileEntity projectile = (PersistentProjectileEntity) (Object) this;
        if (SandevistanMod.shouldSlowProjectile(projectile)) {
            return movement.multiply(SandevistanMod.getTimeScale());
        }
        return movement;
    }
}
