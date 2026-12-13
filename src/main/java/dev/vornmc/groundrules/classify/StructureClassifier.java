package dev.vornmc.groundrules.classify;

import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;

import java.util.Set;

public final class StructureClassifier {
    public static final String SURFACE = "#groundrules:surface";
    public static final String AQUATIC = "#groundrules:aquatic";
    public static final String UNDERGROUND = "#groundrules:underground";
    public static final String NETHER = "#groundrules:nether";
    public static final String END = "#groundrules:end";
    public static final String EXEMPT = "#groundrules:exempt";

    private StructureClassifier() {
    }

    public static void addHeuristicTags(Set<String> tags, Structure structure) {
        if (hasGroundRulesTag(tags)) {
            return;
        }
        TerrainAdjustment adaptation = structure.terrainAdaptation();
        if (adaptation == TerrainAdjustment.BURY || adaptation == TerrainAdjustment.ENCAPSULATE
                || structure.step() == GenerationStep.Decoration.UNDERGROUND_DECORATION) {
            tags.add(UNDERGROUND);
        } else if (adaptation == TerrainAdjustment.BEARD_THIN || adaptation == TerrainAdjustment.BEARD_BOX) {
            tags.add(SURFACE);
        }
    }

    public static boolean hasGroundRulesTag(Set<String> tags) {
        return tags.contains(SURFACE) || tags.contains(AQUATIC) || tags.contains(UNDERGROUND)
                || tags.contains(NETHER) || tags.contains(END) || tags.contains(EXEMPT);
    }
}
