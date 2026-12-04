package com.mamiyaotaru.voxelmap.paper;

import com.mamiyaotaru.voxelmap.paper.api.VoxelMapApi;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayCategory;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIcon;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIconRequestDecoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayPayloadEncoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

final class VoxelmapOverlaySync implements VoxelMapApi, Listener, PluginMessageListener, OverlayStore.Listener {
    static final String OVERLAY_CHANNEL = "voxelmap:overlay";
    static final String ICON_REQUEST_CHANNEL = "voxelmap:icons";
    private static final long ICON_BUDGET_BYTES = 2L * 1024 * 1024;
    private static final long ICON_WINDOW_NANOS = 10_000_000_000L;

    private final JavaPlugin plugin;
    private final VoxelmapLivePlayers livePlayers;
    private final OverlayStore store = new OverlayStore();

    OverlayStore store() {
        return this.store;
    }
    private final Map<UUID, IconBudget> iconBudgets = new ConcurrentHashMap<>();

    VoxelmapOverlaySync(JavaPlugin plugin, VoxelmapLivePlayers livePlayers) {
        this.plugin = plugin;
        this.livePlayers = livePlayers;
        store.addListener(this);
    }

    @Override
    public void putCategory(OverlayCategory category) {
        store.putCategory(category);
    }

    @Override
    public boolean removeCategory(String id) {
        return store.removeCategory(id);
    }

    @Override
    public String registerIcon(byte[] png) {
        return store.putIcon(new OverlayIcon(png));
    }

    @Override
    public void putRegion(World world, OverlayRegion region) {
        store.putRegion(worldId(world), region);
    }

    @Override
    public boolean removeRegion(World world, String id) {
        return store.removeRegion(worldId(world), id);
    }

    @Override
    public void putMarker(World world, OverlayMarker marker) {
        store.putMarker(worldId(world), marker);
    }

    @Override
    public boolean removeMarker(World world, String id) {
        return store.removeMarker(worldId(world), id);
    }

    @Override
    public void hidePlayer(Plugin owner, UUID player) {
        livePlayers.hide(owner, player);
    }

    @Override
    public void showPlayer(Plugin owner, UUID player) {
        livePlayers.show(owner, player);
    }

    @Override
    public boolean isPlayerHidden(UUID player) {
        return livePlayers.isHidden(player);
    }

    @Override
    public void setPlayerFilter(Plugin owner, BiPredicate<Player, Player> visible) {
        livePlayers.setFilter(owner, visible);
    }

    @Override
    public void onChange(String worldId, byte[] payload) {
        if (Bukkit.isPrimaryThread()) {
            broadcast(worldId, payload);
        } else {
            Bukkit.getScheduler().runTask(plugin, () -> broadcast(worldId, payload));
        }
    }

    @EventHandler
    public void onPlayerRegisterChannel(PlayerRegisterChannelEvent event) {
        if (OVERLAY_CHANNEL.equals(event.getChannel())) {
            sendFullSync(event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        sendFullSyncNextTick(event.getPlayer());
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        sendFullSyncNextTick(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        iconBudgets.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!ICON_REQUEST_CHANNEL.equals(channel)) {
            return;
        }

        List<String> hashes;
        try {
            hashes = OverlayIconRequestDecoder.decode(message);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().fine("Ignoring invalid VoxelMap icon request from " + player.getName() + ": " + e.getMessage());
            return;
        }

        IconBudget budget = iconBudgets.computeIfAbsent(player.getUniqueId(), uuid -> new IconBudget());
        List<OverlayIcon> allowed = new ArrayList<>();
        synchronized (budget) {
            long now = System.nanoTime();
            if (now - budget.windowStart >= ICON_WINDOW_NANOS) {
                budget.windowStart = now;
                budget.usedBytes = 0;
            }
            for (OverlayIcon icon : store.getIcons(hashes)) {
                if (budget.usedBytes + icon.size() <= ICON_BUDGET_BYTES) {
                    budget.usedBytes += icon.size();
                    allowed.add(icon);
                }
            }
        }

        if (!allowed.isEmpty()) {
            send(player, OverlayPayloadEncoder.iconData(allowed));
        }
    }

    private void sendFullSyncNextTick(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> sendFullSync(player));
    }

    private void sendFullSync(Player player) {
        if (player.isOnline() && isListening(player)) {
            send(player, store.createFullSync(worldId(player.getWorld())));
        }
    }

    private void broadcast(String worldId, byte[] payload) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isListening(player) && (worldId == null || worldId.equals(worldId(player.getWorld())))) {
                player.sendPluginMessage(plugin, OVERLAY_CHANNEL, payload);
            }
        }
    }

    private void send(Player player, List<byte[]> payloads) {
        for (byte[] payload : payloads) {
            player.sendPluginMessage(plugin, OVERLAY_CHANNEL, payload);
        }
    }

    private static boolean isListening(Player player) {
        return player.getListeningPluginChannels().contains(OVERLAY_CHANNEL);
    }

    private static String worldId(World world) {
        return world.getKey().toString();
    }

    private static final class IconBudget {
        private long windowStart = System.nanoTime();
        private long usedBytes;
    }
}
