package dev.vornmc.groundrules.placement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriorityTest {
    @Test
    void lowerPriorityWins() {
        assertTrue(Priority.yields(100, "a", 10, "b"));
        assertFalse(Priority.yields(10, "a", 100, "b"));
    }

    @Test
    void idBreaksTiesDeterministically() {
        assertTrue(Priority.yields(10, "b", 10, "a"));
        assertFalse(Priority.yields(10, "a", 10, "b"));
        assertFalse(Priority.yields(10, "a", 10, "a"));
    }
}
