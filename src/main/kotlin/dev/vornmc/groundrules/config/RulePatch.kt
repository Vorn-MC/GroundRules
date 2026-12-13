package dev.vornmc.groundrules.config

@JvmRecord
data class RulePatch(
    val enabled: Boolean?,
    val priority: Int?,
    val distance: DistancePatch?,
    val flatness: FlatnessPatch?,
    val relocation: RelocationPatch?,
    val adaptation: AdaptationPolicy?
) {
    fun apply(base: StructureRule): StructureRule = StructureRule(
        enabled ?: base.enabled,
        priority ?: base.priority,
        distance?.apply(base.distance) ?: base.distance,
        flatness?.apply(base.flatness) ?: base.flatness,
        relocation?.apply(base.relocation) ?: base.relocation,
        adaptation ?: base.adaptation
    ).clamped()

    fun isEmpty(): Boolean =
        enabled == null && priority == null && distance == null && flatness == null &&
            relocation == null && adaptation == null

    @JvmRecord
    data class DistancePatch(
        val minGapChunks: Int?,
        val minGapBlocks: Int?,
        val checkVertical: Boolean?
    ) {
        fun apply(base: DistanceRule): DistanceRule = DistanceRule(
            minGapChunks ?: base.minGapChunks,
            minGapBlocks ?: base.minGapBlocks,
            checkVertical ?: base.checkVertical
        )
    }

    @JvmRecord
    data class FlatnessPatch(
        val enabled: Boolean?,
        val heightmap: HeightmapType?,
        val sampleStep: Int?,
        val footprintRadius: Int?,
        val maxRelief: Int?,
        val maxSlope: Double?,
        val allowWater: Boolean?,
        val allowLava: Boolean?
    ) {
        fun apply(base: FlatnessRule): FlatnessRule = FlatnessRule(
            enabled ?: base.enabled,
            heightmap ?: base.heightmap,
            sampleStep ?: base.sampleStep,
            footprintRadius ?: base.footprintRadius,
            maxRelief ?: base.maxRelief,
            maxSlope ?: base.maxSlope,
            allowWater ?: base.allowWater,
            allowLava ?: base.allowLava
        )
    }

    @JvmRecord
    data class RelocationPatch(
        val enabled: Boolean?,
        val maxRadiusChunks: Int?,
        val maxCandidates: Int?,
        val coarseStep: Int?,
        val refineStep: Int?,
        val requireBiome: Boolean?
    ) {
        fun apply(base: RelocationRule): RelocationRule = RelocationRule(
            enabled ?: base.enabled,
            maxRadiusChunks ?: base.maxRadiusChunks,
            maxCandidates ?: base.maxCandidates,
            coarseStep ?: base.coarseStep,
            refineStep ?: base.refineStep,
            requireBiome ?: base.requireBiome
        )
    }

    companion object {
        @JvmField
        val EMPTY = RulePatch(null, null, null, null, null, null)
    }
}
