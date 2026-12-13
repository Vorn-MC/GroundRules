package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.classify.StructureIndex
import dev.vornmc.groundrules.config.RuleSet
import net.minecraft.core.Holder
import net.minecraft.server.level.ServerChunkCache
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.LevelHeightAccessor
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState
import net.minecraft.world.level.levelgen.structure.StructureSet
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement
import java.util.concurrent.ConcurrentHashMap

object PlacementContextRegistry {
    private val BY_STATE = ConcurrentHashMap<ChunkGeneratorStructureState, PlacementContext>()
    private val BY_PLACEMENT = ConcurrentHashMap<PlacementKey, PlacementContext>()
    private val BY_GENERATOR = ConcurrentHashMap<ChunkGenerator, PlacementContext>()
    private val DIMENSIONS = ConcurrentHashMap<ChunkGenerator, String>()

    @JvmStatic
    fun register(
        state: ChunkGeneratorStructureState,
        generator: ChunkGenerator,
        heightAccessor: LevelHeightAccessor,
        dimensionId: String,
        rules: RuleSet,
        index: StructureIndex
    ): PlacementContext {
        var context = BY_STATE[state]
        if (context == null) {
            val created = PlacementContext(state, generator, heightAccessor, dimensionId)
            created.rebuildSetInfos(rules, index)
            val existing = BY_STATE.putIfAbsent(state, created)
            context = existing ?: created
        }

        BY_GENERATOR[generator] = context
        DIMENSIONS[generator] = dimensionId
        for (holder in state.possibleStructureSets()) {
            BY_PLACEMENT[PlacementKey(holder.value().placement(), state.levelSeed)] = context
        }
        return context
    }

    @JvmStatic
    fun registerLevel(level: ServerLevel, rules: RuleSet, index: StructureIndex): PlacementContext {
        val cache: ServerChunkCache = level.chunkSource
        return register(
            cache.generatorState,
            cache.generator,
            level,
            level.dimension().identifier().toString(),
            rules,
            index
        )
    }

    @JvmStatic
    fun contextForState(state: ChunkGeneratorStructureState): PlacementContext? = BY_STATE[state]

    @JvmStatic
    fun contextForPlacement(placement: StructurePlacement, seed: Long): PlacementContext? =
        BY_PLACEMENT[PlacementKey(placement, seed)]

    @JvmStatic
    fun contextForGenerator(generator: ChunkGenerator): PlacementContext? = BY_GENERATOR[generator]

    @JvmStatic
    fun dimensionForGenerator(generator: ChunkGenerator): String? = DIMENSIONS[generator]

    @JvmStatic
    fun rebuildAll(rules: RuleSet, index: StructureIndex) {
        for (context in BY_STATE.values) {
            context.rebuildSetInfos(rules, index)
        }
        BY_PLACEMENT.clear()
        for (context in BY_STATE.values) {
            for (holder in context.state.possibleStructureSets()) {
                BY_PLACEMENT[PlacementKey(holder.value().placement(), context.state.levelSeed)] = context
            }
        }
    }

    @JvmStatic
    fun clear() {
        BY_STATE.clear()
        BY_PLACEMENT.clear()
        BY_GENERATOR.clear()
        DIMENSIONS.clear()
    }

    @JvmStatic
    fun size(): Int = BY_STATE.size

    private data class PlacementKey(val placement: StructurePlacement, val seed: Long)
}
