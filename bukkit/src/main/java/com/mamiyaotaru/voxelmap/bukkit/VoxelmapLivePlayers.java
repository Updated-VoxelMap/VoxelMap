package com.mamiyaotaru.voxelmap.bukkit;

import java.util.UUID;
import java.util.function.BiPredicate;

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
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mamiyaotaru.voxelmap.server.VoxelmapServerSettings;
import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;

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
            tracker.tick(Worlds.onlinePlayers(), ticks);
        }, LivePlayerTracker.CHECK_PERIOD_TICKS, LivePlayerTracker.CHECK_PERIOD_TICKS);
    }

    void hide(Plugin owner, UUID id) {
        tracker.hide(owner.getName(), id);
        onMain(() -> {
            if (tracker.isHidden(id)) {
                removeEverywhere(id);
            }
        });
    }

    void show(Plugin owner, UUID id) {
        tracker.unhide(owner.getName(), id);
    }

    boolean isHidden(UUID id) {
        return tracker.isHidden(id);
    }

    void setFilter(Plugin owner, BiPredicate<Player, Player> filter) {
        tracker.setFilter(owner.getName(), filter);
        onMain(() -> tracker.prune(Worlds.onlinePlayers()));
    }

    private void onMain(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(PluginDisableEvent event) {
        tracker.clearOwner(event.getPlugin().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        if (event.getNewGameMode() == GameMode.SPECTATOR && settings(event.getPlayer()).isHideSpectators()) {
            removeEverywhere(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null && event.getTo().getWorld() != null && !event.getTo().getWorld().equals(event.getFrom().getWorld())) {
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
        tracker.remove(id, Worlds.onlinePlayers());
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
        return Worlds.worldId(player.getWorld());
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
    public boolean spectator(Player player) {
        return player.getGameMode() == GameMode.SPECTATOR;
    }

    @Override
    public boolean dead(Player player) {
        return player.isDead();
    }

    @Override
    public boolean hideSpectators(Player player) {
        return settings(player).isHideSpectators();
    }

    @Override
    public boolean hidden(Player player) {
        if (player.hasPermission(HIDDEN_PERMISSION)) {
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
