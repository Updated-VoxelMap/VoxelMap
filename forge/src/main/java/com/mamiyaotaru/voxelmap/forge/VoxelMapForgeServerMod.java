package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mojang.brigadier.context.CommandContext;
import java.nio.file.Path;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class VoxelMapForgeServerMod {
    private static final Logger LOGGER = LogManager.getLogger("VoxelMap");

    private VoxelmapServerConfigManager configManager;
    private boolean configLoaded;

    public void init() {
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarting);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerChangedDimension);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerRespawn);
    }

    private void onServerStarting(FMLServerStartingEvent event) {
        loadInitialConfig();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("voxelmap")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(this::reloadCommand)));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendVoxelmapSettings("join", player);
        }
    }

    private void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendVoxelmapSettings("changedimension", player);
        }
    }

    private void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendVoxelmapSettings("respawn", player);
        }
    }

    private synchronized VoxelmapServerConfigManager getConfigManager() {
        if (configManager == null) {
            Path configFile = FMLPaths.CONFIGDIR.get().resolve("voxelmap.json");
            configManager = new VoxelmapServerConfigManager(configFile);
        }
        return configManager;
    }

    private synchronized void loadInitialConfig() {
        if (configLoaded) {
            return;
        }

        VoxelmapServerConfigManager manager = getConfigManager();
        try {
            manager.loadOrCreate();
            LOGGER.info("Loaded VoxelMap server config from " + manager.getConfigFile());
        } catch (Exception e) {
            LOGGER.error("Failed to load VoxelMap server config from " + manager.getConfigFile() + ". Built-in defaults will be used.", e);
        } finally {
            configLoaded = true;
        }
    }

    private int reloadCommand(CommandContext<CommandSourceStack> context) {
        VoxelmapServerConfigManager manager = getConfigManager();
        try {
            manager.reload();
            configLoaded = true;
            int sentPackets = sendVoxelmapSettingsToAll(context.getSource().getServer(), "reload");
            context.getSource().sendSuccess(new TextComponent("Reloaded VoxelMap server config and sent settings to " + sentPackets + " player(s)."), false);
            LOGGER.info("Reloaded VoxelMap server config from " + manager.getConfigFile());
            return sentPackets;
        } catch (Exception e) {
            LOGGER.error("Failed to reload VoxelMap server config from " + manager.getConfigFile(), e);
            context.getSource().sendFailure(new TextComponent("Failed to reload VoxelMap server config: " + e.getMessage()));
            return 0;
        }
    }

    private int sendVoxelmapSettingsToAll(MinecraftServer server, String event) {
        int sentPackets = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (sendVoxelmapSettings(event, player)) {
                sentPackets++;
            }
        }
        return sentPackets;
    }

    private boolean sendVoxelmapSettings(String event, ServerPlayer player) {
        loadInitialConfig();

        if (player.level == null) {
            LOGGER.warn("Skipping VoxelMap settings send for " + player.getName().getString() + " (" + event + "): player has no level");
            return false;
        }

        String worldId = player.level.dimension().location().toString();
        String settingsJson = getConfigManager().createSettingsJson(worldId);
        if (!ForgePacketHandler.sendToPlayer(ForgePacketHandler.settingsChannel(), player, VoxelMapSettingsPayload.PACKET_ID.id(), VoxelMapSettingsPayload.PACKET_CODEC, new VoxelMapSettingsPayload(settingsJson))) {
            LOGGER.debug("Skipping VoxelMap settings send for " + player.getName().getString() + " (" + event + "): client cannot receive settings packet");
            return false;
        }
        LOGGER.debug("Sent VoxelMap settings to " + player.getName().getString() + " (" + event + ") for world " + worldId);
        return true;
    }
}
