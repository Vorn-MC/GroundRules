package dev.vornmc.groundrules.classify

import net.minecraft.world.level.levelgen.GenerationStep
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment

object StructureClassifier {
    const val SURFACE = "#groundrules:surface"
    const val AQUATIC = "#groundrules:aquatic"
    const val UNDERGROUND = "#groundrules:underground"
    const val NETHER = "#groundrules:nether"
    const val END = "#groundrules:end"
    const val EXEMPT = "#groundrules:exempt"

    @JvmStatic
    fun addHeuristicTags(tags: MutableSet<String>, structure: Structure) {
        if (hasGroundRulesTag(tags)) return
        val adaptation = structure.terrainAdaptation()
        if (adaptation == TerrainAdjustment.BURY || adaptation == TerrainAdjustment.ENCAPSULATE ||
            structure.step() == GenerationStep.Decoration.UNDERGROUND_DECORATION
        ) {
            tags.add(UNDERGROUND)
        } else if (adaptation == TerrainAdjustment.BEARD_THIN || adaptation == TerrainAdjustment.BEARD_BOX) {
            tags.add(SURFACE)
        }
    }

    @JvmStatic
    fun hasGroundRulesTag(tags: Set<String>): Boolean =
        SURFACE in tags || AQUATIC in tags || UNDERGROUND in tags ||
            NETHER in tags || END in tags || EXEMPT in tags
}
