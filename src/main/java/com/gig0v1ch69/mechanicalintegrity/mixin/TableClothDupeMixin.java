package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TableClothBlockEntity.class)
public class TableClothDupeMixin {
    @Inject(method = "destroy", at = @At("HEAD"), cancellable = true)
    private void mechanicalIntegrity$preventTableClothDupeOnAssembly(CallbackInfo ci) {
        if (!ModConfig.INSTANCE.fixTableClothDupe) {
            return;
        }
        if (MechanicalIntegrity.isShipDisassembly()) {
            if (ModConfig.INSTANCE.enableLogging) {
                MechanicalIntegrity.LOGGER.info(
                        "Blocked tablecloth/shelf item drop during physical structure assembly or disassembly");
            }
            ci.cancel();
        }
    }
}
