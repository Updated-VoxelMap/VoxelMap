package com.mamiyaotaru.voxelmap.fabric;

import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayConfigLoader;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIcon;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIconRequestDecoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayPayloadEncoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayStore;
import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import java.util.List;
import com.mojang.brigadier.context.CommandContext;
import java.nio.file.Path;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class VoxelMapFabricServerMod implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("VoxelMap");
    private Path configFile;
    private VoxelmapServerConfigManager configManager;
    private OverlayStore overlayStore = new OverlayStore();
    private final LivePlayerTracker<ServerPlayer> livePlayers = new LivePlayerTracker<>(new LivePlayerAccess());

    @Override
    public void onInitializeServer() {
        FabricPacketHandler.initServer();
        VoxelMapServerApi.tracker = livePlayers;
        ServerLifecycleEvents.SERVER_STARTING.register(server -> VoxelMapServerApi.server = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(ignored -> VoxelMapServerApi.server = null);
        configFile = FabricLoader.getInstance().getConfigDir().resolve("voxelmap.json");
        configManager = new VoxelmapServerConfigManager(configFile);
        loadInitialConfig();

        ServerPlayConnectionEvents.JOIN.register((listener, ignored, ignored2) -> {
            sendVoxelmapSettings("join", listener.getPlayer());
            sendOverlays(listener.getPlayer());
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, ignored, ignored2) -> {
            livePlayers.remove(player.getUUID(), player.level().getServer().getPlayerList().getPlayers());
            livePlayers.clearViewer(player);
            sendVoxelmapSettings("changelevel", player);
            sendOverlays(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> {
            livePlayers.remove(listener.getPlayer().getUUID(), server.getPlayerList().getPlayers());
            livePlayers.resetViewer(listener.getPlayer().getUUID());
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, ignored) -> {
            if (entity instanceof ServerPlayer player) {
                livePlayers.remove(player.getUUID(), player.level().getServer().getPlayerList().getPlayers());
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % LivePlayerTracker.CHECK_PERIOD_TICKS == 0) {
                livePlayers.tick(server.getPlayerList().getPlayers(), server.getTickCount());
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((ignored, player, ignored2) -> sendVoxelmapSettings("respawn", player));
        ServerPlayNetworking.registerGlobalReceiver(VoxelMapIconRequestPayload.PACKET_ID.id(), (server, player, listener, buf, sender) -> {
            VoxelMapIconRequestPayload payload = VoxelMapIconRequestPayload.PACKET_CODEC.decode(buf);
            server.execute(() -> {
                List<String> hashes;
                try {
                    hashes = OverlayIconRequestDecoder.decode(payload.data());
                } catch (IllegalArgumentException e) {
                    LOGGER.debug("Ignoring malformed VoxelMap icon request from " + player.getName().getString());
                    return;
                }
                List<OverlayIcon> icons = overlayStore.getIcons(hashes);
                for (byte[] data : OverlayPayloadEncoder.iconData(icons)) {
                    sendOverlay(player, data);
                }
            });
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, ignored, ignored2) -> dispatcher.register(Commands.literal("voxelmap")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(this::reloadCommand))));
    }

    private void loadInitialConfig() {
        try {
            configManager.loadOrCreate();
            LOGGER.info("Loaded VoxelMap server config from " + configManager.getConfigFile());
        } catch (Exception e) {
            LOGGER.error("Failed to load VoxelMap server config from " + configManager.getConfigFile() + ". Built-in defaults will be used.", e);
        }
        try {
            loadOverlays();
        } catch (Exception e) {
            LOGGER.error("Failed to load VoxelMap overlays from " + overlayFile(), e);
        }
    }

    private Path overlayFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("voxelmap-overlays.json");
    }

    private void loadOverlays() throws Exception {
        overlayStore = OverlayConfigLoader.load(overlayFile(), FabricLoader.getInstance().getConfigDir().resolve("voxelmap-icons"));
        LOGGER.info("Loaded VoxelMap overlays from " + overlayFile() + ": " + overlayStore.summary());
    }

    private static void sendOverlay(ServerPlayer player, byte[] data) {
        ServerPlayNetworking.send(player, VoxelMapOverlayPayload.PACKET_ID.id(), FabricPacketHandler.encode(VoxelMapOverlayPayload.PACKET_CODEC, new VoxelMapOverlayPayload(data)));
    }

    private void sendOverlays(ServerPlayer player) {
        if (player.level() == null || !ServerPlayNetworking.canSend(player, VoxelMapOverlayPayload.PACKET_ID.id())) {
            return;
        }
        String worldId = player.level().dimension().location().toString();
        for (byte[] data : overlayStore.createFullSync(worldId)) {
            sendOverlay(player, data);
        }
    }

    private final class LivePlayerAccess implements LivePlayerTracker.Access<ServerPlayer> {
        @Override
        public UUID id(ServerPlayer player) {
            return player.getUUID();
        }

        @Override
        public String name(ServerPlayer player) {
            return player.getScoreboardName();
        }

        @Override
        public String world(ServerPlayer player) {
            return player.level().dimension().location().toString();
        }

        @Override
        public int x(ServerPlayer player) {
            return player.getBlockX();
        }

        @Override
        public int y(ServerPlayer player) {
            return player.getBlockY();
        }

        @Override
        public int z(ServerPlayer player) {
            return player.getBlockZ();
        }

        @Override
        public boolean spectator(ServerPlayer player) {
            return player.isSpectator();
        }

        @Override
        public boolean dead(ServerPlayer player) {
            return !player.isAlive();
        }

        @Override
        public boolean hideSpectators(ServerPlayer player) {
            return configManager.effectiveSettings(world(player)).isHideSpectators();
        }

        @Override
        public boolean hidden(ServerPlayer player) {
            return false;
        }

        @Override
        public boolean canSee(ServerPlayer viewer, ServerPlayer target) {
            return true;
        }

        @Override
        public boolean receives(ServerPlayer viewer) {
            return ServerPlayNetworking.canSend(viewer, VoxelMapOverlayPayload.PACKET_ID.id()) && configManager.effectiveSettings(world(viewer)).isLivePlayersEnabled();
        }

        @Override
        public int intervalTicks(ServerPlayer viewer) {
            return configManager.effectiveSettings(world(viewer)).getLivePlayersIntervalTicks();
        }

        @Override
        public void send(ServerPlayer viewer, byte[] payload) {
            sendOverlay(viewer, payload);
        }
    }

    private int reloadCommand(CommandContext<CommandSourceStack> context) {
        int sentPackets = 0;
        try {
            configManager.reload();
            sentPackets = sendVoxelmapSettingsToAll(context.getSource().getServer(), "reload");
            int sent = sentPackets;
            context.getSource().sendSuccess(() -> Component.literal("Reloaded VoxelMap server config and sent settings to " + sent + " player(s)."), false);
            LOGGER.info("Reloaded VoxelMap server config from " + configManager.getConfigFile());
        } catch (Exception e) {
            LOGGER.error("Failed to reload VoxelMap server config from " + configManager.getConfigFile(), e);
            context.getSource().sendFailure(Component.literal("Failed to reload VoxelMap server config: " + e.getMessage()));
        }
        try {
            loadOverlays();
            context.getSource().sendSuccess(() -> Component.literal("Reloaded VoxelMap overlays: " + overlayStore.summary() + "."), false);
        } catch (Exception e) {
            LOGGER.error("Failed to reload VoxelMap overlays from " + overlayFile() + ", keeping the previous overlays", e);
            context.getSource().sendFailure(Component.literal("Failed to reload VoxelMap overlays, keeping the previous overlays: " + e.getMessage()));
        }
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            livePlayers.resetViewer(player.getUUID());
            sendOverlays(player);
        }
        return sentPackets;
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
        if (player.level() == null) {
            LOGGER.warn("Skipping VoxelMap settings send for " + player.getName().getString() + " (" + event + "): player has no level");
            return false;
        }

        if (!ServerPlayNetworking.canSend(player, VoxelMapSettingsPayload.PACKET_ID.id())) {
            LOGGER.debug("Skipping VoxelMap settings send for " + player.getName().getString() + " (" + event + "): client cannot receive settings packet");
            return false;
        }

        String worldId = player.level().dimension().location().toString();
        String settingsJson = configManager.createSettingsJson(worldId);
        ServerPlayNetworking.send(player, VoxelMapSettingsPayload.PACKET_ID.id(), FabricPacketHandler.encode(VoxelMapSettingsPayload.PACKET_CODEC, new VoxelMapSettingsPayload(settingsJson)));
        LOGGER.debug("Sent VoxelMap settings to " + player.getName().getString() + " (" + event + ") for world " + worldId);
        return true;
    }
}
