package dev.vornmc.groundrules.classify

import net.minecraft.core.Holder
import net.minecraft.core.Registry
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.levelgen.structure.Structure
import java.util.Collections
import java.util.IdentityHashMap

class StructureIndex private constructor(
    private val byId: Map<String, StructureInfo>,
    private val byStructure: Map<Structure, StructureInfo>,
    private val all: List<StructureInfo>
) {
    fun byStructure(structure: Structure): StructureInfo? = byStructure[structure]

    fun byId(id: String): StructureInfo? = byId[id]

    fun all(): List<StructureInfo> = all

    fun size(): Int = all.size

    companion object {
        @JvmStatic
        fun empty(): StructureIndex = StructureIndex(emptyMap(), emptyMap(), emptyList())

        @JvmStatic
        fun build(server: MinecraftServer): StructureIndex {
            val registry: Registry<Structure> =
                server.registryAccess().lookupOrThrow(Registries.STRUCTURE)
            val byId = linkedMapOf<String, StructureInfo>()
            val byStructure = IdentityHashMap<Structure, StructureInfo>()
            val all = mutableListOf<StructureInfo>()

            for (holder in registry.listElements().toList()) {
                val id: Identifier = holder.key().identifier()
                val tags = mutableSetOf<String>()
                holder.tags().forEach { tag -> tags.add("#" + tag.location()) }
                val structure = holder.value()
                StructureClassifier.addHeuristicTags(tags, structure)
                val info = StructureInfo(
                    id,
                    tags.toSet(),
                    structure.terrainAdaptation(),
                    structure.step(),
                    structure,
                    holder
                )
                byId[info.idString()] = info
                byStructure[structure] = info
                all.add(info)
            }

            return StructureIndex(
                byId.toMap(),
                Collections.unmodifiableMap(byStructure),
                all.toList()
            )
        }
    }
}
