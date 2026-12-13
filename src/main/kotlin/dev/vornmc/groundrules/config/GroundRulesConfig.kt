package dev.vornmc.groundrules.config

@JvmRecord
data class GroundRulesConfig(
    val enabled: Boolean,
    val preset: String,
    val debug: Boolean,
    val lateValidation: Boolean,
    val defaults: StructureRule,
    val dimensions: Map<String, RulePatch>,
    val structures: List<StructureEntry>,
    val tagOrder: List<String>
) {
    companion object {
        @JvmField
        val DEFAULT_TAG_ORDER: List<String> = listOf(
            "#groundrules:surface",
            "#groundrules:aquatic",
            "#groundrules:nether",
            "#groundrules:end",
            "#groundrules:underground",
            "#groundrules:exempt"
        )

        @JvmStatic
        fun defaultConfig(): GroundRulesConfig {
            val dimensions = linkedMapOf<String, RulePatch>()
            dimensions["minecraft:the_nether"] = dimensionOff()
            dimensions["minecraft:the_end"] = dimensionOff()

            val structures = mutableListOf<StructureEntry>()
            structures += entry(
                "#groundrules:surface",
                RulePatch(
                    null, null, null,
                    RulePatch.FlatnessPatch(
                        true, HeightmapType.WORLD_SURFACE_WG,
                        null, null, null, null, false, false
                    ),
                    RulePatch.RelocationPatch(true, null, null, null, null, null),
                    null
                )
            )
            structures += entry(
                "#groundrules:aquatic",
                RulePatch(
                    null, null, null,
                    RulePatch.FlatnessPatch(
                        true, HeightmapType.OCEAN_FLOOR_WG,
                        null, null, null, null, true, false
                    ),
                    RulePatch.RelocationPatch(true, null, null, null, null, null),
                    null
                )
            )
            structures += entry(
                "#groundrules:underground",
                RulePatch(
                    null, null,
                    RulePatch.DistancePatch(0, null, null),
                    RulePatch.FlatnessPatch(false, null, null, null, null, null, null, null),
                    RulePatch.RelocationPatch(false, null, null, null, null, null),
                    null
                )
            )
            structures += entry("#groundrules:nether", dimensionOffPatch())
            structures += entry("#groundrules:end", dimensionOffPatch())
            structures += entry("#groundrules:exempt", RulePatch(false, null, null, null, null, null))
            structures += entry("minecraft:stronghold", priority(0))
            structures += entry("minecraft:mineshaft*", priority(0))
            structures += entry("minecraft:buried_treasure", priority(0))
            structures += entry("minecraft:village_*", priority(10))
            structures += entry("minecraft:ancient_city", priority(15))
            structures += entry("minecraft:trial_chambers", priority(15))
            structures += entry("minecraft:monument", priority(20))
            structures += entry("minecraft:pillager_outpost", priority(30))
            structures += entry("minecraft:ruined_portal*", priority(40))
            structures += entry("minecraft:trail_ruins", priority(40))
            structures += entry("minecraft:abandoned_camp_*", priority(50))

            return GroundRulesConfig(
                true,
                Preset.BALANCED.id,
                false,
                true,
                StructureRule.base(),
                dimensions,
                structures,
                DEFAULT_TAG_ORDER
            )
        }

        private fun dimensionOff(): RulePatch = dimensionOffPatch()

        private fun dimensionOffPatch(): RulePatch = RulePatch(
            null, null,
            RulePatch.DistancePatch(0, null, null),
            RulePatch.FlatnessPatch(false, null, null, null, null, null, null, null),
            RulePatch.RelocationPatch(false, null, null, null, null, null),
            AdaptationPolicy.VANILLA
        )

        private fun priority(priority: Int): RulePatch =
            RulePatch(null, priority, null, null, null, null)

        private fun entry(selector: String, patch: RulePatch): StructureEntry =
            StructureEntry(StructureSelector.parse(selector), patch)
    }
}
