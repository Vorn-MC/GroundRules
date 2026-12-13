package dev.vornmc.groundrules.config;

public record RulePatch(
        Boolean enabled,
        Integer priority,
        DistancePatch distance,
        FlatnessPatch flatness,
        RelocationPatch relocation,
        AdaptationPolicy adaptation
) {
    public static final RulePatch EMPTY = new RulePatch(null, null, null, null, null, null);

    public StructureRule apply(StructureRule base) {
        return new StructureRule(
                enabled == null ? base.enabled() : enabled,
                priority == null ? base.priority() : priority,
                distance == null ? base.distance() : distance.apply(base.distance()),
                flatness == null ? base.flatness() : flatness.apply(base.flatness()),
                relocation == null ? base.relocation() : relocation.apply(base.relocation()),
                adaptation == null ? base.adaptation() : adaptation
        ).clamped();
    }

    public boolean isEmpty() {
        return enabled == null && priority == null && distance == null && flatness == null
                && relocation == null && adaptation == null;
    }

    public record DistancePatch(Integer minGapChunks, Integer minGapBlocks, Boolean checkVertical) {
        public DistanceRule apply(DistanceRule base) {
            return new DistanceRule(
                    minGapChunks == null ? base.minGapChunks() : minGapChunks,
                    minGapBlocks == null ? base.minGapBlocks() : minGapBlocks,
                    checkVertical == null ? base.checkVertical() : checkVertical
            );
        }
    }

    public record FlatnessPatch(
            Boolean enabled,
            HeightmapType heightmap,
            Integer sampleStep,
            Integer footprintRadius,
            Integer maxRelief,
            Double maxSlope,
            Boolean allowWater,
            Boolean allowLava
    ) {
        public FlatnessRule apply(FlatnessRule base) {
            return new FlatnessRule(
                    enabled == null ? base.enabled() : enabled,
                    heightmap == null ? base.heightmap() : heightmap,
                    sampleStep == null ? base.sampleStep() : sampleStep,
                    footprintRadius == null ? base.footprintRadius() : footprintRadius,
                    maxRelief == null ? base.maxRelief() : maxRelief,
                    maxSlope == null ? base.maxSlope() : maxSlope,
                    allowWater == null ? base.allowWater() : allowWater,
                    allowLava == null ? base.allowLava() : allowLava
            );
        }
    }

    public record RelocationPatch(
            Boolean enabled,
            Integer maxRadiusChunks,
            Integer maxCandidates,
            Integer coarseStep,
            Integer refineStep,
            Boolean requireBiome
    ) {
        public RelocationRule apply(RelocationRule base) {
            return new RelocationRule(
                    enabled == null ? base.enabled() : enabled,
                    maxRadiusChunks == null ? base.maxRadiusChunks() : maxRadiusChunks,
                    maxCandidates == null ? base.maxCandidates() : maxCandidates,
                    coarseStep == null ? base.coarseStep() : coarseStep,
                    refineStep == null ? base.refineStep() : refineStep,
                    requireBiome == null ? base.requireBiome() : requireBiome
            );
        }
    }
}
