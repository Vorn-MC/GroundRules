package dev.vornmc.groundrules.compat;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;

import java.util.Set;

final class BiomeAccessImpl implements BiomeAccess {
    private final NoiseBiomeResolver resolver;

    BiomeAccessImpl(ChunkGenerator generator, ChunkGeneratorStructureState state) {
        this.resolver = generator.getBiomeSource().createCachingResolver(state.randomState());
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z) {
        return resolver.getNoiseBiome(x, y, z);
    }

    @Override
    public Set<Holder<Biome>> getBiomesWithin(int x, int y, int z, int radius) {
        return resolver.getBiomesWithin(x, y, z, radius);
    }
}
