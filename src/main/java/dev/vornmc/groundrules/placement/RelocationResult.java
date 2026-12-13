package dev.vornmc.groundrules.placement;

import net.minecraft.world.level.ChunkPos;

public record RelocationResult(ChunkPos pos, boolean valid, int movedChunks, HeightMetrics metrics) {
}
