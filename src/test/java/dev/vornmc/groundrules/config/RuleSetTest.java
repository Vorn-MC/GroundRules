package dev.vornmc.groundrules.config;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetTest {
    private static RuleSet rules(String tagOrder) {
        String json = """
                {
                  "enabled": true,
                  "defaults": {
                    "priority": 100,
                    "distance": { "minGapChunks": 4 },
                    "flatness": { "maxRelief": 3, "maxSlope": 0.75 }
                  },
                  "dimensions": {
                    "minecraft:the_nether": { "distance": { "minGapChunks": 0 } }
                  },
                  "structures": {
                    "#groundrules:surface": { "enabled": true, "flatness": { "allowWater": false } },
                    "#groundrules:exempt": { "enabled": false },
                    "minecraft:village_*": { "priority": 10 },
                    "minecraft:village_plains": { "priority": 5 }
                  },
                  "tagOrder": %s
                }
                """.formatted(tagOrder);
        return new RuleSet(ConfigLoader.parse(JsonParser.parseString(json).getAsJsonObject()));
    }

    @Test
    void resolvesTagsMotifsAndExactIdsInOrder() {
        RuleSet rules = rules("[\"#groundrules:surface\", \"#groundrules:exempt\"]");
        StructureRule village = rules.resolve("minecraft:overworld", "minecraft:village_plains",
                Set.of("#groundrules:surface"));
        assertEquals(5, village.priority());
        assertFalse(village.flatness().allowWater());
        assertEquals(3, village.flatness().maxRelief());

        StructureRule outpost = rules.resolve("minecraft:overworld", "minecraft:pillager_outpost",
                Set.of("#groundrules:surface"));
        assertEquals(100, outpost.priority());

        StructureRule stronghold = rules.resolve("minecraft:overworld", "minecraft:stronghold",
                Set.of("#groundrules:surface", "#groundrules:exempt"));
        assertFalse(stronghold.enabled());
    }

    @Test
    void appliesDimensionPatchBeforeTagsAndExactRules() {
        RuleSet rules = rules("[\"#groundrules:surface\", \"#groundrules:exempt\"]");
        StructureRule nether = rules.resolve("minecraft:the_nether", "minecraft:village_plains",
                Set.of("#groundrules:surface"));
        assertEquals(0, nether.distance().minGapChunks());
        assertEquals(5, nether.priority());
    }

    @Test
    void tagOrderDeterminesWhichTagWins() {
        RuleSet surfaceLast = rules("[\"#groundrules:exempt\", \"#groundrules:surface\"]");
        StructureRule enabled = surfaceLast.resolve("minecraft:overworld", "minecraft:stronghold",
                Set.of("#groundrules:surface", "#groundrules:exempt"));
        assertTrue(enabled.enabled());

        RuleSet exemptLast = rules("[\"#groundrules:surface\", \"#groundrules:exempt\"]");
        StructureRule disabled = exemptLast.resolve("minecraft:overworld", "minecraft:stronghold",
                Set.of("#groundrules:surface", "#groundrules:exempt"));
        assertFalse(disabled.enabled());
    }

    @Test
    void globalDisableShortCircuitsEverything() {
        String json = """
                {
                  "enabled": false,
                  "structures": { "minecraft:village_plains": { "enabled": true } }
                }
                """;
        RuleSet rules = new RuleSet(ConfigLoader.parse(JsonParser.parseString(json).getAsJsonObject()));
        assertFalse(rules.resolve("minecraft:overworld", "minecraft:village_plains", Set.of()).enabled());
    }
}
