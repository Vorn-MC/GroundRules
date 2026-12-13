package dev.vornmc.groundrules.config;

public record RelocationRule(
        boolean enabled,
        int maxRadiusChunks,
        int maxCandidates,
        int coarseStep,
        int refineStep,
        boolean requireBiome
) {
    public static RelocationRule defaults() {
        return new RelocationRule(true, 4, 8, 16, 4, true);
    }

    public RelocationRule clamped() {
        return new RelocationRule(
                enabled,
                Math.max(0, Math.min(16, maxRadiusChunks)),
                Math.max(1, Math.min(256, maxCandidates)),
                Math.max(1, Math.min(64, coarseStep)),
                Math.max(1, Math.min(32, refineStep)),
                requireBiome
        );
    }
}
