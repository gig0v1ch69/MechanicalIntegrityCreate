package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class BlockMixin {
    @Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
    private void mechanicalIntegrity$fixGhostBlockDrops(BlockState state, LootParams.Builder params,
                                                        CallbackInfoReturnable<List<ItemStack>> cir) {
        if (ModConfig.INSTANCE.fixAttachments
                && MechanicalIntegrity.isCopycatBlock(state.getBlock())
                && MechanicalIntegrity.isShipDisassembly()) {
            cir.setReturnValue(Collections.emptyList());
        }
    }
}
