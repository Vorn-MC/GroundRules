package dev.vornmc.groundrules.config

@JvmRecord
data class FlatnessRule(
    val enabled: Boolean,
    val heightmap: HeightmapType?,
    val sampleStep: Int,
    val footprintRadius: Int,
    val maxRelief: Int,
    val maxSlope: Double,
    val allowWater: Boolean,
    val allowLava: Boolean
) {
    fun clamped(): FlatnessRule = FlatnessRule(
        enabled,
        heightmap ?: HeightmapType.WORLD_SURFACE_WG,
        sampleStep.coerceIn(1, 32),
        footprintRadius.coerceIn(1, 128),
        maxRelief.coerceIn(0, 256),
        maxSlope.coerceIn(0.0, 10.0),
        allowWater,
        allowLava
    )

    fun isStricterThan(other: FlatnessRule): Boolean =
        maxRelief < other.maxRelief || maxSlope < other.maxSlope

    companion object {
        @JvmStatic
        fun defaults(): FlatnessRule = FlatnessRule(
            true, HeightmapType.WORLD_SURFACE_WG, 4, 16, 3, 0.75, false, false
        )
    }
}
