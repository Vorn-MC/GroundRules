package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.config.FlatnessRule;
import dev.vornmc.groundrules.config.HeightmapType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeightMetricsTest {
    @Test
    void computesReliefAndSlope() {
        int[][] grid = {
                {64, 65, 66},
                {64, 66, 68},
                {65, 67, 69}
        };
        HeightMetrics metrics = HeightMetrics.fromGrid(grid, 4, false, false);
        assertEquals(5, metrics.relief());
        assertEquals(0.5, metrics.maxSlope(), 0.0001);
    }

    @Test
    void appliesThresholdsAndFluids() {
        HeightMetrics metrics = new HeightMetrics(60, 66, 6, 1.0, true, false);
        FlatnessRule rule = new FlatnessRule(true, HeightmapType.WORLD_SURFACE_WG, 4, 16, 3, 0.75, false, false);
        assertFalse(metrics.passes(rule));

        FlatnessRule relaxed = new FlatnessRule(true, HeightmapType.WORLD_SURFACE_WG, 4, 16, 8, 2.0, true, false);
        assertTrue(metrics.passes(relaxed));
    }
}
