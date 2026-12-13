package dev.vornmc.groundrules.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigWriter {
    private static final Logger LOGGER = LoggerFactory.getLogger("groundrules/config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String RESOURCE = "/groundrules/default-config.json";

    private ConfigWriter() {
    }

    public static void writeDefault(Path path) {
        try {
            Files.createDirectories(path.getParent());
            String json = readResource();
            Files.writeString(path, json, StandardCharsets.UTF_8);
            LOGGER.info("Wrote default Ground Rules config to {}", path);
        } catch (Exception exception) {
            LOGGER.warn("Could not write default Ground Rules config to {}", path, exception);
        }
    }

    public static void writePreset(Path path, Preset preset) {
        try {
            Files.createDirectories(path.getParent());
            JsonObject root = JsonParser.parseString(readResource()).getAsJsonObject();
            root.addProperty("preset", preset.id());
            JsonObject defaults = root.has("defaults") && root.get("defaults").isJsonObject()
                    ? root.getAsJsonObject("defaults")
                    : new JsonObject();
            root.add("defaults", defaults);

            JsonObject distance = defaults.has("distance") && defaults.get("distance").isJsonObject()
                    ? defaults.getAsJsonObject("distance")
                    : new JsonObject();
            distance.addProperty("minGapChunks", preset.minGapChunks());
            defaults.add("distance", distance);

            JsonObject flatness = defaults.has("flatness") && defaults.get("flatness").isJsonObject()
                    ? defaults.getAsJsonObject("flatness")
                    : new JsonObject();
            flatness.addProperty("maxRelief", preset.maxRelief());
            flatness.addProperty("maxSlope", preset.maxSlope());
            defaults.add("flatness", flatness);

            Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8);
            LOGGER.info("Wrote Ground Rules preset {} to {}", preset.id(), path);
        } catch (Exception exception) {
            LOGGER.warn("Could not write Ground Rules preset {} to {}", preset.id(), path, exception);
        }
    }

    private static String readResource() throws Exception {
        try (InputStream stream = ConfigWriter.class.getResourceAsStream(RESOURCE)) {
            if (stream != null) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return "{\n  \"enabled\": true,\n  \"preset\": \"balanced\",\n  \"defaults\": {}\n}\n";
    }
}
