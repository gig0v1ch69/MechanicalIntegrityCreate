package com.gig0v1ch69.mechanicalintegrity.mixin;

import com.gig0v1ch69.mechanicalintegrity.StressMonitor;
import com.gig0v1ch69.mechanicalintegrity.StressMonitor.NetworkSnapshot;
import com.gig0v1ch69.mechanicalintegrity.StressMonitor.State;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the current kinetic network load (stress / capacity) to Create's engineer's
 * goggles tooltip. Runs only on the client rendering path and never throws into Create.
 */
@Mixin(value = KineticBlockEntity.class, remap = false)
public class KineticBlockEntityGoggleMixin {

    @Inject(method = "addToGoggleTooltip(Ljava/util/List;Z)Z", at = @At("RETURN"), remap = false)
    private void mechanicalIntegrity$appendNetworkLoad(List<Component> tooltip, boolean isPlayerSneaking,
                                                       CallbackInfoReturnable<Boolean> cir) {
        try {
            if (!Boolean.TRUE.equals(cir.getReturnValue())) {
                return;
            }
            ModConfig config = ModConfig.INSTANCE;
            if (!config.showStressInGoggles) {
                return;
            }

            KineticBlockEntity self = (KineticBlockEntity) (Object) this;
            Level level = self.getLevel();
            NetworkSnapshot snapshot = StressMonitor.snapshotFor(level, self.network);
            if (snapshot == null) {
                return;
            }

            String percent = Double.isInfinite(snapshot.loadPercent())
                    ? "MAX"
                    : String.format(Locale.ROOT, "%.0f%%", snapshot.loadPercent());
            ChatFormatting loadColor = switch (snapshot.state()) {
                case OVERLOADED -> ChatFormatting.RED;
                case WARNING -> ChatFormatting.YELLOW;
                case OK -> ChatFormatting.GREEN;
            };

            MutableComponent load = Component.literal(percent).withStyle(loadColor)
                    .append(Component.literal(" (" + StressMonitor.formatSu(snapshot.stress())
                                    + " / " + StressMonitor.formatSu(snapshot.capacity()) + " SU)")
                            .withStyle(ChatFormatting.DARK_GRAY));
            MutableComponent line = Component.literal(" ")
                    .append(Component.translatable("tooltip.mechanical_integrity.network_load", load)
                            .withStyle(ChatFormatting.GRAY));

            if (snapshot.state() == State.OVERLOADED) {
                line.append(Component.literal(" ")).append(Component.translatable(
                        "tooltip.mechanical_integrity.overloaded").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            } else if (snapshot.state() == State.WARNING) {
                line.append(Component.literal(" ")).append(Component.translatable(
                        "tooltip.mechanical_integrity.warning").withStyle(ChatFormatting.YELLOW));
            }
            tooltip.add(line);
        } catch (Throwable ignored) {
            // Never break Create's goggle tooltip rendering.
        }
    }
}
