package dev.vornmc.groundrules.config;

public enum HeightmapType {
    WORLD_SURFACE_WG,
    OCEAN_FLOOR_WG;

    public static HeightmapType parse(String value, HeightmapType fallback) {
        if (value == null) {
            return fallback;
        }
        return switch (value.trim().toUpperCase()) {
            case "WORLD_SURFACE_WG" -> WORLD_SURFACE_WG;
            case "OCEAN_FLOOR_WG" -> OCEAN_FLOOR_WG;
            default -> fallback;
        };
    }
}
