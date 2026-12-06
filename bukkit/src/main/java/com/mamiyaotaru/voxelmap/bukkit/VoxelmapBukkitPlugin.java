package com.mamiyaotaru.voxelmap.bukkit;

import java.io.File;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import com.mamiyaotaru.voxelmap.bukkit.api.VoxelMapApi;
import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mamiyaotaru.voxelmap.server.VoxelmapSettingsPayloadEncoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayConfigLoader;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayStore;

public final class VoxelmapBukkitPlugin extends JavaPlugin implements Listener, CommandExecutor {
    static final String SETTINGS_CHANNEL = "voxelmap:settings";

    private VoxelmapServerConfigManager configManager;
    private VoxelmapOverlaySync overlaySync;
    private OverlayStore fileOverlays = new OverlayStore();
    private VoxelmapLivePlayers livePlayers;

    @Override
    public void onEnable() {
        configManager = new VoxelmapServerConfigManager(new File(getDataFolder(), "voxelmap.json").toPath());
        loadInitialConfig();

        getServer().getMessenger().registerOutgoingPluginChannel(this, SETTINGS_CHANNEL);
        getServer().getPluginManager().registerEvents(this, this);

        livePlayers = new VoxelmapLivePlayers(this, configManager);
        getServer().getPluginManager().registerEvents(livePlayers, this);
        livePlayers.start();

        overlaySync = new VoxelmapOverlaySync(this, livePlayers);
        try {
            loadOverlays();
        } catch (Exception e) {
            getLogger().severe("Failed to load VoxelMap overlays from overlays.json: " + e.getMessage());
        }
        getServer().getMessenger().registerOutgoingPluginChannel(this, VoxelmapOverlaySync.OVERLAY_CHANNEL);
        getServer().getMessenger().registerIncomingPluginChannel(this, VoxelmapOverlaySync.ICON_REQUEST_CHANNEL, overlaySync);
        getServer().getPluginManager().registerEvents(overlaySync, this);
        getServer().getServicesManager().register(VoxelMapApi.class, overlaySync, this, ServicePriority.Normal);

        PluginCommand command = getCommand("voxelmap");
        if (command == null) {
            getLogger().severe("Command 'voxelmap' is missing from plugin.yml");
        } else {
            command.setExecutor(this);
        }
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);
        getServer().getMessenger().unregisterIncomingPluginChannel(this);
    }

    private void loadOverlays() throws Exception {
        fileOverlays = OverlayConfigLoader.reload(overlaySync.store(), fileOverlays, new File(getDataFolder(), "overlays.json").toPath(), new File(getDataFolder(), "icons").toPath());
        getLogger().info("Loaded VoxelMap overlays: " + fileOverlays.summary());
    }

    @EventHandler
    public void onPlayerRegisterChannel(PlayerRegisterChannelEvent event) {
        if (SETTINGS_CHANNEL.equals(event.getChannel())) {
            sendVoxelmapSettings("registerchannel", event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        sendVoxelmapSettingsNextTick("join", event.getPlayer());
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        sendVoxelmapSettingsNextTick("changeworld", event.getPlayer());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !"reload".equalsIgnoreCase(args[0])) {
            return false;
        }
        try {
            configManager.reload();
            int sentPackets = sendVoxelmapSettingsToAll("reload");
            sender.sendMessage("Reloaded VoxelMap server config and sent settings to " + sentPackets + " player(s).");
            getLogger().info("Reloaded VoxelMap server config from " + configManager.getConfigFile());
        } catch (Exception e) {
            getLogger().severe("Failed to reload VoxelMap server config from " + configManager.getConfigFile() + ": " + e.getMessage());
            sender.sendMessage("Failed to reload VoxelMap server config: " + e.getMessage());
        }
        try {
            loadOverlays();
            sender.sendMessage("Reloaded VoxelMap overlays: " + fileOverlays.summary() + ".");
        } catch (Exception e) {
            getLogger().severe("Failed to reload VoxelMap overlays from overlays.json, keeping the previous overlays: " + e.getMessage());
            sender.sendMessage("Failed to reload VoxelMap overlays, keeping the previous overlays: " + e.getMessage());
        }
        return true;
    }

    private void loadInitialConfig() {
        try {
            configManager.loadOrCreate();
            getLogger().info("Loaded VoxelMap server config from " + configManager.getConfigFile());
        } catch (Exception e) {
            getLogger().severe("Failed to load VoxelMap server config from " + configManager.getConfigFile() + ". Built-in defaults will be used: " + e.getMessage());
        }
    }

    private void sendVoxelmapSettingsNextTick(String event, Player player) {
        Bukkit.getScheduler().runTask(this, () -> sendVoxelmapSettingsIfListening(event, player));
    }

    private int sendVoxelmapSettingsToAll(String event) {
        int sentPackets = 0;
        for (Player player : Worlds.onlinePlayers()) {
            if (sendVoxelmapSettingsIfListening(event, player)) {
                sentPackets++;
            }
        }
        return sentPackets;
    }

    private boolean sendVoxelmapSettingsIfListening(String event, Player player) {
        if (!player.isOnline() || !player.getListeningPluginChannels().contains(SETTINGS_CHANNEL)) {
            getLogger().fine("Skipping VoxelMap settings send for " + player.getName() + " (" + event + "): client has not registered " + SETTINGS_CHANNEL);
            return false;
        }
        return sendVoxelmapSettings(event, player);
    }

    private boolean sendVoxelmapSettings(String event, Player player) {
        String worldId = Worlds.worldId(player.getWorld());
        String settingsJson = configManager.createSettingsJson(worldId);
        player.sendPluginMessage(this, SETTINGS_CHANNEL, VoxelmapSettingsPayloadEncoder.encode(settingsJson));
        getLogger().fine("Sent VoxelMap settings to " + player.getName() + " (" + event + ") for world " + worldId);
        return true;
    }
}
