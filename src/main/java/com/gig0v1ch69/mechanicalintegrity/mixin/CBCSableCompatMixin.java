package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback.CollisionResult;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "rbasamoyai.createbigcannons.compat.sable.ShellSubLevelImpactCallback", remap = false)
public class CBCSableCompatMixin {

    @Inject(
            method = "sable$onCollision(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lorg/joml/Vector3d;D)Ldev/ryanhcode/sable/api/physics/callback/BlockSubLevelCollisionCallback$CollisionResult;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private void mechanicalIntegrity$fixCBCSableCollision(BlockPos hitPos, BlockPos hitBlock, Vector3d hitVec,
                                                          double hitDistance,
                                                          CallbackInfoReturnable<CollisionResult> cir) {
        if (ModConfig.INSTANCE.fixCBCSableCompat) {
            cir.setReturnValue(CollisionResult.NONE);
        }
    }
}
