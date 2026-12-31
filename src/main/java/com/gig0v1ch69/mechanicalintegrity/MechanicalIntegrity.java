package com.gig0v1ch69.mechanicalintegrity;

import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(MechanicalIntegrity.MOD_ID)
public class MechanicalIntegrity {

    public static final String MOD_ID = "mechanical_integrity";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final String COPYCAT_BLOCK_CLASS = "com.copycatsplus.copycats.foundation.copycat.CCCopycatBlock";
    private static Class<?> copycatBlockClass;
    private static boolean copycatClassResolved;

    public MechanicalIntegrity(IEventBus modEventBus) {
        if (ModConfig.load()) {
            ModConfig.save();
        } else {
            LOGGER.warn("[Mechanical Integrity] Using default settings; config/mechanical_integrity.json was left untouched.");
        }

        NeoForge.EVENT_BUS.addListener(MechanicalIntegrityCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(StressMonitor::onServerTick);
        NeoForge.EVENT_BUS.addListener(StressMonitor::onServerStopped);

        if (ModConfig.INSTANCE.checkForUpdates) {
            UpdateChecker.checkForUpdates();
        }

        LOGGER.info("[Mechanical Integrity] Loaded version {}", modVersion());
    }

    public static String modVersion() {
        return ModList.get()
                .getModContainerById(MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    public static boolean isModLoaded(String modId) {
        try {
            return ModList.get().isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * True while Sable/Aeronautics is assembling or disassembling a physical structure.
     * These code paths run on the server thread that called into the physics mod.
     */
    public static boolean isShipDisassembly() {
        for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
            String className = element.getClassName();
            if (className.contains("sable") || className.contains("aeronautics")
                    || className.contains("simulated") || className.contains("valkyrienskies")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether the block is a Copycats+ copycat block without requiring
     * Copycats+ to be installed. When Copycats+ is absent, this always returns false.
     */
    public static boolean isCopycatBlock(Block block) {
        if (!copycatClassResolved) {
            copycatClassResolved = true;
            try {
                copycatBlockClass = Class.forName(COPYCAT_BLOCK_CLASS, false, MechanicalIntegrity.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                copycatBlockClass = null;
            }
        }
        return copycatBlockClass != null && copycatBlockClass.isInstance(block);
    }
}
