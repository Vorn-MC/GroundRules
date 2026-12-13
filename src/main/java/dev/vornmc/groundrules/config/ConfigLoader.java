package dev.vornmc.groundrules.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConfigLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("groundrules/config");

    private ConfigLoader() {
    }

    public static GroundRulesConfig load(Path path) {
        try {
            if (!Files.exists(path)) {
                ConfigWriter.writeDefault(path);
            }
            String json = Files.readString(path);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            GroundRulesConfig config = parse(root);
            LOGGER.info("Loaded Ground Rules config from {}", path);
            return config;
        } catch (Exception exception) {
            LOGGER.warn("Could not load Ground Rules config from {}; using defaults", path, exception);
            return GroundRulesConfig.defaultConfig();
        }
    }

    public static GroundRulesConfig parse(JsonObject root) {
        boolean enabled = getBoolean(root, "enabled", true);
        String preset = getString(root, "preset", Preset.BALANCED.id());
        boolean debug = getBoolean(root, "debug", false);
        boolean lateValidation = getBoolean(root, "lateValidation", true);

        StructureRule defaults = StructureRule.base();
        if (root.has("defaults") && root.get("defaults").isJsonObject()) {
            defaults = parsePatch(root.getAsJsonObject("defaults")).apply(defaults);
        }

        Map<String, RulePatch> dimensions = new LinkedHashMap<>();
        if (root.has("dimensions") && root.get("dimensions").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("dimensions").entrySet()) {
                if (entry.getValue().isJsonObject()) {
                    dimensions.put(entry.getKey(), parsePatch(entry.getValue().getAsJsonObject()));
                }
            }
        }

        List<StructureEntry> structures = new ArrayList<>();
        if (root.has("structures") && root.get("structures").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("structures").entrySet()) {
                if (entry.getValue().isJsonObject()) {
                    structures.add(new StructureEntry(
                            StructureSelector.parse(entry.getKey()),
                            parsePatch(entry.getValue().getAsJsonObject())
                    ));
                }
            }
        }

        List<String> tagOrder = new ArrayList<>(GroundRulesConfig.DEFAULT_TAG_ORDER);
        if (root.has("tagOrder") && root.get("tagOrder").isJsonArray()) {
            JsonArray array = root.getAsJsonArray("tagOrder");
            List<String> parsed = new ArrayList<>();
            for (JsonElement element : array) {
                if (element.isJsonPrimitive()) {
                    parsed.add(element.getAsString());
                }
            }
            if (!parsed.isEmpty()) {
                tagOrder = parsed;
            }
        }

        return new GroundRulesConfig(
                enabled,
                preset,
                debug,
                lateValidation,
                defaults.clamped(),
                Map.copyOf(dimensions),
                List.copyOf(structures),
                List.copyOf(tagOrder)
        );
    }

    public static RulePatch parsePatch(JsonObject object) {
        Boolean enabled = getBooleanOrNull(object, "enabled");
        Integer priority = getIntOrNull(object, "priority");
        RulePatch.DistancePatch distance = null;
        RulePatch.FlatnessPatch flatness = null;
        RulePatch.RelocationPatch relocation = null;
        AdaptationPolicy adaptation = null;

        if (object.has("distance") && object.get("distance").isJsonObject()) {
            JsonObject value = object.getAsJsonObject("distance");
            distance = new RulePatch.DistancePatch(
                    getIntOrNull(value, "minGapChunks"),
                    getIntOrNull(value, "minGapBlocks"),
                    getBooleanOrNull(value, "checkVertical")
            );
        }
        if (object.has("flatness") && object.get("flatness").isJsonObject()) {
            JsonObject value = object.getAsJsonObject("flatness");
            flatness = new RulePatch.FlatnessPatch(
                    getBooleanOrNull(value, "enabled"),
                    HeightmapType.parse(getStringOrNull(value, "heightmap"), null),
                    getIntOrNull(value, "sampleStep"),
                    getIntOrNull(value, "footprintRadius"),
                    getIntOrNull(value, "maxRelief"),
                    getDoubleOrNull(value, "maxSlope"),
                    getBooleanOrNull(value, "allowWater"),
                    getBooleanOrNull(value, "allowLava")
            );
        }
        if (object.has("relocation") && object.get("relocation").isJsonObject()) {
            JsonObject value = object.getAsJsonObject("relocation");
            relocation = new RulePatch.RelocationPatch(
                    getBooleanOrNull(value, "enabled"),
                    getIntOrNull(value, "maxRadiusChunks"),
                    getIntOrNull(value, "maxCandidates"),
                    getIntOrNull(value, "coarseStep"),
                    getIntOrNull(value, "refineStep"),
                    getBooleanOrNull(value, "requireBiome")
            );
        }
        if (object.has("adaptation") && object.get("adaptation").isJsonPrimitive()) {
            adaptation = AdaptationPolicy.parse(object.get("adaptation").getAsString(), null);
        }

        return new RulePatch(enabled, priority, distance, flatness, relocation, adaptation);
    }

    private static boolean getBoolean(JsonObject object, String key, boolean fallback) {
        Boolean value = getBooleanOrNull(object, key);
        return value == null ? fallback : value;
    }

    private static String getString(JsonObject object, String key, String fallback) {
        String value = getStringOrNull(object, key);
        return value == null ? fallback : value;
    }

    private static Boolean getBooleanOrNull(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsBoolean() : null;
    }

    private static Integer getIntOrNull(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsInt() : null;
    }

    private static Double getDoubleOrNull(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsDouble() : null;
    }

    private static String getStringOrNull(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : null;
    }
}
