package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.classify.StructureIndex;
import dev.vornmc.groundrules.config.RuleSet;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PlacementContextRegistry {
    private static final Map<ChunkGeneratorStructureState, PlacementContext> BY_STATE = new ConcurrentHashMap<>();
    private static final Map<PlacementKey, PlacementContext> BY_PLACEMENT = new ConcurrentHashMap<>();
    private static final Map<ChunkGenerator, PlacementContext> BY_GENERATOR = new ConcurrentHashMap<>();
    private static final Map<ChunkGenerator, String> DIMENSIONS = new ConcurrentHashMap<>();

    private PlacementContextRegistry() {
    }

    public static PlacementContext register(
            ChunkGeneratorStructureState state,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            String dimensionId,
            RuleSet rules,
            StructureIndex index
    ) {
        PlacementContext context = BY_STATE.get(state);
        if (context == null) {
            PlacementContext created = new PlacementContext(state, generator, heightAccessor, dimensionId);
            created.rebuildSetInfos(rules, index);
            PlacementContext existing = BY_STATE.putIfAbsent(state, created);
            context = existing == null ? created : existing;
        }

        BY_GENERATOR.put(generator, context);
        DIMENSIONS.put(generator, dimensionId);
        for (Holder<StructureSet> holder : state.possibleStructureSets()) {
            BY_PLACEMENT.put(new PlacementKey(holder.value().placement(), state.getLevelSeed()), context);
        }
        return context;
    }

    public static PlacementContext registerLevel(ServerLevel level, RuleSet rules, StructureIndex index) {
        ServerChunkCache cache = level.getChunkSource();
        return register(
                cache.getGeneratorState(),
                cache.getGenerator(),
                level,
                level.dimension().identifier().toString(),
                rules,
                index
        );
    }

    public static PlacementContext contextForState(ChunkGeneratorStructureState state) {
        return BY_STATE.get(state);
    }

    public static PlacementContext contextForPlacement(StructurePlacement placement, long seed) {
        return BY_PLACEMENT.get(new PlacementKey(placement, seed));
    }

    public static PlacementContext contextForGenerator(ChunkGenerator generator) {
        return BY_GENERATOR.get(generator);
    }

    public static String dimensionForGenerator(ChunkGenerator generator) {
        return DIMENSIONS.get(generator);
    }

    public static void rebuildAll(RuleSet rules, StructureIndex index) {
        for (PlacementContext context : BY_STATE.values()) {
            context.rebuildSetInfos(rules, index);
        }
        BY_PLACEMENT.clear();
        for (PlacementContext context : BY_STATE.values()) {
            for (Holder<StructureSet> holder : context.state().possibleStructureSets()) {
                BY_PLACEMENT.put(new PlacementKey(holder.value().placement(), context.state().getLevelSeed()), context);
            }
        }
    }

    public static void clear() {
        BY_STATE.clear();
        BY_PLACEMENT.clear();
        BY_GENERATOR.clear();
        DIMENSIONS.clear();
    }

    public static int size() {
        return BY_STATE.size();
    }

    private record PlacementKey(StructurePlacement placement, long seed) {
    }
}
