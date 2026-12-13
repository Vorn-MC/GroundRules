package dev.vornmc.groundrules.placement

import net.minecraft.world.level.ChunkPos

@JvmRecord
data class RelocationResult(
    val pos: ChunkPos,
    val valid: Boolean,
    val movedChunks: Int,
    val metrics: HeightMetrics?
)
