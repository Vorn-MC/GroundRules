package dev.vornmc.groundrules.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PresetTest {
    @Test
    void parsesPresets() {
        assertEquals(Preset.LIGHT, Preset.parse("light", null));
        assertEquals(Preset.BALANCED, Preset.parse("BALANCED", null));
        assertEquals(Preset.STRICT, Preset.parse("strict", null));
        assertNull(Preset.parse("unknown", null));
    }
}
