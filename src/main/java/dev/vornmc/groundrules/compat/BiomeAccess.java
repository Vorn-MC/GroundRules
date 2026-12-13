package dev.vornmc.groundrules.compat;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;

import java.util.Set;

public interface BiomeAccess {
    static BiomeAccess create(ChunkGenerator generator, ChunkGeneratorStructureState state) {
        return new BiomeAccessImpl(generator, state);
    }

    Holder<Biome> getNoiseBiome(int x, int y, int z);

    Set<Holder<Biome>> getBiomesWithin(int x, int y, int z, int radius);
}
