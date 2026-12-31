package com.gig0v1ch69.mechanicalintegrity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Checks the Modrinth project for newer release versions and notifies joining players
 * when an update is available.
 */
@EventBusSubscriber(modid = MechanicalIntegrity.MOD_ID)
public class UpdateChecker {
    private static final String MODRINTH_SLUG = "mechanical-integrity-create";
    private static final String MODRINTH_API_URL = "https://api.modrinth.com/v2/project/" + MODRINTH_SLUG + "/version";
    private static final String MODRINTH_PAGE_URL = "https://modrinth.com/mod/" + MODRINTH_SLUG;

    private static volatile String latestVersion = null;
    private static volatile boolean updateAvailable = false;

    public static void checkForUpdates() {
        Thread thread = new Thread(() -> {
            try {
                String currentVersion = MechanicalIntegrity.modVersion();
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(MODRINTH_API_URL))
                        .header("User-Agent", "MechanicalIntegrity/" + currentVersion)
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonArray versions = JsonParser.parseString(response.body()).getAsJsonArray();
                    String newest = null;
                    for (JsonElement element : versions) {
                        JsonObject object = element.getAsJsonObject();
                        if ("release".equals(object.get("version_type").getAsString())) {
                            newest = object.get("version_number").getAsString();
                            break;
                        }
                    }
                    latestVersion = newest;
                    if (newest != null && compareVersions(currentVersion, newest) < 0) {
                        updateAvailable = true;
                        MechanicalIntegrity.LOGGER.warn(
                                "[Mechanical Integrity] Update available: {} (current: {})", newest, currentVersion);
                        MechanicalIntegrity.LOGGER.warn("[Mechanical Integrity] Download: {}", MODRINTH_PAGE_URL);
                    }
                } else if (response.statusCode() != 404) {
                    MechanicalIntegrity.LOGGER.debug(
                            "[Mechanical Integrity] Update check returned HTTP {}", response.statusCode());
                }
            } catch (Exception e) {
                MechanicalIntegrity.LOGGER.debug(
                        "[Mechanical Integrity] Could not check for updates: {}", e.getMessage());
            }
        }, "MechanicalIntegrity-UpdateChecker");
        thread.setDaemon(true);
        thread.start();
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!updateAvailable || latestVersion == null) {
            return;
        }

        MutableComponent message = Component.translatable(
                        "update.mechanical_integrity.available", latestVersion, MechanicalIntegrity.modVersion())
                .withStyle(ChatFormatting.GOLD);
        MutableComponent link = Component.translatable("update.mechanical_integrity.download")
                .withStyle(Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, MODRINTH_PAGE_URL)));

        event.getEntity().sendSystemMessage(message);
        event.getEntity().sendSystemMessage(link);
    }

    private static int compareVersions(String current, String latest) {
        java.util.List<Integer> currentNumbers = numericParts(current);
        java.util.List<Integer> latestNumbers = numericParts(latest);
        int maxLength = Math.max(currentNumbers.size(), latestNumbers.size());
        for (int i = 0; i < maxLength; i++) {
            int c = i < currentNumbers.size() ? currentNumbers.get(i) : 0;
            int l = i < latestNumbers.size() ? latestNumbers.get(i) : 0;
            if (c != l) {
                return Integer.compare(c, l);
            }
        }
        return Integer.compare(prereleaseRank(current), prereleaseRank(latest));
    }

    private static java.util.List<Integer> numericParts(String version) {
        java.util.List<Integer> parts = new java.util.ArrayList<>();
        for (String segment : version.split("-")) {
            if (segment.isEmpty() || !Character.isDigit(segment.charAt(0))) {
                break;
            }
            for (String piece : segment.split("\\.")) {
                try {
                    parts.add(Integer.parseInt(piece));
                } catch (NumberFormatException e) {
                    parts.add(0);
                }
            }
        }
        return parts;
    }

    private static int prereleaseRank(String version) {
        String lower = version.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith("-alpha") || lower.contains("-alpha.")) {
            return 0;
        }
        if (lower.endsWith("-beta") || lower.contains("-beta.")) {
            return 1;
        }
        if (lower.endsWith("-rc") || lower.contains("-rc.")) {
            return 2;
        }
        return 3;
    }
}
