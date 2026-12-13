package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.classify.StructureInfo;
import dev.vornmc.groundrules.config.HeightmapType;
import dev.vornmc.groundrules.config.RelocationRule;
import dev.vornmc.groundrules.config.StructureRule;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RelocationPlanner {
    private RelocationPlanner() {
    }

    public static List<ChunkCandidate> candidates(
            int originalX,
            int originalZ,
            int spacing,
            int separation,
            int maxRadiusChunks,
            int maxCandidates
    ) {
        int cellX = Math.floorDiv(originalX, spacing);
        int cellZ = Math.floorDiv(originalZ, spacing);
        int minX = cellX * spacing;
        int minZ = cellZ * spacing;
        int maxX = minX + spacing - separation - 1;
        int maxZ = minZ + spacing - separation - 1;
        int radius = Math.max(0, maxRadiusChunks);

        List<ChunkCandidate> candidates = new ArrayList<>();
        int fromX = Math.max(minX, originalX - radius);
        int toX = Math.min(maxX, originalX + radius);
        int fromZ = Math.max(minZ, originalZ - radius);
        int toZ = Math.min(maxZ, originalZ + radius);
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                candidates.add(new ChunkCandidate(x, z));
            }
        }
        candidates.sort(Comparator
                .comparingInt((ChunkCandidate candidate) -> candidate.distanceSquared(originalX, originalZ))
                .thenComparingInt(ChunkCandidate::x)
                .thenComparingInt(ChunkCandidate::z));

        int limit = Math.max(1, maxCandidates);
        if (candidates.size() > limit) {
            return List.copyOf(candidates.subList(0, limit));
        }
        return List.copyOf(candidates);
    }

    public static RelocationResult plan(
            PlacementContext context,
            RandomSpreadStructurePlacement placement,
            SetInfo set,
            ChunkPos original
    ) {
        RelocationRule relocation = set.rule().relocation();
        if (set.exempt() || !set.rule().enabled() || !relocation.enabled()) {
            return new RelocationResult(original, true, 0, null);
        }

        int spacing = placement.spacing();
        int separation = placement.separation();
        List<ChunkCandidate> candidates = candidates(
                original.x(),
                original.z(),
                spacing,
                separation,
                relocation.maxRadiusChunks(),
                relocation.maxCandidates()
        );

        for (ChunkCandidate candidate : candidates) {
            if (candidate.x() != original.x() || candidate.z() != original.z()) {
                if (!placement.applyAdditionalChunkRestrictions(candidate.x(), candidate.z(), context.state().getLevelSeed())) {
                    continue;
                }
            }

            int centerX = candidate.x() * 16 + 8;
            int centerZ = candidate.z() * 16 + 8;
            int surfaceY = relocation.requireBiome()
                    ? context.heightAt(centerX, centerZ, HeightmapType.WORLD_SURFACE_WG)
                    : 0;

            for (StructureInfo info : set.structures()) {
                if (relocation.requireBiome() && !context.hasBiomeAt(info, centerX, surfaceY, centerZ)) {
                    continue;
                }
                StructureRule structureRule = set.structureRules().get(info);
                if (structureRule == null || !structureRule.enabled()) {
                    continue;
                }
                HeightMetrics metrics = null;
                if (structureRule.flatness().enabled()) {
                    int coarseStep = Math.max(structureRule.flatness().sampleStep(), relocation.coarseStep());
                    metrics = HeightMetrics.sampleThree(context, centerX, centerZ, structureRule.flatness(), coarseStep);
                    if (!metrics.passes(structureRule.flatness())) {
                        continue;
                    }
                }

                int moved = Math.max(Math.abs(candidate.x() - original.x()), Math.abs(candidate.z() - original.z()));
                return new RelocationResult(new ChunkPos(candidate.x(), candidate.z()), true, moved, metrics);
            }
        }

        if (spacing - separation <= 1) {
            return new RelocationResult(original, true, 0, null);
        }

        ChunkCandidate fallback = candidates.stream()
                .filter(candidate -> candidate.x() != original.x() || candidate.z() != original.z())
                .findFirst()
                .orElse(null);
        if (fallback == null) {
            return new RelocationResult(original, true, 0, null);
        }

        StructureRule fallbackRule = set.structureRules().values().stream().findFirst().orElse(null);
        HeightMetrics metrics = fallbackRule != null && fallbackRule.flatness().enabled()
                ? HeightMetrics.sampleThree(
                        context,
                        fallback.x() * 16 + 8,
                        fallback.z() * 16 + 8,
                        fallbackRule.flatness(),
                        fallbackRule.flatness().sampleStep()
                )
                : null;
        int moved = Math.max(Math.abs(fallback.x() - original.x()), Math.abs(fallback.z() - original.z()));
        return new RelocationResult(new ChunkPos(fallback.x(), fallback.z()), false, moved, metrics);
    }
}
