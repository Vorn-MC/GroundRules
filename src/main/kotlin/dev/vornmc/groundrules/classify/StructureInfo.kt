package dev.vornmc.groundrules.classify

import net.minecraft.core.Holder
import net.minecraft.resources.Identifier
import net.minecraft.world.level.levelgen.GenerationStep
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment

@JvmRecord
data class StructureInfo(
    val id: Identifier,
    val tags: Set<String>,
    val adaptation: TerrainAdjustment,
    val step: GenerationStep.Decoration,
    val structure: Structure,
    val holder: Holder<Structure>
) {
    fun idString(): String = id.toString()

    fun hasTag(tag: String): Boolean = tag in tags
}
