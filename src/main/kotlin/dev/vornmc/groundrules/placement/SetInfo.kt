package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.classify.StructureIndex
import dev.vornmc.groundrules.classify.StructureInfo
import dev.vornmc.groundrules.config.AdaptationPolicy
import dev.vornmc.groundrules.config.DistanceRule
import dev.vornmc.groundrules.config.FlatnessRule
import dev.vornmc.groundrules.config.HeightmapType
import dev.vornmc.groundrules.config.RelocationRule
import dev.vornmc.groundrules.config.RuleSet
import dev.vornmc.groundrules.config.StructureRule
import net.minecraft.core.Holder
import net.minecraft.world.level.levelgen.structure.StructureSet

@JvmRecord
data class SetInfo(
    val holder: Holder<StructureSet>,
    val id: String,
    val priority: Int,
    val rule: StructureRule,
    val structures: List<StructureInfo>,
    val structureRules: Map<StructureInfo, StructureRule>,
    val exempt: Boolean
) {
    fun yieldsTo(other: SetInfo): Boolean {
        if (exempt || other.exempt) return false
        return Priority.yields(priority, id, other.priority, other.id)
    }

    companion object {
        @JvmStatic
        fun create(
            holder: Holder<StructureSet>,
            set: StructureSet,
            rules: RuleSet,
            index: StructureIndex,
            dimensionId: String
        ): SetInfo {
            val id = holder.unwrapKey().map { it.identifier().toString() }.orElse("unknown")
            val enabled = mutableListOf<StructureInfo>()
            val structureRules = linkedMapOf<StructureInfo, StructureRule>()
            var lead: StructureRule? = null
            var leadId: String? = null
            for (entry in set.structures()) {
                val info = index.byStructure(entry.structure().value()) ?: continue
                val rule = rules.resolve(dimensionId, info.idString(), info.tags)
                if (!rule.enabled) continue
                enabled.add(info)
                structureRules[info] = rule
                if (lead == null ||
                    rule.priority < lead.priority ||
                    (rule.priority == lead.priority && info.idString().compareTo(leadId!!) < 0)
                ) {
                    lead = rule
                    leadId = info.idString()
                }
            }

            if (enabled.isEmpty() || lead == null) {
                val disabled = StructureRule(
                    false,
                    1000,
                    DistanceRule.defaults(),
                    FlatnessRule.defaults(),
                    RelocationRule.defaults(),
                    AdaptationPolicy.VANILLA
                )
                return SetInfo(holder, id, disabled.priority, disabled, emptyList(), emptyMap(), true)
            }

            var priority = Int.MAX_VALUE
            for (info in enabled) {
                priority = minOf(priority, rules.resolve(dimensionId, info.idString(), info.tags).priority)
            }

            var flatnessEnabled = false
            var heightmap = HeightmapType.WORLD_SURFACE_WG
            var sampleStep = Int.MAX_VALUE
            var footprintRadius = 0
            var maxRelief = Int.MAX_VALUE
            var maxSlope = Double.MAX_VALUE
            var allowWater = true
            var allowLava = true
            for (info in enabled) {
                val flatness = rules.resolve(dimensionId, info.idString(), info.tags).flatness
                if (!flatness.enabled) continue
                flatnessEnabled = true
                if (flatness.heightmap == HeightmapType.OCEAN_FLOOR_WG) {
                    heightmap = HeightmapType.OCEAN_FLOOR_WG
                }
                sampleStep = minOf(sampleStep, flatness.sampleStep)
                footprintRadius = maxOf(footprintRadius, flatness.footprintRadius)
                maxRelief = minOf(maxRelief, flatness.maxRelief)
                maxSlope = minOf(maxSlope, flatness.maxSlope)
                allowWater = allowWater && flatness.allowWater
                allowLava = allowLava && flatness.allowLava
            }
            if (!flatnessEnabled) {
                sampleStep = FlatnessRule.defaults().sampleStep
                footprintRadius = FlatnessRule.defaults().footprintRadius
                maxRelief = FlatnessRule.defaults().maxRelief
                maxSlope = FlatnessRule.defaults().maxSlope
            }

            val flatness = FlatnessRule(
                flatnessEnabled,
                heightmap,
                sampleStep,
                footprintRadius,
                maxRelief,
                maxSlope,
                allowWater,
                allowLava
            )
            val rule = StructureRule(
                true,
                priority,
                lead.distance,
                flatness,
                lead.relocation,
                lead.adaptation
            )
            return SetInfo(holder, id, priority, rule, enabled.toList(), structureRules.toMap(), false)
        }
    }
}
