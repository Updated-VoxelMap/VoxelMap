package com.mamiyaotaru.voxelmap.paper;

import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mamiyaotaru.voxelmap.server.VoxelmapServerSettings;
import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;

final class VoxelmapLivePlayers implements Listener, LivePlayerTracker.Access<Player> {
    static final String HIDDEN_PERMISSION = "voxelmap.livemap.hidden";

    private final JavaPlugin plugin;
    private final VoxelmapServerConfigManager configManager;
    private final LivePlayerTracker<Player> tracker = new LivePlayerTracker<>(this);
    private long ticks;

    VoxelmapLivePlayers(JavaPlugin plugin, VoxelmapServerConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            ticks += LivePlayerTracker.CHECK_PERIOD_TICKS;
            tracker.tick(Bukkit.getOnlinePlayers(), ticks);
        }, LivePlayerTracker.CHECK_PERIOD_TICKS, LivePlayerTracker.CHECK_PERIOD_TICKS);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        if (event.getNewGameMode() == GameMode.SPECTATOR) {
            removeEverywhere(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo().getWorld() != null && !event.getTo().getWorld().equals(event.getFrom().getWorld())) {
            removeEverywhere(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        removeEverywhere(event.getPlayer().getUniqueId());
        tracker.clearViewer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        removeEverywhere(event.getEntity().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        removeEverywhere(event.getPlayer().getUniqueId());
        tracker.resetViewer(event.getPlayer().getUniqueId());
    }

    private void removeEverywhere(UUID id) {
        tracker.remove(id, Bukkit.getOnlinePlayers());
    }

    private VoxelmapServerSettings settings(Player player) {
        return configManager.effectiveSettings(world(player));
    }

    @Override
    public UUID id(Player player) {
        return player.getUniqueId();
    }

    @Override
    public String name(Player player) {
        return player.getName();
    }

    @Override
    public String world(Player player) {
        return player.getWorld().getKey().toString();
    }

    @Override
    public int x(Player player) {
        return player.getLocation().getBlockX();
    }

    @Override
    public int y(Player player) {
        return player.getLocation().getBlockY();
    }

    @Override
    public int z(Player player) {
        return player.getLocation().getBlockZ();
    }

    @Override
    public boolean hidden(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR || player.isDead() || player.hasPermission(HIDDEN_PERMISSION)) {
            return true;
        }
        for (MetadataValue value : player.getMetadata("vanished")) {
            if (value.asBoolean()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canSee(Player viewer, Player target) {
        return viewer.canSee(target);
    }

    @Override
    public boolean receives(Player viewer) {
        return viewer.getListeningPluginChannels().contains(VoxelmapOverlaySync.OVERLAY_CHANNEL) && settings(viewer).isLivePlayersEnabled();
    }

    @Override
    public int intervalTicks(Player viewer) {
        return settings(viewer).getLivePlayersIntervalTicks();
    }

    @Override
    public void send(Player viewer, byte[] payload) {
        viewer.sendPluginMessage(plugin, VoxelmapOverlaySync.OVERLAY_CHANNEL, payload);
    }
}
