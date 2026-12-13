package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.classify.StructureIndex
import dev.vornmc.groundrules.classify.StructureInfo
import dev.vornmc.groundrules.compat.BiomeAccess
import dev.vornmc.groundrules.compat.NoiseColumnCompat
import dev.vornmc.groundrules.config.HeightmapType
import dev.vornmc.groundrules.config.RuleSet
import net.minecraft.core.Holder
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.LevelHeightAccessor
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.StructureSet
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement
import java.util.concurrent.ConcurrentHashMap

class PlacementContext(
    @get:JvmName("state") val state: ChunkGeneratorStructureState,
    @get:JvmName("generator") val generator: ChunkGenerator,
    @get:JvmName("heightAccessor") val heightAccessor: LevelHeightAccessor,
    @get:JvmName("dimensionId") val dimensionId: String
) {
    private val biomeAccess: BiomeAccess = BiomeAccess.create(generator, state)
    private val heightCache = ConcurrentHashMap<HeightKey, Int>()
    private val fluidCache = ConcurrentHashMap<FluidKey, HeightMetrics.FluidKind>()
    private val relocationCache = ConcurrentHashMap<RelocationKey, RelocationResult>()
    private val filterCache = ConcurrentHashMap<FilterKey, Boolean>()

    @Volatile
    private var setInfos: Map<StructurePlacement, SetInfo> = emptyMap()

    fun rebuildSetInfos(rules: RuleSet, index: StructureIndex) {
        val next = linkedMapOf<StructurePlacement, SetInfo>()
        for (holder in state.possibleStructureSets()) {
            val set: StructureSet = holder.value()
            next[set.placement()] = SetInfo.create(holder, set, rules, index, dimensionId)
        }
        setInfos = next.toMap()
        clearCaches()
    }

    fun clearCaches() {
        heightCache.clear()
        fluidCache.clear()
        relocationCache.clear()
        filterCache.clear()
    }

    fun setInfo(placement: StructurePlacement): SetInfo? = setInfos[placement]

    fun setInfos(): Collection<SetInfo> = setInfos.values

    fun relocationResult(
        placement: RandomSpreadStructurePlacement,
        seed: Long,
        chunkX: Int,
        chunkZ: Int
    ): RelocationResult? {
        val spacing = placement.spacing()
        val key = RelocationKey(
            placement,
            Math.floorDiv(chunkX, spacing),
            Math.floorDiv(chunkZ, spacing)
        )
        relocationCache[key]?.let { return it }
        val set = setInfo(placement) ?: return null
        val original = VanillaPlacement.original(placement, seed, chunkX, chunkZ)
        if (set.exempt || !set.rule.enabled || !set.rule.relocation.enabled) {
            val fixed = RelocationResult(original, true, 0, null)
            return relocationCache.putIfAbsent(key, fixed) ?: fixed
        }
        val radius = set.rule.relocation.maxRadiusChunks
        if (Math.abs(chunkX - original.x()) > radius || Math.abs(chunkZ - original.z()) > radius) {
            return RelocationResult(original, true, 0, null)
        }
        val result = RelocationPlanner.plan(this, placement, set, original)
        return relocationCache.putIfAbsent(key, result) ?: result
    }

    fun filterResult(placement: StructurePlacement, chunkX: Int, chunkZ: Int): Boolean? =
        filterCache[FilterKey(placement, chunkX, chunkZ)]

    fun cacheFilter(placement: StructurePlacement, chunkX: Int, chunkZ: Int, result: Boolean) {
        if (filterCache.size > MAX_CACHE_ENTRIES) {
            filterCache.clear()
        }
        filterCache[FilterKey(placement, chunkX, chunkZ)] = result
    }

    fun seaLevel(): Int = generator.seaLevel

    fun heightAt(x: Int, z: Int, type: HeightmapType?): Int {
        val key = HeightKey(x, z, type)
        heightCache[key]?.let { return it }
        val height = generator.getFirstOccupiedHeight(
            x, z, toTypes(type), heightAccessor, state.randomState()
        )
        if (heightCache.size > MAX_CACHE_ENTRIES) {
            heightCache.clear()
        }
        heightCache[key] = height
        return height
    }

    fun fluidAt(x: Int, z: Int, height: Int, type: HeightmapType?): HeightMetrics.FluidKind {
        val key = FluidKey(x, z, height, type)
        fluidCache[key]?.let { return it }
        val result = NoiseColumnCompat.fluidAt(
            generator, heightAccessor, state.randomState(), x, z, height
        )
        if (fluidCache.size > MAX_CACHE_ENTRIES) {
            fluidCache.clear()
        }
        fluidCache[key] = result
        return result
    }

    fun hasBiomeAt(set: SetInfo, blockX: Int, y: Int, blockZ: Int): Boolean =
        set.structures.any { hasBiomeAt(it, blockX, y, blockZ) }

    fun hasBiomeAt(info: StructureInfo, blockX: Int, y: Int, blockZ: Int): Boolean =
        hasBiomeAt(info, biomeAt(blockX, y, blockZ))

    fun biomeAt(blockX: Int, y: Int, blockZ: Int): Holder<Biome> =
        biomeAccess.getNoiseBiome(blockX shr 2, y shr 2, blockZ shr 2)

    fun hasBiomeAt(info: StructureInfo, biome: Holder<Biome>?): Boolean =
        biome != null && info.structure.biomes().contains(biome)

    fun hasBiome(set: SetInfo, centerX: Int, centerZ: Int, y: Int, radius: Int): Boolean {
        val biomes = biomeAccess.getBiomesWithin(centerX, y, centerZ, radius)
        for (info in set.structures) {
            for (biome in biomes) {
                if (info.structure.biomes().contains(biome)) {
                    return true
                }
            }
        }
        return false
    }

    private data class HeightKey(val x: Int, val z: Int, val type: HeightmapType?)

    private data class FluidKey(
        val x: Int,
        val z: Int,
        val height: Int,
        val type: HeightmapType?
    )

    private data class RelocationKey(
        val placement: StructurePlacement,
        val cellX: Int,
        val cellZ: Int
    )

    private data class FilterKey(
        val placement: StructurePlacement,
        val chunkX: Int,
        val chunkZ: Int
    )

    companion object {
        private const val MAX_CACHE_ENTRIES = 200_000
    }
}

private fun toTypes(type: HeightmapType?): Heightmap.Types = when (type ?: HeightmapType.WORLD_SURFACE_WG) {
    HeightmapType.WORLD_SURFACE_WG -> Heightmap.Types.WORLD_SURFACE_WG
    HeightmapType.OCEAN_FLOOR_WG -> Heightmap.Types.OCEAN_FLOOR_WG
}
