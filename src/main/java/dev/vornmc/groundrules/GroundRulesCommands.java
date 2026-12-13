package dev.vornmc.groundrules;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import dev.vornmc.groundrules.classify.StructureInfo;
import dev.vornmc.groundrules.compat.PermissionCompat;
import dev.vornmc.groundrules.config.Preset;
import dev.vornmc.groundrules.config.StructureRule;
import dev.vornmc.groundrules.placement.HeightMetrics;
import dev.vornmc.groundrules.placement.PlacementContext;
import dev.vornmc.groundrules.placement.PlacementContextRegistry;
import dev.vornmc.groundrules.placement.RelocationResult;
import dev.vornmc.groundrules.placement.SetInfo;
import dev.vornmc.groundrules.placement.VanillaPlacement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.Locale;
import java.util.stream.Collectors;

public final class GroundRulesCommands {
    private GroundRulesCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("groundrules"));
        dispatcher.register(build("gr"));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> build(String name) {
        return Commands.literal(name)
                .then(Commands.literal("status")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .executes(GroundRulesCommands::status))
                .then(Commands.literal("reload")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
                        .executes(GroundRulesCommands::reload))
                .then(Commands.literal("list")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .executes(context -> list(context, null)))
                .then(Commands.literal("why")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .then(Commands.argument("pos", ColumnPosArgument.columnPos())
                                .executes(GroundRulesCommands::why)))
                .then(Commands.literal("preset")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
                        .then(Commands.literal("light").executes(context -> preset(context, Preset.LIGHT)))
                        .then(Commands.literal("balanced").executes(context -> preset(context, Preset.BALANCED)))
                        .then(Commands.literal("strict").executes(context -> preset(context, Preset.STRICT))))
                .then(Commands.literal("debug")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .then(Commands.literal("on").executes(context -> debug(context, true)))
                        .then(Commands.literal("off").executes(context -> debug(context, false))))
                .then(Commands.literal("tags")
                        .requires(PermissionCompat.require(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .executes(GroundRulesCommands::tags));
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var config = GroundRules.rules().config();
        var counters = GroundRules.counters();
        source.sendSuccess(() -> Component.literal(
                "Ground Rules: enabled=" + config.enabled()
                        + " preset=" + config.preset()
                        + " structures=" + GroundRules.index().size()
                        + " rules=" + GroundRules.rules().entryCount()
                        + " contexts=" + PlacementContextRegistry.size()
        ), false);
        source.sendSuccess(() -> Component.literal(
                "Counters: relocation=" + counters.relocationAttempts.sum()
                        + " moved=" + counters.relocated.sum()
                        + " fallback=" + counters.fallbacks.sum()
                        + " distanceRejects=" + counters.distanceRejects.sum()
                        + " flatnessRejects=" + counters.flatnessRejects.sum()
        ), false);
        source.sendSuccess(() -> Component.literal("Config: " + GroundRules.configPath()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        GroundRules.reloadConfig(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.literal(
                "Ground Rules reloaded: structures=" + GroundRules.index().size()
                        + " rules=" + GroundRules.rules().entryCount()
        ), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int list(CommandContext<CommandSourceStack> context, String filter) {
        CommandSourceStack source = context.getSource();
        if (GroundRules.index().size() == 0) {
            source.sendFailure(Component.literal("Ground Rules: structure index is not ready yet"));
            return 0;
        }
        String dimension = source.getLevel().dimension().identifier().toString();
        String needle = filter == null ? null : filter.toLowerCase(Locale.ROOT);
        int shown = 0;
        for (StructureInfo info : GroundRules.index().all()) {
            if (needle != null && !info.idString().toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            StructureRule rule = GroundRules.rules().resolve(dimension, info.idString(), info.tags());
            String line = info.idString()
                    + " enabled=" + rule.enabled()
                    + " priority=" + rule.priority()
                    + " gap=" + rule.distance().minGapChunks()
                    + " flat=" + rule.flatness().enabled()
                    + "(" + rule.flatness().maxRelief() + "," + rule.flatness().maxSlope() + ")"
                    + " relocate=" + rule.relocation().enabled()
                    + " tags=" + info.tags().stream().sorted().collect(Collectors.joining(","));
            source.sendSuccess(() -> Component.literal(line), false);
            shown++;
        }
        int count = shown;
        source.sendSuccess(() -> Component.literal("Ground Rules: " + count + " structure(s) listed"), false);
        return shown;
    }

    private static int why(CommandContext<CommandSourceStack> context) {
        ColumnPos pos = ColumnPosArgument.getColumnPos(context, "pos");
        int chunkX = pos.x() >> 4;
        int chunkZ = pos.z() >> 4;
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        PlacementContext placementContext = PlacementContextRegistry.contextForState(state);
        if (placementContext == null) {
            placementContext = PlacementContextRegistry.registerLevel(level, GroundRules.rules(), GroundRules.index());
        }
        ChunkPos queried = new ChunkPos(chunkX, chunkZ);
        boolean found = false;

        try {
            for (Holder<StructureSet> holder : state.possibleStructureSets()) {
                SetInfo set = placementContext.setInfo(holder.value().placement());
                if (set == null || set.structures().isEmpty()) {
                    continue;
                }
                StructurePlacement placement = holder.value().placement();
                if (!(placement instanceof RandomSpreadStructurePlacement randomSpread)) {
                    continue;
                }
                RelocationResult result = placementContext.relocationResult(
                        randomSpread,
                        state.getLevelSeed(),
                        chunkX,
                        chunkZ
                );
                if (result == null) {
                    continue;
                }
                ChunkPos original = VanillaPlacement.original(randomSpread, state.getLevelSeed(), chunkX, chunkZ);
                if (!result.pos().equals(queried) && !original.equals(queried)) {
                    continue;
                }
                found = true;
                String structures = set.structures().stream()
                        .map(StructureInfo::idString)
                        .sorted()
                        .collect(Collectors.joining(","));
                String metrics = describeMetrics(result.metrics());
                String line = set.id()
                        + " structures=[" + structures + "]"
                        + " final=(" + result.pos().x() + "," + result.pos().z() + ")"
                        + " valid=" + result.valid()
                        + " moved=" + result.movedChunks()
                        + metrics;
                source.sendSuccess(() -> Component.literal(line), false);
            }
        } catch (RuntimeException exception) {
            GroundRules.LOGGER.error("Ground Rules /why failed for chunk {}", queried, exception);
            source.sendFailure(Component.literal("Ground Rules /why failed: " + exception));
            return 0;
        }

        if (!found) {
            source.sendSuccess(() -> Component.literal("Ground Rules: no structure decision for chunk " + queried), false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static String describeMetrics(HeightMetrics metrics) {
        if (metrics == null) {
            return " flatness=off";
        }
        return " relief=" + metrics.relief()
                + " slope=" + String.format(Locale.ROOT, "%.2f", metrics.maxSlope())
                + " water=" + metrics.water()
                + " lava=" + metrics.lava();
    }

    private static int preset(CommandContext<CommandSourceStack> context, Preset preset) {
        GroundRules.applyPreset(context.getSource().getServer(), preset);
        context.getSource().sendSuccess(() -> Component.literal("Ground Rules preset applied: " + preset.id()), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int debug(CommandContext<CommandSourceStack> context, boolean value) {
        GroundRules.setDebug(value);
        context.getSource().sendSuccess(() -> Component.literal("Ground Rules debug=" + value), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int tags(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (GroundRules.index().size() == 0) {
            source.sendFailure(Component.literal("Ground Rules: structure index is not ready yet"));
            return 0;
        }
        for (StructureInfo info : GroundRules.index().all()) {
            String line = info.idString() + " -> " + info.tags().stream().sorted().collect(Collectors.joining(","));
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return Command.SINGLE_SUCCESS;
    }
}
