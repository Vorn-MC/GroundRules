package dev.vornmc.groundrules.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

object ConfigWriter {
    private val LOGGER = LoggerFactory.getLogger("groundrules/config")
    private val GSON = GsonBuilder().setPrettyPrinting().create()
    private const val RESOURCE = "/groundrules/default-config.json"

    @JvmStatic
    fun writeDefault(path: Path) {
        try {
            Files.createDirectories(path.parent)
            Files.writeString(path, readResource(), StandardCharsets.UTF_8)
            LOGGER.info("Wrote default Ground Rules config to {}", path)
        } catch (exception: Exception) {
            LOGGER.warn("Could not write default Ground Rules config to {}", path, exception)
        }
    }

    @JvmStatic
    fun writePreset(path: Path, preset: Preset) {
        try {
            Files.createDirectories(path.parent)
            val root = JsonParser.parseString(readResource()).asJsonObject
            root.addProperty("preset", preset.id)
            val defaults = if (root.has("defaults") && root.get("defaults").isJsonObject) {
                root.getAsJsonObject("defaults")
            } else {
                JsonObject().also { root.add("defaults", it) }
            }

            val distance = if (defaults.has("distance") && defaults.get("distance").isJsonObject) {
                defaults.getAsJsonObject("distance")
            } else {
                JsonObject().also { defaults.add("distance", it) }
            }
            distance.addProperty("minGapChunks", preset.minGapChunks)
            defaults.add("distance", distance)

            val flatness = if (defaults.has("flatness") && defaults.get("flatness").isJsonObject) {
                defaults.getAsJsonObject("flatness")
            } else {
                JsonObject().also { defaults.add("flatness", it) }
            }
            flatness.addProperty("maxRelief", preset.maxRelief)
            flatness.addProperty("maxSlope", preset.maxSlope)
            defaults.add("flatness", flatness)

            Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8)
            LOGGER.info("Wrote Ground Rules preset {} to {}", preset.id, path)
        } catch (exception: Exception) {
            LOGGER.warn("Could not write Ground Rules preset {} to {}", preset.id, path, exception)
        }
    }

    private fun readResource(): String {
        ConfigWriter::class.java.getResourceAsStream(RESOURCE)?.use { stream ->
            return String(stream.readAllBytes(), StandardCharsets.UTF_8)
        }
        return "{\n  \"enabled\": true,\n  \"preset\": \"balanced\",\n  \"defaults\": {}\n}\n"
    }
}
