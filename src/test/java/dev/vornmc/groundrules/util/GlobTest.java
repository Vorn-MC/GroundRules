package dev.vornmc.groundrules.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobTest {
    @Test
    void matchesWildcards() {
        assertTrue(Glob.matches("minecraft:abandoned_camp_*", "minecraft:abandoned_camp_forest"));
        assertTrue(Glob.matches("minecraft:village_*", "minecraft:village_plains"));
        assertTrue(Glob.matches("*:village_*", "minecraft:village_plains"));
        assertTrue(Glob.matches("minecraft:?illage_plains", "minecraft:village_plains"));
        assertFalse(Glob.matches("minecraft:village_*", "minecraft:pillager_outpost"));
        assertFalse(Glob.matches("minecraft:village_plains", "minecraft:village_desert"));
    }

    @Test
    void countsSpecificity() {
        assertTrue(Glob.literalChars("minecraft:village_*") > Glob.literalChars("minecraft:*"));
        assertTrue(Glob.wildcardCount("minecraft:*_*") > Glob.wildcardCount("minecraft:village_*"));
    }
}
