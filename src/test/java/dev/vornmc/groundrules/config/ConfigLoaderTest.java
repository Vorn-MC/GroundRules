package dev.vornmc.groundrules.config;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigLoaderTest {
    @Test
    void parsesBundledDefaultConfig() throws Exception {
        try (InputStream stream = ConfigLoaderTest.class.getResourceAsStream("/groundrules/default-config.json")) {
            assertTrue(stream != null);
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            GroundRulesConfig config = ConfigLoader.parse(JsonParser.parseString(json).getAsJsonObject());
            assertTrue(config.enabled());
            assertEquals("balanced", config.preset());
            assertEquals(4, config.defaults().distance().minGapChunks());
            assertEquals(3, config.defaults().flatness().maxRelief());
            assertTrue(config.structures().size() > 10);
        }
    }

    @Test
    void clampsOutOfRangeValues() {
        String json = """
                {
                  "defaults": {
                    "distance": { "minGapChunks": 999, "minGapBlocks": -10 },
                    "flatness": { "maxRelief": -5, "maxSlope": 99, "sampleStep": 0 },
                    "relocation": { "maxRadiusChunks": 999, "maxCandidates": 0 }
                  }
                }
                """;
        GroundRulesConfig config = ConfigLoader.parse(JsonParser.parseString(json).getAsJsonObject());
        assertEquals(64, config.defaults().distance().minGapChunks());
        assertEquals(0, config.defaults().distance().minGapBlocks());
        assertEquals(0, config.defaults().flatness().maxRelief());
        assertEquals(10.0, config.defaults().flatness().maxSlope());
        assertEquals(1, config.defaults().flatness().sampleStep());
        assertEquals(16, config.defaults().relocation().maxRadiusChunks());
        assertEquals(1, config.defaults().relocation().maxCandidates());
    }
}
