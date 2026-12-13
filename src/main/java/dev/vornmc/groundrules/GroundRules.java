package dev.vornmc.groundrules;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GroundRules implements ModInitializer {
    public static final String MOD_ID = "groundrules";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    @Override
    public void onInitialize() {
        LOGGER.info("Ground Rules initialized (Fabric 26.4 Phase 0: logging mixins only)");
    }

    public static void logOnce(String key, String message, Object... args) {
        if (LOGGED.add(key)) {
            LOGGER.info(message, args);
        }
    }
}
