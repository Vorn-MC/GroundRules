package dev.vornmc.groundrules.config;

public record StructureRule(
        boolean enabled,
        int priority,
        DistanceRule distance,
        FlatnessRule flatness,
        RelocationRule relocation,
        AdaptationPolicy adaptation
) {
    public static StructureRule base() {
        return new StructureRule(
                true,
                100,
                DistanceRule.defaults(),
                FlatnessRule.defaults(),
                RelocationRule.defaults(),
                AdaptationPolicy.REJECT_STEEP
        );
    }

    public StructureRule clamped() {
        return new StructureRule(
                enabled,
                Math.max(0, Math.min(10_000, priority)),
                distance == null ? DistanceRule.defaults() : distance.clamped(),
                flatness == null ? FlatnessRule.defaults() : flatness.clamped(),
                relocation == null ? RelocationRule.defaults() : relocation.clamped(),
                adaptation == null ? AdaptationPolicy.REJECT_STEEP : adaptation
        );
    }
}
