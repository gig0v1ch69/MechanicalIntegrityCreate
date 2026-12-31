package com.gig0v1ch69.mechanicalintegrity;

import com.gig0v1ch69.mechanicalintegrity.StressMonitor.NetworkSnapshot;
import com.gig0v1ch69.mechanicalintegrity.StressMonitor.State;
import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Adds the /mechintegrity command for status, config reload, alert reset and
 * kinetic network diagnostics.
 */
public final class MechanicalIntegrityCommand {
    private static final String PREFIX = "command.mechanical_integrity.";

    private MechanicalIntegrityCommand() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("mechintegrity")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(MechanicalIntegrityCommand::showStatus)
                .then(Commands.literal("status")
                        .executes(MechanicalIntegrityCommand::showStatus))
                .then(Commands.literal("reload")
                        .executes(MechanicalIntegrityCommand::reloadConfig))
                .then(Commands.literal("reset")
                        .executes(MechanicalIntegrityCommand::resetAlerts))
                .then(Commands.literal("diagnose")
                        .executes(context -> diagnose(context, 5))
                        .then(Commands.argument("limit", IntegerArgumentType.integer(1, 20))
                                .executes(context -> diagnose(context, IntegerArgumentType.getInteger(context, "limit"))))));
    }

    private static int showStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ModConfig config = ModConfig.INSTANCE;
        List<NetworkSnapshot> networks = StressMonitor.scan(source.getServer());
        long overloaded = networks.stream().filter(s -> s.state() == State.OVERLOADED).count();
        long warning = networks.stream().filter(s -> s.state() == State.WARNING).count();

        source.sendSuccess(() -> Component.translatable(PREFIX + "status.header", MechanicalIntegrity.modVersion())
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        sendNetworksSummary(source, networks.size(), overloaded, warning);

        sendOption(source, "fixInventoryBlocks", config.fixInventoryBlocks);
        sendOption(source, "fixBlockPopResource", config.fixBlockPopResource);
        sendOption(source, "fixAttachments", config.fixAttachments);
        sendOption(source, "fixTableClothDupe", config.fixTableClothDupe);
        sendOption(source, "fixChainConveyorDupe", config.fixChainConveyorDupe);
        sendOption(source, "fixCBCSableCompat", config.fixCBCSableCompat);
        sendOption(source, "stressMonitorEnabled", config.stressMonitorEnabled);
        sendValue(source, "stressMonitorIntervalTicks", String.valueOf(config.stressMonitorIntervalTicks));
        sendValue(source, "stressWarningPercent", String.format(Locale.ROOT, "%.0f", config.stressWarningPercent));
        sendValue(source, "stressAlertCooldownSeconds", String.valueOf(config.stressAlertCooldownSeconds));
        sendOption(source, "notifyOperators", config.notifyOperators);
        sendOption(source, "showStressInGoggles", config.showStressInGoggles);
        sendOption(source, "checkForUpdates", config.checkForUpdates);
        sendOption(source, "enableLogging", config.enableLogging);

        sendIntegration(source, "Copycats+", MechanicalIntegrity.isModLoaded("copycats"));
        sendIntegration(source, "Create Big Cannons", MechanicalIntegrity.isModLoaded("createbigcannons"));
        return 1;
    }

    private static int reloadConfig(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (ModConfig.load()) {
            ModConfig.save();
            StressMonitor.reset();
            source.sendSuccess(() -> Component.translatable(PREFIX + "reload.success")
                    .withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        source.sendFailure(Component.translatable(PREFIX + "reload.failure").withStyle(ChatFormatting.RED));
        return 0;
    }

    private static int resetAlerts(CommandContext<CommandSourceStack> context) {
        StressMonitor.reset();
        context.getSource().sendSuccess(() -> Component.translatable(PREFIX + "reset.success")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int diagnose(CommandContext<CommandSourceStack> context, int limit) {
        CommandSourceStack source = context.getSource();
        List<NetworkSnapshot> networks = StressMonitor.scan(source.getServer());
        long overloaded = networks.stream().filter(s -> s.state() == State.OVERLOADED).count();
        long warning = networks.stream().filter(s -> s.state() == State.WARNING).count();

        sendNetworksSummary(source, networks.size(), overloaded, warning);
        if (networks.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(PREFIX + "diagnose.none")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }

        int shown = Math.min(limit, networks.size());
        for (int i = 0; i < shown; i++) {
            NetworkSnapshot snapshot = networks.get(i);
            ChatFormatting color = switch (snapshot.state()) {
                case OVERLOADED -> ChatFormatting.RED;
                case WARNING -> ChatFormatting.YELLOW;
                case OK -> ChatFormatting.GREEN;
            };
            Component line = Component.literal("[" + snapshot.state().name() + "] ")
                    .withStyle(color, ChatFormatting.BOLD)
                    .append(Component.literal(snapshot.dimension() + " @ " + snapshot.anchor().toShortString()
                            + " | " + snapshot.loadText()
                            + " | members=" + snapshot.members() + ", sources=" + snapshot.sources())
                            .withStyle(ChatFormatting.GRAY));
            source.sendSuccess(() -> line, false);
        }

        if (networks.size() > shown) {
            source.sendSuccess(() -> Component.translatable(PREFIX + "diagnose.too_many", shown, networks.size())
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static void sendNetworksSummary(CommandSourceStack source, int active, long overloaded, long warning) {
        source.sendSuccess(() -> Component.translatable(PREFIX + "networks", active, overloaded, warning)
                .withStyle(ChatFormatting.GRAY), false);
    }

    private static void sendOption(CommandSourceStack source, String name, boolean enabled) {
        source.sendSuccess(() -> Component.literal(name + ": ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(enabled))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)), false);
    }

    private static void sendValue(CommandSourceStack source, String name, String value) {
        source.sendSuccess(() -> Component.literal(name + ": ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(value).withStyle(ChatFormatting.AQUA)), false);
    }

    private static void sendIntegration(CommandSourceStack source, String name, boolean installed) {
        source.sendSuccess(() -> Component.literal(name + ": ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(installed
                                ? "installed (optional integration active)"
                                : "not installed (optional)")
                        .withStyle(installed ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)), false);
    }
}
