package dev.vornmc.groundrules.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record GroundRulesConfig(
        boolean enabled,
        String preset,
        boolean debug,
        boolean lateValidation,
        StructureRule defaults,
        Map<String, RulePatch> dimensions,
        List<StructureEntry> structures,
        List<String> tagOrder
) {
    public static final List<String> DEFAULT_TAG_ORDER = List.of(
            "#groundrules:surface",
            "#groundrules:aquatic",
            "#groundrules:nether",
            "#groundrules:end",
            "#groundrules:underground",
            "#groundrules:exempt"
    );

    public static GroundRulesConfig defaultConfig() {
        Map<String, RulePatch> dimensions = new LinkedHashMap<>();
        dimensions.put("minecraft:the_nether", dimensionOff());
        dimensions.put("minecraft:the_end", dimensionOff());

        List<StructureEntry> structures = new ArrayList<>();
        structures.add(entry("#groundrules:surface", new RulePatch(
                null, null, null,
                new RulePatch.FlatnessPatch(true, HeightmapType.WORLD_SURFACE_WG, null, null, null, null, false, false),
                new RulePatch.RelocationPatch(true, null, null, null, null, null),
                null
        )));
        structures.add(entry("#groundrules:aquatic", new RulePatch(
                null, null, null,
                new RulePatch.FlatnessPatch(true, HeightmapType.OCEAN_FLOOR_WG, null, null, null, null, true, false),
                new RulePatch.RelocationPatch(true, null, null, null, null, null),
                null
        )));
        structures.add(entry("#groundrules:underground", new RulePatch(
                null, null,
                new RulePatch.DistancePatch(0, null, null),
                new RulePatch.FlatnessPatch(false, null, null, null, null, null, null, null),
                new RulePatch.RelocationPatch(false, null, null, null, null, null),
                null
        )));
        structures.add(entry("#groundrules:nether", dimensionOffPatch()));
        structures.add(entry("#groundrules:end", dimensionOffPatch()));
        structures.add(entry("#groundrules:exempt", new RulePatch(false, null, null, null, null, null)));

        structures.add(entry("minecraft:stronghold", priority(0)));
        structures.add(entry("minecraft:mineshaft*", priority(0)));
        structures.add(entry("minecraft:buried_treasure", priority(0)));
        structures.add(entry("minecraft:village_*", priority(10)));
        structures.add(entry("minecraft:ancient_city", priority(15)));
        structures.add(entry("minecraft:trial_chambers", priority(15)));
        structures.add(entry("minecraft:monument", priority(20)));
        structures.add(entry("minecraft:pillager_outpost", priority(30)));
        structures.add(entry("minecraft:ruined_portal*", priority(40)));
        structures.add(entry("minecraft:trail_ruins", priority(40)));
        structures.add(entry("minecraft:abandoned_camp_*", priority(50)));

        return new GroundRulesConfig(
                true,
                Preset.BALANCED.id(),
                false,
                true,
                StructureRule.base(),
                dimensions,
                structures,
                DEFAULT_TAG_ORDER
        );
    }

    private static RulePatch dimensionOff() {
        return dimensionOffPatch();
    }

    private static RulePatch dimensionOffPatch() {
        return new RulePatch(
                null, null,
                new RulePatch.DistancePatch(0, null, null),
                new RulePatch.FlatnessPatch(false, null, null, null, null, null, null, null),
                new RulePatch.RelocationPatch(false, null, null, null, null, null),
                AdaptationPolicy.VANILLA
        );
    }

    private static RulePatch priority(int priority) {
        return new RulePatch(null, priority, null, null, null, null);
    }

    private static StructureEntry entry(String selector, RulePatch patch) {
        return new StructureEntry(StructureSelector.parse(selector), patch);
    }
}
