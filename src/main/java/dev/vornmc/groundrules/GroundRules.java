package dev.vornmc.groundrules;

import dev.vornmc.groundrules.classify.StructureIndex;
import dev.vornmc.groundrules.classify.StructureInfo;
import dev.vornmc.groundrules.config.ConfigLoader;
import dev.vornmc.groundrules.config.ConfigWriter;
import dev.vornmc.groundrules.config.GroundRulesConfig;
import dev.vornmc.groundrules.config.Preset;
import dev.vornmc.groundrules.config.RuleSet;
import dev.vornmc.groundrules.config.StructureRule;
import dev.vornmc.groundrules.placement.HeightMetrics;
import dev.vornmc.groundrules.placement.PlacementContext;
import dev.vornmc.groundrules.placement.PlacementContextRegistry;
import dev.vornmc.groundrules.placement.RelocationResult;
import dev.vornmc.groundrules.placement.SetInfo;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public final class GroundRules implements ModInitializer {
    public static final String MOD_ID = "groundrules";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final AtomicReference<RuleSet> RULES = new AtomicReference<>(new RuleSet(GroundRulesConfig.defaultConfig()));
    private static final AtomicReference<StructureIndex> INDEX = new AtomicReference<>(StructureIndex.empty());
    private static final AtomicBoolean DEBUG = new AtomicBoolean(false);
    private static final Counters COUNTERS = new Counters();
    private static final ThreadLocal<Integer> DISTANCE_DEPTH = ThreadLocal.withInitial(() -> 0);

    @Override
    public void onInitialize() {
        LOGGER.info("Ground Rules initialized");
        loadConfig(null);

        ServerLifecycleEvents.SERVER_STARTING.register(GroundRules::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(GroundRules::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> onServerStopping());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                loadConfig(server);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                GroundRulesCommands.register(dispatcher));
    }

    private static void onServerStarting(MinecraftServer server) {
        loadConfig(server);
    }

    private static void onServerStarted(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            PlacementContextRegistry.registerLevel(level, RULES.get(), INDEX.get());
        }
        LOGGER.info("Ground Rules ready: {} structures, {} rules, {} placement contexts",
                INDEX.get().size(), RULES.get().entryCount(), PlacementContextRegistry.size());
    }

    private static void onServerStopping() {
        PlacementContextRegistry.clear();
        INDEX.set(StructureIndex.empty());
    }

    public static void reloadConfig(MinecraftServer server) {
        loadConfig(server);
    }

    private static void loadConfig(MinecraftServer server) {
        GroundRulesConfig config = ConfigLoader.load(configPath());
        RuleSet rules = new RuleSet(config);
        RULES.set(rules);
        DEBUG.set(config.debug());

        if (server != null) {
            try {
                StructureIndex index = StructureIndex.build(server);
                INDEX.set(index);
                PlacementContextRegistry.rebuildAll(rules, index);
                LOGGER.info("Ground Rules config loaded: preset={}, structures={}, rules={}",
                        config.preset(), index.size(), rules.entryCount());
            } catch (Exception exception) {
                LOGGER.warn("Ground Rules could not build the structure index", exception);
            }
        } else {
            LOGGER.info("Ground Rules config loaded: preset={}, rules={}", config.preset(), rules.entryCount());
        }
    }

    public static void applyPreset(MinecraftServer server, Preset preset) {
        ConfigWriter.writePreset(configPath(), preset);
        loadConfig(server);
    }

    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID).resolve("config.json");
    }

    public static void registerContext(
            ChunkGeneratorStructureState state,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            String dimensionId
    ) {
        try {
            PlacementContextRegistry.register(state, generator, heightAccessor, dimensionId, RULES.get(), INDEX.get());
        } catch (RuntimeException exception) {
            LOGGER.error("Ground Rules context registration failed for {}", dimensionId, exception);
        }
    }

    public static ChunkPos relocate(
            RandomSpreadStructurePlacement placement,
            long seed,
            int chunkX,
            int chunkZ,
            ChunkPos original
    ) {
        try {
            PlacementContext context = PlacementContextRegistry.contextForPlacement(placement, seed);
            if (context == null) {
                return original;
            }
            RelocationResult result = context.relocationResult(placement, seed, chunkX, chunkZ);
            if (result == null) {
                return original;
            }
            COUNTERS.relocationAttempts.increment();
            if (!result.valid()) {
                COUNTERS.fallbacks.increment();
            } else if (result.movedChunks() > 0) {
                COUNTERS.relocated.increment();
            }
            return result.pos();
        } catch (RuntimeException exception) {
            LOGGER.error("Ground Rules relocation failed at {},{}", chunkX, chunkZ, exception);
            return original;
        }
    }

    public static boolean filterStructureChunk(
            ChunkGeneratorStructureState state,
            StructurePlacement placement,
            int chunkX,
            int chunkZ
    ) {
        try {
            return filterStructureChunkUnsafe(state, placement, chunkX, chunkZ);
        } catch (RuntimeException exception) {
            LOGGER.error("Ground Rules distance filter failed at {},{}", chunkX, chunkZ, exception);
            return true;
        }
    }

    private static boolean filterStructureChunkUnsafe(
            ChunkGeneratorStructureState state,
            StructurePlacement placement,
            int chunkX,
            int chunkZ
    ) {
        PlacementContext context = PlacementContextRegistry.contextForState(state);
        if (context == null) {
            return true;
        }
        int depth = DISTANCE_DEPTH.get();
        if (depth == 0) {
            Boolean cached = context.filterResult(placement, chunkX, chunkZ);
            if (cached != null) {
                return cached;
            }
        }

        boolean allowed = true;
        SetInfo current = context.setInfo(placement);
        if (current != null && !current.exempt() && current.rule().distance().minGapChunks() > 0) {
            if (placement instanceof RandomSpreadStructurePlacement randomSpread) {
                RelocationResult result = context.relocationResult(randomSpread, state.getLevelSeed(), chunkX, chunkZ);
                if (result != null && !result.valid()
                        && result.pos().x() == chunkX && result.pos().z() == chunkZ) {
                    allowed = false;
                }
            }

            if (allowed && depth == 0) {
                for (Holder<StructureSet> holder : state.possibleStructureSets()) {
                    SetInfo other = context.setInfo(holder.value().placement());
                    if (other == null || other == current || other.holder() == current.holder() || other.exempt()) {
                        continue;
                    }
                    if (!current.yieldsTo(other)) {
                        continue;
                    }
                    DISTANCE_DEPTH.set(depth + 1);
                    try {
                        if (state.hasStructureChunkInRange(
                                holder,
                                chunkX,
                                chunkZ,
                                current.rule().distance().minGapChunks()
                        )) {
                            COUNTERS.distanceRejects.increment();
                            allowed = false;
                            break;
                        }
                    } finally {
                        DISTANCE_DEPTH.set(depth);
                    }
                }
            }
        }

        if (depth == 0) {
            context.cacheFilter(placement, chunkX, chunkZ, allowed);
        }
        return allowed;
    }

    public static boolean allowGenerationPoint(Structure structure, Structure.GenerationContext generationContext) {
        try {
            return allowGenerationPointUnsafe(structure, generationContext);
        } catch (RuntimeException exception) {
            LOGGER.error("Ground Rules flatness check failed", exception);
            return true;
        }
    }

    private static boolean allowGenerationPointUnsafe(Structure structure, Structure.GenerationContext generationContext) {
        StructureInfo info = INDEX.get().byStructure(structure);
        if (info == null) {
            return true;
        }
        PlacementContext context = PlacementContextRegistry.contextForGenerator(generationContext.chunkGenerator());
        if (context == null) {
            return true;
        }
        StructureRule rule = RULES.get().resolve(context.dimensionId(), info.idString(), info.tags());
        if (!rule.enabled() || !rule.flatness().enabled()) {
            return true;
        }
        if (isFallbackInvalid(info, context, generationContext.chunkPos())) {
            COUNTERS.flatnessRejects.increment();
            return false;
        }

        int centerX = generationContext.chunkPos().getMiddleBlockX();
        int centerZ = generationContext.chunkPos().getMiddleBlockZ();
        HeightMetrics metrics = HeightMetrics.sample(context, centerX, centerZ, rule.flatness(), rule.flatness().sampleStep());
        boolean passes = metrics.passes(rule.flatness());
        if (!passes) {
            COUNTERS.flatnessRejects.increment();
        }
        if (DEBUG.get()) {
            LOGGER.info("Ground Rules flatness {} at {}: relief={}, slope={}, water={}, lava={}",
                    passes ? "pass" : "fail", generationContext.chunkPos(),
                    metrics.relief(), metrics.maxSlope(), metrics.water(), metrics.lava());
        }
        return passes;
    }

    private static boolean isFallbackInvalid(StructureInfo info, PlacementContext context, ChunkPos chunkPos) {
        for (SetInfo set : context.setInfos()) {
            boolean contains = set.structures().stream().anyMatch(candidate -> candidate.structure() == info.structure());
            if (!contains) {
                continue;
            }
            StructurePlacement placement = set.holder().value().placement();
            if (!(placement instanceof RandomSpreadStructurePlacement randomSpread)) {
                continue;
            }
            RelocationResult result = context.relocationResult(
                    randomSpread,
                    context.state().getLevelSeed(),
                    chunkPos.x(),
                    chunkPos.z()
            );
            if (result != null && !result.valid() && result.pos().equals(chunkPos)) {
                return true;
            }
        }
        return false;
    }

    public static TerrainAdjustment terrainAdaptation(Structure structure, TerrainAdjustment vanilla) {
        try {
            StructureInfo info = INDEX.get().byStructure(structure);
            if (info == null) {
                return vanilla;
            }
            StructureRule rule = RULES.get().resolve("minecraft:overworld", info.idString(), info.tags());
            return rule.adaptation() == dev.vornmc.groundrules.config.AdaptationPolicy.FORCE_NONE
                    ? TerrainAdjustment.NONE
                    : vanilla;
        } catch (RuntimeException exception) {
            LOGGER.error("Ground Rules terrain adaptation failed", exception);
            return vanilla;
        }
    }

    public static RuleSet rules() {
        return RULES.get();
    }

    public static StructureIndex index() {
        return INDEX.get();
    }

    public static boolean debug() {
        return DEBUG.get();
    }

    public static void setDebug(boolean value) {
        DEBUG.set(value);
    }

    public static Counters counters() {
        return COUNTERS;
    }

    public static final class Counters {
        public final LongAdder relocationAttempts = new LongAdder();
        public final LongAdder relocated = new LongAdder();
        public final LongAdder fallbacks = new LongAdder();
        public final LongAdder distanceRejects = new LongAdder();
        public final LongAdder flatnessRejects = new LongAdder();
    }
}
