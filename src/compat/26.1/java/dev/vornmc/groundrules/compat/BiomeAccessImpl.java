package dev.vornmc.groundrules.compat;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;

import java.util.HashSet;
import java.util.Set;

final class BiomeAccessImpl implements BiomeAccess {
    private final BiomeSource source;
    private final Climate.Sampler sampler;

    BiomeAccessImpl(ChunkGenerator generator, ChunkGeneratorStructureState state) {
        this.source = generator.getBiomeSource();
        this.sampler = state.randomState().sampler();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z) {
        return source.getNoiseBiome(x, y, z, sampler);
    }

    @Override
    public Set<Holder<Biome>> getBiomesWithin(int x, int y, int z, int radius) {
        Set<Holder<Biome>> biomes = new HashSet<>();
        int step = Math.max(4, radius / 2);
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                Holder<Biome> biome = getNoiseBiome((x + dx) >> 2, y >> 2, (z + dz) >> 2);
                if (biome != null) {
                    biomes.add(biome);
                }
            }
        }
        return biomes;
    }
}
