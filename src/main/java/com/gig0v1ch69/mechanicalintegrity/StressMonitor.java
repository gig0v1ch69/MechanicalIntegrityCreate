package com.gig0v1ch69.mechanicalintegrity;

import com.gig0v1ch69.mechanicalintegrity.config.ModConfig;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.TorquePropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Monitors Create kinetic networks on the server and reports networks that are close to
 * or above their stress capacity. Also provides read-only access to network load for the
 * client-side engineer's goggles tooltip.
 */
public final class StressMonitor {

    public enum State {
        OK,
        WARNING,
        OVERLOADED
    }

    public record NetworkSnapshot(ResourceLocation dimension, long networkId, BlockPos anchor,
                                  float stress, float capacity, int members, int sources,
                                  double loadPercent, State state) {
        public String key() {
            return dimension + ":" + networkId;
        }

        public String loadText() {
            String percent = Double.isInfinite(loadPercent)
                    ? "MAX"
                    : String.format(Locale.ROOT, "%.0f%%", loadPercent);
            return percent + " (" + formatSu(stress) + " / " + formatSu(capacity) + " SU)";
        }
    }

    private record AlertRecord(State state, long lastAlertTick, long lastSeenTick) {
    }

    private static final Map<String, AlertRecord> ALERTS = new HashMap<>();
    private static Field networksField;
    private static boolean networksFieldFailed;
    private static long lastScanTick = -1L;

    private StressMonitor() {
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        reset();
    }

    public static void reset() {
        ALERTS.clear();
        lastScanTick = -1L;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        ModConfig config = ModConfig.INSTANCE;
        if (!config.stressMonitorEnabled) {
            return;
        }

        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        int interval = Math.max(20, config.stressMonitorIntervalTicks);
        if (lastScanTick >= 0 && now - lastScanTick < interval) {
            return;
        }
        lastScanTick = now;

        try {
            evaluate(server, config, now);
        } catch (Throwable t) {
            MechanicalIntegrity.LOGGER.error("[Mechanical Integrity] Kinetic network monitor error: {}", t.toString());
        }
    }

    /**
     * Scans all loaded server levels and returns active kinetic networks sorted by load
     * (highest first). Idle networks without stress or capacity are omitted.
     */
    public static List<NetworkSnapshot> scan(MinecraftServer server) {
        List<NetworkSnapshot> result = new ArrayList<>();
        if (server == null) {
            return result;
        }
        Map<LevelAccessor, Map<Long, KineticNetwork>> all = networksMap();
        if (all == null) {
            return result;
        }

        double warningPercent = ModConfig.INSTANCE.stressWarningPercent;
        for (ServerLevel level : server.getAllLevels()) {
            Map<Long, KineticNetwork> networks = all.get(level);
            if (networks == null || networks.isEmpty()) {
                continue;
            }

            List<KineticNetwork> values;
            try {
                values = new ArrayList<>(networks.values());
            } catch (Throwable t) {
                continue;
            }

            ResourceLocation dimension = level.dimension().location();
            for (KineticNetwork network : values) {
                if (network == null) {
                    continue;
                }
                NetworkSnapshot snapshot = snapshotOf(network, dimension, warningPercent);
                if (snapshot != null) {
                    result.add(snapshot);
                }
            }
        }

        result.sort(Comparator
                .comparingDouble(NetworkSnapshot::loadPercent)
                .reversed()
                .thenComparing(s -> s.dimension().toString())
                .thenComparingLong(NetworkSnapshot::networkId));
        return result;
    }

    /**
     * Looks up a single network on any side (used by the client-side goggles tooltip).
     */
    public static NetworkSnapshot snapshotFor(LevelAccessor level, Long networkId) {
        if (level == null || networkId == null) {
            return null;
        }
        try {
            Map<LevelAccessor, Map<Long, KineticNetwork>> all = networksMap();
            if (all == null) {
                return null;
            }
            Map<Long, KineticNetwork> networks = all.get(level);
            if (networks == null) {
                return null;
            }
            KineticNetwork network = networks.get(networkId);
            if (network == null) {
                return null;
            }
            ResourceLocation dimension = level instanceof Level realLevel
                    ? realLevel.dimension().location()
                    : ResourceLocation.withDefaultNamespace("unknown");
            return snapshotOf(network, dimension, ModConfig.INSTANCE.stressWarningPercent);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String formatSu(float value) {
        if (Math.abs(value - Math.rint(value)) < 0.05f) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static NetworkSnapshot snapshotOf(KineticNetwork network, ResourceLocation dimension, double warningPercent) {
        float capacity;
        float stress;
        try {
            capacity = network.calculateCapacity();
            stress = network.calculateStress();
        } catch (Throwable t) {
            return null;
        }

        if (!Float.isFinite(capacity) || !Float.isFinite(stress)) {
            return null;
        }
        if (capacity <= 0 && stress <= 0) {
            return null;
        }

        double loadPercent = capacity > 0
                ? (stress / capacity) * 100.0
                : (stress > 0 ? Double.POSITIVE_INFINITY : 0.0);
        boolean overloaded = stress > capacity && stress > 0;
        State state = overloaded
                ? State.OVERLOADED
                : (capacity > 0 && loadPercent >= warningPercent ? State.WARNING : State.OK);

        BlockPos anchor = null;
        try {
            for (KineticBlockEntity source : network.sources.keySet()) {
                if (source != null) {
                    anchor = source.getBlockPos();
                    break;
                }
            }
            if (anchor == null) {
                for (KineticBlockEntity member : network.members.keySet()) {
                    if (member != null) {
                        anchor = member.getBlockPos();
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Anchor is only used for read-only reporting.
        }
        if (anchor == null) {
            anchor = BlockPos.ZERO;
        }

        long id = network.id != null ? network.id : 0L;
        return new NetworkSnapshot(dimension, id, anchor.immutable(), stress, capacity,
                network.members.size(), network.sources.size(), loadPercent, state);
    }

    private static void evaluate(MinecraftServer server, ModConfig config, long now) {
        List<NetworkSnapshot> snapshots = scan(server);
        long cooldownTicks = Math.max(0, config.stressAlertCooldownSeconds) * 20L;
        Set<String> seen = new HashSet<>();

        for (NetworkSnapshot snapshot : snapshots) {
            String key = snapshot.key();
            seen.add(key);
            AlertRecord previous = ALERTS.get(key);

            if (snapshot.state() == State.OK) {
                if (previous != null && previous.state != State.OK) {
                    ALERTS.put(key, new AlertRecord(State.OK, previous.lastAlertTick, now));
                    String loadText = snapshot.loadText();
                    MechanicalIntegrity.LOGGER.info(
                            "[Mechanical Integrity] Kinetic network recovered in {} at {}: {}",
                            snapshot.dimension(), snapshot.anchor().toShortString(), loadText);
                    if (config.notifyOperators) {
                        notifyOperators(server, Component.translatable(
                                "alert.mechanical_integrity.recovered",
                                snapshot.dimension().toString(),
                                snapshot.anchor().toShortString(),
                                loadText).withStyle(ChatFormatting.GREEN));
                    }
                } else {
                    long lastAlert = previous != null ? previous.lastAlertTick : 0L;
                    ALERTS.put(key, new AlertRecord(State.OK, lastAlert, now));
                }
                continue;
            }

            boolean shouldAlert;
            if (previous == null) {
                shouldAlert = true;
            } else if (snapshot.state() == State.OVERLOADED && previous.state != State.OVERLOADED) {
                // Escalation from warning (or recovery) to overload is always reported immediately.
                shouldAlert = true;
            } else if (snapshot.state() == State.WARNING && previous.state == State.OVERLOADED) {
                // Downgrade from overload to warning is not an emergency; do not spam.
                shouldAlert = false;
            } else if (snapshot.state() != previous.state) {
                // Fresh entry into WARNING or re-entry into OVERLOADED after a previous alert.
                shouldAlert = previous.lastAlertTick == 0L || cooldownTicks <= 0
                        || now - previous.lastAlertTick >= cooldownTicks;
            } else {
                shouldAlert = previous.lastAlertTick == 0L || cooldownTicks <= 0
                        || now - previous.lastAlertTick >= cooldownTicks;
            }

            if (!shouldAlert) {
                long lastAlert = previous != null ? previous.lastAlertTick : 0L;
                ALERTS.put(key, new AlertRecord(snapshot.state(), lastAlert, now));
                continue;
            }

            ALERTS.put(key, new AlertRecord(snapshot.state(), now, now));
            emitAlert(server, config, snapshot);
        }

        // Forget networks that have been gone for a while so alert history stays small.
        long keepTicks = Math.max(600L, cooldownTicks * 2L);
        ALERTS.entrySet().removeIf(entry -> !seen.contains(entry.getKey())
                && now - entry.getValue().lastSeenTick > keepTicks);
    }

    private static void emitAlert(MinecraftServer server, ModConfig config, NetworkSnapshot snapshot) {
        String loadText = snapshot.loadText();
        String dimension = snapshot.dimension().toString();
        String anchor = snapshot.anchor().toShortString();

        if (snapshot.state() == State.OVERLOADED) {
            MechanicalIntegrity.LOGGER.warn(
                    "[Mechanical Integrity] Kinetic network overloaded in {} at {}: {} (members={}, sources={})",
                    dimension, anchor, loadText, snapshot.members(), snapshot.sources());
            if (config.notifyOperators) {
                notifyOperators(server, Component.translatable(
                        "alert.mechanical_integrity.overloaded", dimension, anchor, loadText)
                        .withStyle(ChatFormatting.RED));
            }
        } else {
            MechanicalIntegrity.LOGGER.info(
                    "[Mechanical Integrity] High load on kinetic network in {} at {}: {} (members={}, sources={})",
                    dimension, anchor, loadText, snapshot.members(), snapshot.sources());
            if (config.notifyOperators) {
                notifyOperators(server, Component.translatable(
                        "alert.mechanical_integrity.warning", dimension, anchor, loadText)
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private static void notifyOperators(MinecraftServer server, Component message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasPermissions(Commands.LEVEL_GAMEMASTERS)) {
                player.sendSystemMessage(message);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<LevelAccessor, Map<Long, KineticNetwork>> networksMap() {
        if (networksFieldFailed) {
            return null;
        }
        try {
            if (networksField == null) {
                Field field = TorquePropagator.class.getDeclaredField("networks");
                field.setAccessible(true);
                networksField = field;
            }
            return (Map<LevelAccessor, Map<Long, KineticNetwork>>) networksField.get(null);
        } catch (Throwable t) {
            networksFieldFailed = true;
            MechanicalIntegrity.LOGGER.warn(
                    "[Mechanical Integrity] Unable to access Create kinetic networks; stress monitoring is unavailable: {}",
                    t.toString());
            return null;
        }
    }
}
