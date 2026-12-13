package dev.vornmc.groundrules.compat;

import dev.vornmc.groundrules.placement.HeightMetrics;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;

public final class NoiseColumnCompat {
    private NoiseColumnCompat() {
    }

    public static HeightMetrics.FluidKind fluidAt(
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            RandomState randomState,
            int x,
            int z,
            int height
    ) {
        NoiseColumn column = generator.getBaseColumn(x, z, heightAccessor, randomState);
        int y = Math.max(column.minBlockY(), Math.min(column.maxBlockY(), height));
        boolean water = isBlock(column, y + 1, Blocks.WATER) || isBlock(column, y, Blocks.WATER) || isBlock(column, y - 1, Blocks.WATER);
        boolean lava = isBlock(column, y + 1, Blocks.LAVA) || isBlock(column, y, Blocks.LAVA) || isBlock(column, y - 1, Blocks.LAVA);
        return water && lava
                ? HeightMetrics.FluidKind.BOTH
                : water
                ? HeightMetrics.FluidKind.WATER
                : lava
                ? HeightMetrics.FluidKind.LAVA
                : HeightMetrics.FluidKind.NONE;
    }

    private static boolean isBlock(NoiseColumn column, int y, Block block) {
        if (y < column.minBlockY() || y > column.maxBlockY()) {
            return false;
        }
        var state = column.getBlock(y);
        return state != null && state.getBlock() == block;
    }
}
