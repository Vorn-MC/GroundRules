package dev.vornmc.groundrules.fabric;

import dev.vornmc.groundrules.GroundRules;
import dev.vornmc.groundrules.GroundRulesCommands;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class GroundRulesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GroundRules.initialize(FabricLoader.getInstance().getConfigDir().resolve(GroundRules.MOD_ID));

        ServerLifecycleEvents.SERVER_STARTING.register(GroundRules::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(GroundRules::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> GroundRules.onServerStopping());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                GroundRules.reloadConfig(server);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                GroundRulesCommands.register(dispatcher));
    }
}
