package dev.vornmc.groundrules.config;

public record FlatnessRule(
        boolean enabled,
        HeightmapType heightmap,
        int sampleStep,
        int footprintRadius,
        int maxRelief,
        double maxSlope,
        boolean allowWater,
        boolean allowLava
) {
    public static FlatnessRule defaults() {
        return new FlatnessRule(true, HeightmapType.WORLD_SURFACE_WG, 4, 16, 3, 0.75, false, false);
    }

    public FlatnessRule clamped() {
        return new FlatnessRule(
                enabled,
                heightmap == null ? HeightmapType.WORLD_SURFACE_WG : heightmap,
                Math.max(1, Math.min(32, sampleStep)),
                Math.max(1, Math.min(128, footprintRadius)),
                Math.max(0, Math.min(256, maxRelief)),
                Math.max(0.0, Math.min(10.0, maxSlope)),
                allowWater,
                allowLava
        );
    }

    public boolean isStricterThan(FlatnessRule other) {
        return maxRelief < other.maxRelief || maxSlope < other.maxSlope;
    }
}
