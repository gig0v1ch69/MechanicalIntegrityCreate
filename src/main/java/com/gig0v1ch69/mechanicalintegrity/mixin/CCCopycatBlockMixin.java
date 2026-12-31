package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.copycatsplus.copycats.foundation.copycat.CCCopycatBlock")
public class CCCopycatBlockMixin {
    @ModifyVariable(method = "onRemove", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private boolean mechanicalIntegrity$fixCopycat(boolean isMoving) {
        return isMoving || (ModConfig.INSTANCE.fixAttachments && MechanicalIntegrity.isShipDisassembly());
    }
}
