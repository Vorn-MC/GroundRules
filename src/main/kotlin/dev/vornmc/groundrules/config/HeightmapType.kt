package dev.vornmc.groundrules.config

import java.util.Locale

enum class HeightmapType {
    WORLD_SURFACE_WG,
    OCEAN_FLOOR_WG;

    companion object {
        @JvmStatic
        fun parse(value: String?, fallback: HeightmapType?): HeightmapType? {
            if (value == null) return fallback
            return when (value.trim().uppercase(Locale.ROOT)) {
                "WORLD_SURFACE_WG" -> WORLD_SURFACE_WG
                "OCEAN_FLOOR_WG" -> OCEAN_FLOOR_WG
                else -> fallback
            }
        }
    }
}
