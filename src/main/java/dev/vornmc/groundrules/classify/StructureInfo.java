package dev.vornmc.groundrules.classify;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;

import java.util.Set;

public record StructureInfo(
        Identifier id,
        Set<String> tags,
        TerrainAdjustment adaptation,
        GenerationStep.Decoration step,
        Structure structure,
        Holder<Structure> holder
) {
    public String idString() {
        return id.toString();
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }
}
