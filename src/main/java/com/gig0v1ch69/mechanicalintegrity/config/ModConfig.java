package com.gig0v1ch69.mechanicalintegrity.config;

import com.gig0v1ch69.mechanicalintegrity.MechanicalIntegrity;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * JSON configuration stored in config/mechanical_integrity.json.
 * Missing fields are filled from defaults, malformed files never overwrite user settings,
 * and the file is written atomically through a temporary file.
 */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path CONFIG_PATH = Path.of("config", "mechanical_integrity.json");

    public static volatile ModConfig INSTANCE = new ModConfig();

    // Dupe protection (Create Dupe Fix compatibility set)
    public boolean fixInventoryBlocks = true;
    public boolean fixBlockPopResource = true;
    public boolean fixAttachments = true;
    public boolean fixTableClothDupe = true;
    public boolean fixChainConveyorDupe = true;
    public boolean fixCBCSableCompat = true;

    // Kinetic network integrity monitor
    public boolean stressMonitorEnabled = true;
    public int stressMonitorIntervalTicks = 100;
    public double stressWarningPercent = 85.0;
    public int stressAlertCooldownSeconds = 60;
    public boolean notifyOperators = true;
    public boolean showStressInGoggles = true;

    // Misc
    public boolean checkForUpdates = true;
    public boolean enableLogging = false;

    public static synchronized boolean load() {
        try {
            if (!Files.exists(CONFIG_PATH)) {
                INSTANCE = new ModConfig();
                return true;
            }

            JsonElement root;
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(reader);
            }
            if (root == null || !root.isJsonObject()) {
                throw new JsonParseException("Root element must be a JSON object");
            }

            // Merge the file over the defaults so that options added in later versions
            // keep their default values when an older config file is loaded.
            JsonObject merged = GSON.toJsonTree(new ModConfig()).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
                if (merged.has(entry.getKey())) {
                    merged.add(entry.getKey(), entry.getValue());
                }
            }

            ModConfig loaded = GSON.fromJson(merged, ModConfig.class);
            if (loaded == null) {
                throw new JsonParseException("Config is empty");
            }
            loaded.sanitize();
            INSTANCE = loaded;
            return true;
        } catch (Exception e) {
            MechanicalIntegrity.LOGGER.error(
                    "[Mechanical Integrity] Failed to load config/mechanical_integrity.json; keeping previous settings and leaving the file untouched: {}",
                    e.getMessage());
            return false;
        }
    }

    public static synchronized boolean save() {
        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = CONFIG_PATH.resolveSibling(CONFIG_PATH.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
            try {
                Files.move(temp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicMoveUnsupported) {
                Files.move(temp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Exception e) {
            MechanicalIntegrity.LOGGER.error(
                    "[Mechanical Integrity] Failed to save config/mechanical_integrity.json: {}", e.getMessage());
            return false;
        }
    }

    private void sanitize() {
        stressMonitorIntervalTicks = Math.max(20, Math.min(72000, stressMonitorIntervalTicks));
        if (!Double.isFinite(stressWarningPercent)) {
            stressWarningPercent = 85.0;
        }
        stressWarningPercent = Math.max(1.0, Math.min(100.0, stressWarningPercent));
        stressAlertCooldownSeconds = Math.max(0, Math.min(86400, stressAlertCooldownSeconds));
    }
}
