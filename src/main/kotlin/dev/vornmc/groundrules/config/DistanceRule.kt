package dev.vornmc.groundrules.config

@JvmRecord
data class DistanceRule(val minGapChunks: Int, val minGapBlocks: Int, val checkVertical: Boolean) {
    fun clamped(): DistanceRule = DistanceRule(
        minGapChunks.coerceIn(0, 64),
        minGapBlocks.coerceIn(0, 512),
        checkVertical
    )

    companion object {
        @JvmStatic
        fun defaults(): DistanceRule = DistanceRule(4, 64, false)
    }
}
