package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChainConveyorConnectionPacket.class, remap = false)
public class ChainConveyorConnectionPacketMixin {

    @Shadow
    @Final
    private BlockPos targetPos;

    @Shadow
    @Final
    private boolean connect;

    @Inject(method = "applySettings", at = @At("HEAD"), cancellable = true)
    private void mechanicalIntegrity$verifyConnectionExistsOnDisconnect(ServerPlayer player,
                                                                        ChainConveyorBlockEntity blockEntity,
                                                                        CallbackInfo ci) {
        if (!ModConfig.INSTANCE.fixChainConveyorDupe) {
            return;
        }
        if (!this.connect) {
            BlockPos relativePos = this.targetPos.subtract(blockEntity.getBlockPos());
            if (blockEntity.connections == null || !blockEntity.connections.contains(relativePos)) {
                ci.cancel();
            }
        }
    }
}
