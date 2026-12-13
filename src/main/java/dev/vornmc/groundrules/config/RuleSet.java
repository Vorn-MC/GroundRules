package dev.vornmc.groundrules.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RuleSet {
    private final GroundRulesConfig config;
    private final Map<String, List<RulePatch>> tagPatches;
    private final List<StructureEntry> motifEntries;
    private final Map<String, List<RulePatch>> exactPatches;
    private final List<String> tagOrder;

    public RuleSet(GroundRulesConfig config) {
        this.config = config;
        this.tagPatches = new LinkedHashMap<>();
        this.exactPatches = new LinkedHashMap<>();
        List<StructureEntry> motifs = new ArrayList<>();

        for (StructureEntry entry : config.structures()) {
            StructureSelector selector = entry.selector();
            switch (selector.type()) {
                case TAG -> tagPatches.computeIfAbsent(selector.pattern(), ignored -> new ArrayList<>()).add(entry.patch());
                case MOTIF -> motifs.add(entry);
                case EXACT -> exactPatches.computeIfAbsent(selector.pattern(), ignored -> new ArrayList<>()).add(entry.patch());
            }
        }

        motifs.sort(Comparator.comparing(StructureEntry::selector, StructureSelector.SPECIFICITY.reversed()));
        this.motifEntries = List.copyOf(motifs);
        List<String> order = new ArrayList<>(config.tagOrder().isEmpty()
                ? GroundRulesConfig.DEFAULT_TAG_ORDER
                : config.tagOrder());
        for (String tag : tagPatches.keySet()) {
            if (!order.contains(tag)) {
                order.add(tag);
            }
        }
        this.tagOrder = List.copyOf(order);
    }

    public StructureRule resolve(String dimensionId, String structureId, Set<String> tags) {
        StructureRule rule = config.defaults();
        if (!config.enabled()) {
            return new StructureRule(false, rule.priority(), rule.distance(), rule.flatness(), rule.relocation(), rule.adaptation());
        }

        RulePatch dimensionPatch = config.dimensions().get(dimensionId);
        if (dimensionPatch != null) {
            rule = dimensionPatch.apply(rule);
        }

        for (String tag : tagOrder) {
            if (!tags.contains(tag)) {
                continue;
            }
            List<RulePatch> patches = tagPatches.get(tag);
            if (patches != null) {
                for (RulePatch patch : patches) {
                    rule = patch.apply(rule);
                }
            }
        }

        for (StructureEntry entry : motifEntries) {
            if (entry.selector().matches(structureId, tags)) {
                rule = entry.patch().apply(rule);
                break;
            }
        }

        List<RulePatch> exact = exactPatches.get(structureId);
        if (exact != null) {
            for (RulePatch patch : exact) {
                rule = patch.apply(rule);
            }
        }

        return rule;
    }

    public GroundRulesConfig config() {
        return config;
    }

    public List<StructureEntry> entries() {
        return config.structures();
    }

    public int entryCount() {
        return config.structures().size();
    }

    public List<String> tagOrder() {
        return tagOrder;
    }
}
