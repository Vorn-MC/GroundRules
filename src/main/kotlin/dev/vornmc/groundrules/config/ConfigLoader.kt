package dev.vornmc.groundrules.config

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path

object ConfigLoader {
    private val LOGGER = LoggerFactory.getLogger("groundrules/config")

    @JvmStatic
    fun load(path: Path): GroundRulesConfig {
        return try {
            if (!Files.exists(path)) {
                ConfigWriter.writeDefault(path)
            }
            val json = Files.readString(path)
            val root = JsonParser.parseString(json).asJsonObject
            val config = parse(root)
            LOGGER.info("Loaded Ground Rules config from {}", path)
            config
        } catch (exception: Exception) {
            LOGGER.warn("Could not load Ground Rules config from {}; using defaults", path, exception)
            GroundRulesConfig.defaultConfig()
        }
    }

    @JvmStatic
    fun parse(root: JsonObject): GroundRulesConfig {
        val enabled = getBoolean(root, "enabled", true)
        val preset = getString(root, "preset", Preset.BALANCED.id)
        val debug = getBoolean(root, "debug", false)
        val lateValidation = getBoolean(root, "lateValidation", true)

        var defaults = StructureRule.base()
        if (root.has("defaults") && root.get("defaults").isJsonObject) {
            defaults = parsePatch(root.getAsJsonObject("defaults")).apply(defaults)
        }

        val dimensions = linkedMapOf<String, RulePatch>()
        if (root.has("dimensions") && root.get("dimensions").isJsonObject) {
            for ((key, value) in root.getAsJsonObject("dimensions").entrySet()) {
                if (value.isJsonObject) {
                    dimensions[key] = parsePatch(value.asJsonObject)
                }
            }
        }

        val structures = mutableListOf<StructureEntry>()
        if (root.has("structures") && root.get("structures").isJsonObject) {
            for ((key, value) in root.getAsJsonObject("structures").entrySet()) {
                if (value.isJsonObject) {
                    structures.add(
                        StructureEntry(
                            StructureSelector.parse(key),
                            parsePatch(value.asJsonObject)
                        )
                    )
                }
            }
        }

        var tagOrder = GroundRulesConfig.DEFAULT_TAG_ORDER
        if (root.has("tagOrder") && root.get("tagOrder").isJsonArray) {
            val array = root.getAsJsonArray("tagOrder")
            val parsed = mutableListOf<String>()
            for (element in array) {
                if (element.isJsonPrimitive) {
                    parsed.add(element.asString)
                }
            }
            if (parsed.isNotEmpty()) {
                tagOrder = parsed
            }
        }

        return GroundRulesConfig(
            enabled,
            preset,
            debug,
            lateValidation,
            defaults.clamped(),
            dimensions.toMap(),
            structures.toList(),
            tagOrder.toList()
        )
    }

    @JvmStatic
    fun parsePatch(objectValue: JsonObject): RulePatch {
        val enabled = getBooleanOrNull(objectValue, "enabled")
        val priority = getIntOrNull(objectValue, "priority")
        var distance: RulePatch.DistancePatch? = null
        var flatness: RulePatch.FlatnessPatch? = null
        var relocation: RulePatch.RelocationPatch? = null
        var adaptation: AdaptationPolicy? = null

        if (objectValue.has("distance") && objectValue.get("distance").isJsonObject) {
            val value = objectValue.getAsJsonObject("distance")
            distance = RulePatch.DistancePatch(
                getIntOrNull(value, "minGapChunks"),
                getIntOrNull(value, "minGapBlocks"),
                getBooleanOrNull(value, "checkVertical")
            )
        }
        if (objectValue.has("flatness") && objectValue.get("flatness").isJsonObject) {
            val value = objectValue.getAsJsonObject("flatness")
            flatness = RulePatch.FlatnessPatch(
                getBooleanOrNull(value, "enabled"),
                HeightmapType.parse(getStringOrNull(value, "heightmap"), null),
                getIntOrNull(value, "sampleStep"),
                getIntOrNull(value, "footprintRadius"),
                getIntOrNull(value, "maxRelief"),
                getDoubleOrNull(value, "maxSlope"),
                getBooleanOrNull(value, "allowWater"),
                getBooleanOrNull(value, "allowLava")
            )
        }
        if (objectValue.has("relocation") && objectValue.get("relocation").isJsonObject) {
            val value = objectValue.getAsJsonObject("relocation")
            relocation = RulePatch.RelocationPatch(
                getBooleanOrNull(value, "enabled"),
                getIntOrNull(value, "maxRadiusChunks"),
                getIntOrNull(value, "maxCandidates"),
                getIntOrNull(value, "coarseStep"),
                getIntOrNull(value, "refineStep"),
                getBooleanOrNull(value, "requireBiome")
            )
        }
        if (objectValue.has("adaptation") && objectValue.get("adaptation").isJsonPrimitive) {
            adaptation = AdaptationPolicy.parse(objectValue.get("adaptation").asString, null)
        }

        return RulePatch(enabled, priority, distance, flatness, relocation, adaptation)
    }

    private fun getBoolean(objectValue: JsonObject, key: String, fallback: Boolean): Boolean =
        getBooleanOrNull(objectValue, key) ?: fallback

    private fun getString(objectValue: JsonObject, key: String, fallback: String): String =
        getStringOrNull(objectValue, key) ?: fallback

    private fun getBooleanOrNull(objectValue: JsonObject, key: String): Boolean? =
        if (objectValue.has(key) && objectValue.get(key).isJsonPrimitive) {
            objectValue.get(key).asBoolean
        } else {
            null
        }

    private fun getIntOrNull(objectValue: JsonObject, key: String): Int? =
        if (objectValue.has(key) && objectValue.get(key).isJsonPrimitive) {
            objectValue.get(key).asInt
        } else {
            null
        }

    private fun getDoubleOrNull(objectValue: JsonObject, key: String): Double? =
        if (objectValue.has(key) && objectValue.get(key).isJsonPrimitive) {
            objectValue.get(key).asDouble
        } else {
            null
        }

    private fun getStringOrNull(objectValue: JsonObject, key: String): String? =
        if (objectValue.has(key) && objectValue.get(key).isJsonPrimitive) {
            objectValue.get(key).asString
        } else {
            null
        }
}
