package dev.vornmc.groundrules.forge;

import dev.vornmc.groundrules.GroundRules;
import dev.vornmc.groundrules.GroundRulesCommands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(GroundRules.MOD_ID)
public final class GroundRulesForge {
    private volatile MinecraftServer server;

    public GroundRulesForge() {
        GroundRules.initialize(FMLPaths.CONFIGDIR.get().resolve(GroundRules.MOD_ID));

        ServerStartingEvent.BUS.addListener(event -> GroundRules.onServerStarting(event.getServer()));
        ServerStartedEvent.BUS.addListener(event -> {
            server = event.getServer();
            GroundRules.onServerStarted(event.getServer());
        });
        ServerStoppingEvent.BUS.addListener(event -> {
            GroundRules.onServerStopping();
            server = null;
        });
        RegisterCommandsEvent.BUS.addListener(event -> GroundRulesCommands.register(event.getDispatcher()));
        AddReloadListenerEvent.BUS.addListener(event -> event.addListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
                MinecraftServer current = server;
                if (current != null) {
                    GroundRules.reloadConfig(current);
                }
            }

            @Override
            public String getName() {
                return GroundRules.MOD_ID;
            }
        }));
    }
}
