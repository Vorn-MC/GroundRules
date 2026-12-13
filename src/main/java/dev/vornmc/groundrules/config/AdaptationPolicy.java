package dev.vornmc.groundrules.config;

public enum AdaptationPolicy {
    VANILLA,
    REJECT_STEEP,
    FORCE_NONE;

    public static AdaptationPolicy parse(String value, AdaptationPolicy fallback) {
        if (value == null) {
            return fallback;
        }
        return switch (value.trim().toUpperCase()) {
            case "VANILLA" -> VANILLA;
            case "REJECT_STEEP" -> REJECT_STEEP;
            case "FORCE_NONE" -> FORCE_NONE;
            default -> fallback;
        };
    }
}
