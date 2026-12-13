package dev.vornmc.groundrules.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureSelectorTest {
    @Test
    void parsesSelectorKinds() {
        assertEquals(StructureSelector.Type.TAG, StructureSelector.parse("#groundrules:surface").type());
        assertEquals(StructureSelector.Type.MOTIF, StructureSelector.parse("minecraft:village_*").type());
        assertEquals(StructureSelector.Type.EXACT, StructureSelector.parse("minecraft:village_plains").type());
    }

    @Test
    void matchesTagsMotifsAndExactIds() {
        Set<String> tags = Set.of("#groundrules:surface");
        assertTrue(StructureSelector.parse("#groundrules:surface").matches("minecraft:village_plains", tags));
        assertTrue(StructureSelector.parse("minecraft:village_*").matches("minecraft:village_plains", tags));
        assertTrue(StructureSelector.parse("minecraft:village_plains").matches("minecraft:village_plains", tags));
        assertFalse(StructureSelector.parse("minecraft:village_*").matches("minecraft:pillager_outpost", tags));
    }
}
