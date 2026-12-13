package dev.vornmc.groundrules.config

class RuleSet(val config: GroundRulesConfig) {
    private val tagPatches = linkedMapOf<String, MutableList<RulePatch>>()
    private val motifEntries: List<StructureEntry>
    private val exactPatches = linkedMapOf<String, MutableList<RulePatch>>()
    private val tagOrder: List<String>

    init {
        val motifs = mutableListOf<StructureEntry>()
        for (entry in config.structures) {
            val selector = entry.selector
            when (selector.type) {
                StructureSelector.Type.TAG ->
                    tagPatches.getOrPut(selector.pattern) { mutableListOf() }.add(entry.patch)
                StructureSelector.Type.MOTIF -> motifs.add(entry)
                StructureSelector.Type.EXACT ->
                    exactPatches.getOrPut(selector.pattern) { mutableListOf() }.add(entry.patch)
            }
        }

        motifs.sortWith { a, b -> StructureSelector.SPECIFICITY.compare(b.selector, a.selector) }
        motifEntries = motifs.toList()
        val order = mutableListOf<String>()
        order.addAll(if (config.tagOrder.isEmpty()) GroundRulesConfig.DEFAULT_TAG_ORDER else config.tagOrder)
        for (tag in tagPatches.keys) {
            if (tag !in order) order.add(tag)
        }
        tagOrder = order.toList()
    }

    fun resolve(dimensionId: String, structureId: String, tags: Set<String>): StructureRule {
        var rule = config.defaults
        if (!config.enabled) {
            return StructureRule(
                false, rule.priority, rule.distance, rule.flatness, rule.relocation, rule.adaptation
            )
        }

        config.dimensions[dimensionId]?.let { rule = it.apply(rule) }

        for (tag in tagOrder) {
            if (tag !in tags) continue
            tagPatches[tag]?.forEach { rule = it.apply(rule) }
        }

        for (entry in motifEntries) {
            if (entry.selector.matches(structureId, tags)) {
                rule = entry.patch.apply(rule)
                break
            }
        }

        exactPatches[structureId]?.forEach { rule = it.apply(rule) }
        return rule
    }

    fun config(): GroundRulesConfig = config

    fun entries(): List<StructureEntry> = config.structures

    fun entryCount(): Int = config.structures.size

    fun tagOrder(): List<String> = tagOrder
}
