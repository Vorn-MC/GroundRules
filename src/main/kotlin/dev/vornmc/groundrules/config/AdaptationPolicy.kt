package dev.vornmc.groundrules.config

import java.util.Locale

enum class AdaptationPolicy {
    VANILLA,
    REJECT_STEEP,
    FORCE_NONE;

    companion object {
        @JvmStatic
        fun parse(value: String?, fallback: AdaptationPolicy?): AdaptationPolicy? {
            if (value == null) return fallback
            return when (value.trim().uppercase(Locale.ROOT)) {
                "VANILLA" -> VANILLA
                "REJECT_STEEP" -> REJECT_STEEP
                "FORCE_NONE" -> FORCE_NONE
                else -> fallback
            }
        }
    }
}
