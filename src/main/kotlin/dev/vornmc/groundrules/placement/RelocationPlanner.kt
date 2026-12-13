package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.classify.StructureInfo
import dev.vornmc.groundrules.config.RelocationRule
import dev.vornmc.groundrules.config.StructureRule
import net.minecraft.core.Holder
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement

object RelocationPlanner {
    @JvmStatic
    fun candidates(
        originalX: Int,
        originalZ: Int,
        spacing: Int,
        separation: Int,
        maxRadiusChunks: Int,
        maxCandidates: Int
    ): List<ChunkCandidate> {
        val cellX = Math.floorDiv(originalX, spacing)
        val cellZ = Math.floorDiv(originalZ, spacing)
        val minX = cellX * spacing
        val minZ = cellZ * spacing
        val maxX = minX + spacing - separation - 1
        val maxZ = minZ + spacing - separation - 1
        val radius = maxOf(0, maxRadiusChunks)

        val candidates = mutableListOf<ChunkCandidate>()
        val fromX = maxOf(minX, originalX - radius)
        val toX = minOf(maxX, originalX + radius)
        val fromZ = maxOf(minZ, originalZ - radius)
        val toZ = minOf(maxZ, originalZ + radius)
        for (x in fromX..toX) {
            for (z in fromZ..toZ) {
                candidates.add(ChunkCandidate(x, z))
            }
        }
        candidates.sortWith(
            compareBy<ChunkCandidate> { it.distanceSquared(originalX, originalZ) }
                .thenBy { it.x }
                .thenBy { it.z }
        )

        val limit = maxOf(1, maxCandidates)
        if (candidates.size > limit) {
            return candidates.subList(0, limit).toList()
        }
        return candidates.toList()
    }

    @JvmStatic
    fun plan(
        context: PlacementContext,
        placement: RandomSpreadStructurePlacement,
        set: SetInfo,
        original: ChunkPos
    ): RelocationResult {
        val relocation: RelocationRule = set.rule.relocation
        if (set.exempt || !set.rule.enabled || !relocation.enabled) {
            return RelocationResult(original, true, 0, null)
        }

        val spacing = placement.spacing()
        val separation = placement.separation()
        val candidates = candidates(
            original.x(),
            original.z(),
            spacing,
            separation,
            relocation.maxRadiusChunks,
            relocation.maxCandidates
        )

        for (candidate in candidates) {
            if (candidate.x != original.x() || candidate.z != original.z()) {
                if (!placement.applyAdditionalChunkRestrictions(
                        candidate.x, candidate.z, context.state.levelSeed
                    )
                ) {
                    continue
                }
            }

            val centerX = candidate.x * 16 + 8
            val centerZ = candidate.z * 16 + 8
            var biome: Holder<Biome>? = null
            if (relocation.requireBiome) {
                biome = context.biomeAt(centerX, context.seaLevel(), centerZ)
            }

            var metrics: HeightMetrics? = null
            if (set.rule.flatness.enabled) {
                val coarseStep = maxOf(set.rule.flatness.sampleStep, relocation.coarseStep)
                val sampled = HeightMetrics.sampleThree(
                    context, centerX, centerZ, set.rule.flatness, coarseStep
                )
                metrics = sampled
                if (!sampled.passes(set.rule.flatness)) {
                    continue
                }
            }

            for (info in set.structures) {
                if (relocation.requireBiome && !context.hasBiomeAt(info, biome)) {
                    continue
                }
                val structureRule: StructureRule? = set.structureRules[info]
                if (structureRule == null || !structureRule.enabled) {
                    continue
                }

                val moved = maxOf(
                    Math.abs(candidate.x - original.x()),
                    Math.abs(candidate.z - original.z())
                )
                return RelocationResult(ChunkPos(candidate.x, candidate.z), true, moved, metrics)
            }
        }

        if (spacing - separation <= 1) {
            return RelocationResult(original, true, 0, null)
        }

        val fallback = candidates.firstOrNull {
            it.x != original.x() || it.z != original.z()
        } ?: return RelocationResult(original, true, 0, null)

        val fallbackRule = set.structureRules.values.firstOrNull()
        val metrics = if (fallbackRule != null && fallbackRule.flatness.enabled) {
            HeightMetrics.sampleThree(
                context,
                fallback.x * 16 + 8,
                fallback.z * 16 + 8,
                fallbackRule.flatness,
                fallbackRule.flatness.sampleStep
            )
        } else {
            null
        }
        val moved = maxOf(
            Math.abs(fallback.x - original.x()),
            Math.abs(fallback.z - original.z())
        )
        return RelocationResult(ChunkPos(fallback.x, fallback.z), false, moved, metrics)
    }
}
