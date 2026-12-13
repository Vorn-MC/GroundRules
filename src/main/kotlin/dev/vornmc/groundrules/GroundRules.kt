package dev.vornmc.groundrules

import dev.vornmc.groundrules.classify.StructureIndex
import dev.vornmc.groundrules.classify.StructureInfo
import dev.vornmc.groundrules.config.AdaptationPolicy
import dev.vornmc.groundrules.config.ConfigLoader
import dev.vornmc.groundrules.config.ConfigWriter
import dev.vornmc.groundrules.config.GroundRulesConfig
import dev.vornmc.groundrules.config.Preset
import dev.vornmc.groundrules.config.RuleSet
import dev.vornmc.groundrules.config.StructureRule
import dev.vornmc.groundrules.placement.HeightMetrics
import dev.vornmc.groundrules.placement.PlacementContext
import dev.vornmc.groundrules.placement.PlacementContextRegistry
import dev.vornmc.groundrules.placement.RelocationResult
import dev.vornmc.groundrules.placement.SetInfo
import net.minecraft.core.Holder
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.LevelHeightAccessor
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructureSet
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.LongAdder

object GroundRules {
    const val MOD_ID = "groundrules"

    @JvmField
    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    @Volatile
    private var configDir: Path = Path.of("config", MOD_ID)

    private val RULES = AtomicReference(RuleSet(GroundRulesConfig.defaultConfig()))
    private val INDEX = AtomicReference(StructureIndex.empty())
    private val DEBUG = AtomicBoolean(false)
    private val COUNTERS = Counters()
    private val DISTANCE_DEPTH: ThreadLocal<Int> = ThreadLocal.withInitial { 0 }

    @JvmStatic
    fun initialize(directory: Path) {
        configDir = directory
        LOGGER.info("Ground Rules initialized")
        loadConfig(null)
    }

    @JvmStatic
    fun onServerStarting(server: MinecraftServer) {
        loadConfig(server)
    }

    @JvmStatic
    fun onServerStarted(server: MinecraftServer) {
        for (level in server.allLevels) {
            PlacementContextRegistry.registerLevel(level, RULES.get(), INDEX.get())
        }
        LOGGER.info(
            "Ground Rules ready: {} structures, {} rules, {} placement contexts",
            INDEX.get().size(),
            RULES.get().entryCount(),
            PlacementContextRegistry.size()
        )
    }

    @JvmStatic
    fun onServerStopping() {
        PlacementContextRegistry.clear()
        INDEX.set(StructureIndex.empty())
    }

    @JvmStatic
    fun reloadConfig(server: MinecraftServer) {
        loadConfig(server)
    }

    private fun loadConfig(server: MinecraftServer?) {
        val config = ConfigLoader.load(configPath())
        val rules = RuleSet(config)
        RULES.set(rules)
        DEBUG.set(config.debug)

        if (server != null) {
            try {
                val index = StructureIndex.build(server)
                INDEX.set(index)
                PlacementContextRegistry.rebuildAll(rules, index)
                LOGGER.info(
                    "Ground Rules config loaded: preset={}, structures={}, rules={}",
                    config.preset,
                    index.size(),
                    rules.entryCount()
                )
            } catch (exception: Exception) {
                LOGGER.warn("Ground Rules could not build the structure index", exception)
            }
        } else {
            LOGGER.info("Ground Rules config loaded: preset={}, rules={}", config.preset, rules.entryCount())
        }
    }

    @JvmStatic
    fun applyPreset(server: MinecraftServer, preset: Preset) {
        ConfigWriter.writePreset(configPath(), preset)
        loadConfig(server)
    }

    @JvmStatic
    fun configPath(): Path = configDir.resolve("config.json")

    @JvmStatic
    fun registerContext(
        state: ChunkGeneratorStructureState,
        generator: ChunkGenerator,
        heightAccessor: LevelHeightAccessor,
        dimensionId: String
    ) {
        try {
            PlacementContextRegistry.register(
                state, generator, heightAccessor, dimensionId, RULES.get(), INDEX.get()
            )
        } catch (exception: RuntimeException) {
            LOGGER.error("Ground Rules context registration failed for {}", dimensionId, exception)
        }
    }

    @JvmStatic
    fun relocate(
        placement: RandomSpreadStructurePlacement,
        seed: Long,
        chunkX: Int,
        chunkZ: Int,
        original: ChunkPos
    ): ChunkPos {
        return try {
            val context = PlacementContextRegistry.contextForPlacement(placement, seed) ?: return original
            val result = context.relocationResult(placement, seed, chunkX, chunkZ) ?: return original
            COUNTERS.relocationAttempts.increment()
            if (!result.valid) {
                COUNTERS.fallbacks.increment()
            } else if (result.movedChunks > 0) {
                COUNTERS.relocated.increment()
            }
            result.pos
        } catch (exception: RuntimeException) {
            LOGGER.error("Ground Rules relocation failed at {},{}", chunkX, chunkZ, exception)
            original
        }
    }

    @JvmStatic
    fun filterStructureChunk(
        state: ChunkGeneratorStructureState,
        placement: StructurePlacement,
        chunkX: Int,
        chunkZ: Int
    ): Boolean {
        return try {
            filterStructureChunkUnsafe(state, placement, chunkX, chunkZ)
        } catch (exception: RuntimeException) {
            LOGGER.error("Ground Rules distance filter failed at {},{}", chunkX, chunkZ, exception)
            true
        }
    }

    private fun filterStructureChunkUnsafe(
        state: ChunkGeneratorStructureState,
        placement: StructurePlacement,
        chunkX: Int,
        chunkZ: Int
    ): Boolean {
        val context = PlacementContextRegistry.contextForState(state) ?: return true
        val depth = DISTANCE_DEPTH.get()
        if (depth == 0) {
            val cached = context.filterResult(placement, chunkX, chunkZ)
            if (cached != null) return cached
        }

        var allowed = true
        val current = context.setInfo(placement)
        if (current != null && !current.exempt && current.rule.distance.minGapChunks > 0) {
            if (placement is RandomSpreadStructurePlacement) {
                val result = context.relocationResult(placement, state.levelSeed, chunkX, chunkZ)
                if (result != null && !result.valid &&
                    result.pos.x == chunkX && result.pos.z == chunkZ
                ) {
                    allowed = false
                }
            }

            if (allowed && depth == 0) {
                for (holder in state.possibleStructureSets()) {
                    val other = context.setInfo(holder.value().placement())
                    if (other == null || other == current || other.holder == current.holder || other.exempt) {
                        continue
                    }
                    if (!current.yieldsTo(other)) {
                        continue
                    }
                    DISTANCE_DEPTH.set(depth + 1)
                    try {
                        if (state.hasStructureChunkInRange(
                                holder,
                                chunkX,
                                chunkZ,
                                current.rule.distance.minGapChunks
                            )
                        ) {
                            COUNTERS.distanceRejects.increment()
                            allowed = false
                            break
                        }
                    } finally {
                        DISTANCE_DEPTH.set(depth)
                    }
                }
            }
        }

        if (depth == 0) {
            context.cacheFilter(placement, chunkX, chunkZ, allowed)
        }
        return allowed
    }

    @JvmStatic
    fun allowGenerationPoint(structure: Structure, generationContext: Structure.GenerationContext): Boolean {
        return try {
            allowGenerationPointUnsafe(structure, generationContext)
        } catch (exception: RuntimeException) {
            LOGGER.error("Ground Rules flatness check failed", exception)
            true
        }
    }

    private fun allowGenerationPointUnsafe(
        structure: Structure,
        generationContext: Structure.GenerationContext
    ): Boolean {
        val info = INDEX.get().byStructure(structure) ?: return true
        val context = PlacementContextRegistry.contextForGenerator(generationContext.chunkGenerator())
            ?: return true
        val rule = RULES.get().resolve(context.dimensionId, info.idString(), info.tags)
        if (!rule.enabled || !rule.flatness.enabled) {
            return true
        }
        val centerX = generationContext.chunkPos().middleBlockX
        val centerZ = generationContext.chunkPos().middleBlockZ
        val metrics = HeightMetrics.sample(
            context, centerX, centerZ, rule.flatness, rule.flatness.sampleStep
        )
        val passes = metrics.passes(rule.flatness)
        if (!passes) {
            COUNTERS.flatnessRejects.increment()
            return false
        }
        if (isFallbackInvalid(info, context, generationContext.chunkPos())) {
            COUNTERS.flatnessRejects.increment()
            return false
        }
        if (DEBUG.get()) {
            LOGGER.info(
                "Ground Rules flatness {} at {}: relief={}, slope={}, water={}, lava={}",
                if (passes) "pass" else "fail",
                generationContext.chunkPos(),
                metrics.relief,
                metrics.maxSlope,
                metrics.water,
                metrics.lava
            )
        }
        return passes
    }

    private fun isFallbackInvalid(info: StructureInfo, context: PlacementContext, chunkPos: ChunkPos): Boolean {
        for (set in context.setInfos()) {
            if (!set.structureRules.containsKey(info)) {
                continue
            }
            val placement = set.holder.value().placement()
            if (placement !is RandomSpreadStructurePlacement) {
                continue
            }
            val result = context.relocationResult(
                placement,
                context.state.levelSeed,
                chunkPos.x,
                chunkPos.z
            )
            if (result != null && !result.valid && result.pos == chunkPos) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun terrainAdaptation(structure: Structure, vanilla: TerrainAdjustment): TerrainAdjustment {
        return try {
            val info = INDEX.get().byStructure(structure) ?: return vanilla
            val rule = RULES.get().resolve("minecraft:overworld", info.idString(), info.tags)
            if (rule.adaptation == AdaptationPolicy.FORCE_NONE) TerrainAdjustment.NONE else vanilla
        } catch (exception: RuntimeException) {
            LOGGER.error("Ground Rules terrain adaptation failed", exception)
            vanilla
        }
    }

    @JvmStatic
    fun rules(): RuleSet = RULES.get()

    @JvmStatic
    fun index(): StructureIndex = INDEX.get()

    @JvmStatic
    fun debug(): Boolean = DEBUG.get()

    @JvmStatic
    fun setDebug(value: Boolean) {
        DEBUG.set(value)
    }

    @JvmStatic
    fun counters(): Counters = COUNTERS

    class Counters {
        @JvmField
        val relocationAttempts = LongAdder()

        @JvmField
        val relocated = LongAdder()

        @JvmField
        val fallbacks = LongAdder()

        @JvmField
        val distanceRejects = LongAdder()

        @JvmField
        val flatnessRejects = LongAdder()
    }
}
