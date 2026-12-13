package dev.vornmc.groundrules.config

@JvmRecord
data class StructureRule(
    val enabled: Boolean,
    val priority: Int,
    val distance: DistanceRule,
    val flatness: FlatnessRule,
    val relocation: RelocationRule,
    val adaptation: AdaptationPolicy
) {
    fun clamped(): StructureRule = StructureRule(
        enabled,
        priority.coerceIn(0, 10_000),
        distance.clamped(),
        flatness.clamped(),
        relocation.clamped(),
        adaptation
    )

    companion object {
        @JvmStatic
        fun base(): StructureRule = StructureRule(
            true,
            100,
            DistanceRule.defaults(),
            FlatnessRule.defaults(),
            RelocationRule.defaults(),
            AdaptationPolicy.REJECT_STEEP
        )
    }
}
