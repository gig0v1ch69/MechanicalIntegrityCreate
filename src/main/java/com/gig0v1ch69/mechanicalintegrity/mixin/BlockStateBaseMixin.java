package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void mechanicalIntegrity$overrideCanSurvive(LevelReader level, BlockPos pos,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.INSTANCE.fixAttachments && MechanicalIntegrity.isShipDisassembly()) {
            cir.setReturnValue(true);
        }
    }
}
