package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.classify.StructureIndex;
import dev.vornmc.groundrules.classify.StructureInfo;
import dev.vornmc.groundrules.config.HeightmapType;
import dev.vornmc.groundrules.config.RuleSet;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PlacementContext {
    private static final int MAX_CACHE_ENTRIES = 200_000;

    private final ChunkGeneratorStructureState state;
    private final ChunkGenerator generator;
    private final LevelHeightAccessor heightAccessor;
    private final String dimensionId;
    private final NoiseBiomeResolver biomeResolver;
    private final Map<HeightKey, Integer> heightCache = new ConcurrentHashMap<>();
    private final Map<FluidKey, HeightMetrics.FluidKind> fluidCache = new ConcurrentHashMap<>();
    private final Map<RelocationKey, RelocationResult> relocationCache = new ConcurrentHashMap<>();
    private final Map<FilterKey, Boolean> filterCache = new ConcurrentHashMap<>();
    private volatile Map<StructurePlacement, SetInfo> setInfos = Map.of();

    public PlacementContext(
            ChunkGeneratorStructureState state,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            String dimensionId
    ) {
        this.state = state;
        this.generator = generator;
        this.heightAccessor = heightAccessor;
        this.dimensionId = dimensionId;
        this.biomeResolver = generator.getBiomeSource().createCachingResolver(state.randomState());
    }

    public void rebuildSetInfos(RuleSet rules, StructureIndex index) {
        Map<StructurePlacement, SetInfo> next = new LinkedHashMap<>();
        for (Holder<StructureSet> holder : state.possibleStructureSets()) {
            StructureSet set = holder.value();
            next.put(set.placement(), SetInfo.create(holder, set, rules, index, dimensionId));
        }
        this.setInfos = Map.copyOf(next);
        clearCaches();
    }

    public void clearCaches() {
        heightCache.clear();
        fluidCache.clear();
        relocationCache.clear();
        filterCache.clear();
    }

    public SetInfo setInfo(StructurePlacement placement) {
        return setInfos.get(placement);
    }

    public Collection<SetInfo> setInfos() {
        return setInfos.values();
    }

    public RelocationResult relocationResult(
            RandomSpreadStructurePlacement placement,
            long seed,
            int chunkX,
            int chunkZ
    ) {
        int spacing = placement.spacing();
        RelocationKey key = new RelocationKey(
                placement,
                Math.floorDiv(chunkX, spacing),
                Math.floorDiv(chunkZ, spacing)
        );
        RelocationResult cached = relocationCache.get(key);
        if (cached != null) {
            return cached;
        }
        SetInfo set = setInfo(placement);
        if (set == null) {
            return null;
        }
        ChunkPos original = VanillaPlacement.original(placement, seed, chunkX, chunkZ);
        if (set.exempt() || !set.rule().enabled() || !set.rule().relocation().enabled()) {
            RelocationResult fixed = new RelocationResult(original, true, 0, null);
            RelocationResult existing = relocationCache.putIfAbsent(key, fixed);
            return existing == null ? fixed : existing;
        }
        int radius = set.rule().relocation().maxRadiusChunks();
        if (Math.abs(chunkX - original.x()) > radius || Math.abs(chunkZ - original.z()) > radius) {
            return new RelocationResult(original, true, 0, null);
        }
        RelocationResult result = RelocationPlanner.plan(this, placement, set, original);
        RelocationResult existing = relocationCache.putIfAbsent(key, result);
        return existing == null ? result : existing;
    }

    public Boolean filterResult(StructurePlacement placement, int chunkX, int chunkZ) {
        return filterCache.get(new FilterKey(placement, chunkX, chunkZ));
    }

    public void cacheFilter(StructurePlacement placement, int chunkX, int chunkZ, boolean result) {
        if (filterCache.size() > MAX_CACHE_ENTRIES) {
            filterCache.clear();
        }
        filterCache.put(new FilterKey(placement, chunkX, chunkZ), result);
    }

    public int heightAt(int x, int z, HeightmapType type) {
        HeightKey key = new HeightKey(x, z, type);
        Integer cached = heightCache.get(key);
        if (cached != null) {
            return cached;
        }
        int height = generator.getFirstOccupiedHeight(x, z, toTypes(type), heightAccessor, state.randomState());
        if (heightCache.size() > MAX_CACHE_ENTRIES) {
            heightCache.clear();
        }
        heightCache.put(key, height);
        return height;
    }

    public HeightMetrics.FluidKind fluidAt(int x, int z, int height, HeightmapType type) {
        FluidKey key = new FluidKey(x, z, type);
        HeightMetrics.FluidKind cached = fluidCache.get(key);
        if (cached != null) {
            return cached;
        }
        NoiseColumn column = generator.getBaseColumn(x, z, heightAccessor, state.randomState());
        int y = Math.max(column.minBlockY(), Math.min(column.maxBlockY(), height));
        boolean water = isBlock(column, y, Blocks.WATER) || isBlock(column, y - 1, Blocks.WATER);
        boolean lava = isBlock(column, y, Blocks.LAVA) || isBlock(column, y - 1, Blocks.LAVA);
        HeightMetrics.FluidKind result = water && lava
                ? HeightMetrics.FluidKind.BOTH
                : water
                ? HeightMetrics.FluidKind.WATER
                : lava
                ? HeightMetrics.FluidKind.LAVA
                : HeightMetrics.FluidKind.NONE;
        if (fluidCache.size() > MAX_CACHE_ENTRIES) {
            fluidCache.clear();
        }
        fluidCache.put(key, result);
        return result;
    }

    public boolean hasBiomeAt(SetInfo set, int blockX, int y, int blockZ) {
        for (StructureInfo info : set.structures()) {
            if (hasBiomeAt(info, blockX, y, blockZ)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasBiomeAt(StructureInfo info, int blockX, int y, int blockZ) {
        Holder<Biome> biome = biomeResolver.getNoiseBiome(blockX >> 2, y >> 2, blockZ >> 2);
        return biome != null && info.structure().biomes().contains(biome);
    }

    public boolean hasBiome(SetInfo set, int centerX, int centerZ, int y, int radius) {
        Set<Holder<Biome>> biomes = biomeResolver.getBiomesWithin(centerX, y, centerZ, radius);
        for (StructureInfo info : set.structures()) {
            for (Holder<Biome> biome : biomes) {
                if (info.structure().biomes().contains(biome)) {
                    return true;
                }
            }
        }
        return false;
    }

    public ChunkGeneratorStructureState state() {
        return state;
    }

    public ChunkGenerator generator() {
        return generator;
    }

    public LevelHeightAccessor heightAccessor() {
        return heightAccessor;
    }

    public String dimensionId() {
        return dimensionId;
    }

    private static boolean isBlock(NoiseColumn column, int y, Block block) {
        if (y < column.minBlockY() || y > column.maxBlockY()) {
            return false;
        }
        var state = column.getBlock(y);
        return state != null && state.getBlock() == block;
    }

    private static Heightmap.Types toTypes(HeightmapType type) {
        return switch (type) {
            case WORLD_SURFACE_WG -> Heightmap.Types.WORLD_SURFACE_WG;
            case OCEAN_FLOOR_WG -> Heightmap.Types.OCEAN_FLOOR_WG;
        };
    }

    private record HeightKey(int x, int z, HeightmapType type) {
    }

    private record FluidKey(int x, int z, HeightmapType type) {
    }

    private record RelocationKey(StructurePlacement placement, int cellX, int cellZ) {
    }

    private record FilterKey(StructurePlacement placement, int chunkX, int chunkZ) {
    }
}
