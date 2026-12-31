package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.simibubi.create.content.fluids.drain.ItemDrainBlock;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {ItemDrainBlock.class, KineticBlock.class})
public class InventoryBlockMixin {
    @Inject(method = "onRemove", at = @At("HEAD"), cancellable = true)
    private void mechanicalIntegrity$fixDrainAndArmDrops(BlockState state, Level level, BlockPos pos,
                                                         BlockState newState, boolean moving, CallbackInfo ci) {
        if (ModConfig.INSTANCE.fixInventoryBlocks
                && state.getBlock() != newState.getBlock()
                && MechanicalIntegrity.isShipDisassembly()) {
            level.removeBlockEntity(pos);
            ci.cancel();
        }
    }
}
