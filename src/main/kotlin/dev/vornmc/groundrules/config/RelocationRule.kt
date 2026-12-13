package dev.vornmc.groundrules.config

@JvmRecord
data class RelocationRule(
    val enabled: Boolean,
    val maxRadiusChunks: Int,
    val maxCandidates: Int,
    val coarseStep: Int,
    val refineStep: Int,
    val requireBiome: Boolean
) {
    fun clamped(): RelocationRule = RelocationRule(
        enabled,
        maxRadiusChunks.coerceIn(0, 16),
        maxCandidates.coerceIn(1, 256),
        coarseStep.coerceIn(1, 64),
        refineStep.coerceIn(1, 32),
        requireBiome
    )

    companion object {
        @JvmStatic
        fun defaults(): RelocationRule = RelocationRule(true, 4, 8, 16, 4, true)
    }
}
