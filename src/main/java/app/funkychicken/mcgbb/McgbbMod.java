package app.funkychicken.mcgbb;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McgbbMod implements ModInitializer {
    public static final String MOD_ID = "mcgbb";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static MinecraftServer server;
    private static ScheduleManager scheduleManager;
    private static ConfigManager configManager;
    private static MotdManager motdManager;

    @Override
    public void onInitialize() {
        LOGGER.info("MinecraftGoByeBye initializing...");

        configManager = new ConfigManager();
        configManager.loadConfig();

        scheduleManager = new ScheduleManager(configManager);
        motdManager = new MotdManager(configManager, scheduleManager);

        ServerLifecycleEvents.SERVER_STARTED.register(serverInstance -> {
            server = serverInstance;
            ModCommands.register(serverInstance.getCommandManager().getDispatcher());
            motdManager.startMotdUpdater(serverInstance);
            LOGGER.info("MinecraftGoByeBye initialized!");
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, serverInstance) -> {
            ServerPlayerEntity player = handler.getPlayer();

            if (!configManager.isEnabled()) {
                return;
            }

            if (player.hasPermissionLevel(2)) {
                return;
            }

            if (!scheduleManager.isAllowedToJoin()) {
                String message = scheduleManager.getKickMessage();
                player.networkHandler.disconnect(Text.literal(message));
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(serverInstance -> {
            configManager.saveConfig();
            if (motdManager != null) {
                motdManager.stop();
            }
        });
    }

    public static MinecraftServer getServer() {
        return server;
    }

    public static ScheduleManager getScheduleManager() {
        return scheduleManager;
    }

    public static ConfigManager getConfigManager() {
        return configManager;
    }

    public static MotdManager getMotdManager() {
        return motdManager;
    }
}