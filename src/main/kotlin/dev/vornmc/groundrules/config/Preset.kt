package dev.vornmc.groundrules.config

import java.util.Locale

enum class Preset(
    @get:JvmName("id") val id: String,
    @get:JvmName("minGapChunks") val minGapChunks: Int,
    @get:JvmName("maxRelief") val maxRelief: Int,
    @get:JvmName("maxSlope") val maxSlope: Double
) {
    LIGHT("light", 3, 5, 1.0),
    BALANCED("balanced", 4, 3, 0.75),
    STRICT("strict", 6, 2, 0.5);

    companion object {
        @JvmStatic
        fun parse(value: String?, fallback: Preset?): Preset? {
            if (value == null) return fallback
            val normalized = value.trim().lowercase(Locale.ROOT)
            return entries.firstOrNull { it.id == normalized } ?: fallback
        }
    }
}
