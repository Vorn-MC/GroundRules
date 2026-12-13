package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.classify.StructureIndex;
import dev.vornmc.groundrules.classify.StructureInfo;
import dev.vornmc.groundrules.config.AdaptationPolicy;
import dev.vornmc.groundrules.config.DistanceRule;
import dev.vornmc.groundrules.config.FlatnessRule;
import dev.vornmc.groundrules.config.HeightmapType;
import dev.vornmc.groundrules.config.RelocationRule;
import dev.vornmc.groundrules.config.RuleSet;
import dev.vornmc.groundrules.config.StructureRule;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record SetInfo(
        Holder<StructureSet> holder,
        String id,
        int priority,
        StructureRule rule,
        List<StructureInfo> structures,
        Map<StructureInfo, StructureRule> structureRules,
        boolean exempt
) {
    public static SetInfo create(
            Holder<StructureSet> holder,
            StructureSet set,
            RuleSet rules,
            StructureIndex index,
            String dimensionId
    ) {
        String id = holder.unwrapKey().map(key -> key.identifier().toString()).orElse("unknown");
        List<StructureInfo> enabled = new ArrayList<>();
        Map<StructureInfo, StructureRule> structureRules = new LinkedHashMap<>();
        StructureRule lead = null;
        String leadId = null;
        for (StructureSet.StructureSelectionEntry entry : set.structures()) {
            StructureInfo info = index.byStructure(entry.structure().value());
            if (info == null) {
                continue;
            }
            StructureRule rule = rules.resolve(dimensionId, info.idString(), info.tags());
            if (!rule.enabled()) {
                continue;
            }
            enabled.add(info);
            structureRules.put(info, rule);
            if (lead == null
                    || rule.priority() < lead.priority()
                    || (rule.priority() == lead.priority() && info.idString().compareTo(leadId) < 0)) {
                lead = rule;
                leadId = info.idString();
            }
        }

        if (enabled.isEmpty() || lead == null) {
            StructureRule disabled = new StructureRule(
                    false,
                    1000,
                    DistanceRule.defaults(),
                    FlatnessRule.defaults(),
                    RelocationRule.defaults(),
                    AdaptationPolicy.VANILLA
            );
            return new SetInfo(holder, id, disabled.priority(), disabled, List.of(), Map.of(), true);
        }

        int priority = Integer.MAX_VALUE;
        for (StructureInfo info : enabled) {
            priority = Math.min(priority, rules.resolve(dimensionId, info.idString(), info.tags()).priority());
        }

        boolean flatnessEnabled = false;
        HeightmapType heightmap = HeightmapType.WORLD_SURFACE_WG;
        int sampleStep = Integer.MAX_VALUE;
        int footprintRadius = 0;
        int maxRelief = Integer.MAX_VALUE;
        double maxSlope = Double.MAX_VALUE;
        boolean allowWater = true;
        boolean allowLava = true;
        for (StructureInfo info : enabled) {
            FlatnessRule flatness = rules.resolve(dimensionId, info.idString(), info.tags()).flatness();
            if (!flatness.enabled()) {
                continue;
            }
            flatnessEnabled = true;
            if (flatness.heightmap() == HeightmapType.OCEAN_FLOOR_WG) {
                heightmap = HeightmapType.OCEAN_FLOOR_WG;
            }
            sampleStep = Math.min(sampleStep, flatness.sampleStep());
            footprintRadius = Math.max(footprintRadius, flatness.footprintRadius());
            maxRelief = Math.min(maxRelief, flatness.maxRelief());
            maxSlope = Math.min(maxSlope, flatness.maxSlope());
            allowWater &= flatness.allowWater();
            allowLava &= flatness.allowLava();
        }
        if (!flatnessEnabled) {
            sampleStep = FlatnessRule.defaults().sampleStep();
            footprintRadius = FlatnessRule.defaults().footprintRadius();
            maxRelief = FlatnessRule.defaults().maxRelief();
            maxSlope = FlatnessRule.defaults().maxSlope();
        }

        FlatnessRule flatness = new FlatnessRule(
                flatnessEnabled,
                heightmap,
                sampleStep,
                footprintRadius,
                maxRelief,
                maxSlope,
                allowWater,
                allowLava
        );
        StructureRule rule = new StructureRule(
                true,
                priority,
                lead.distance(),
                flatness,
                lead.relocation(),
                lead.adaptation()
        );
        return new SetInfo(holder, id, priority, rule, List.copyOf(enabled), Map.copyOf(structureRules), false);
    }

    public boolean yieldsTo(SetInfo other) {
        if (exempt || other.exempt) {
            return false;
        }
        return Priority.yields(priority, id, other.priority, other.id);
    }
}
