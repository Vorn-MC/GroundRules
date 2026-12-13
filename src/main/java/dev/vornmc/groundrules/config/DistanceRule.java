package dev.vornmc.groundrules.config;

public record DistanceRule(int minGapChunks, int minGapBlocks, boolean checkVertical) {
    public static DistanceRule defaults() {
        return new DistanceRule(4, 64, false);
    }

    public DistanceRule clamped() {
        return new DistanceRule(
                Math.max(0, Math.min(64, minGapChunks)),
                Math.max(0, Math.min(512, minGapBlocks)),
                checkVertical
        );
    }
}
