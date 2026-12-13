package dev.vornmc.groundrules.config;

import java.util.Locale;

public enum Preset {
    LIGHT("light", 3, 5, 1.0),
    BALANCED("balanced", 4, 3, 0.75),
    STRICT("strict", 6, 2, 0.5);

    private final String id;
    private final int minGapChunks;
    private final int maxRelief;
    private final double maxSlope;

    Preset(String id, int minGapChunks, int maxRelief, double maxSlope) {
        this.id = id;
        this.minGapChunks = minGapChunks;
        this.maxRelief = maxRelief;
        this.maxSlope = maxSlope;
    }

    public String id() {
        return id;
    }

    public int minGapChunks() {
        return minGapChunks;
    }

    public int maxRelief() {
        return maxRelief;
    }

    public double maxSlope() {
        return maxSlope;
    }

    public static Preset parse(String value, Preset fallback) {
        if (value == null) {
            return fallback;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (Preset preset : values()) {
            if (preset.id.equals(normalized)) {
                return preset;
            }
        }
        return fallback;
    }
}
