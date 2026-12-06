package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

public final class OverlayStore {
    private final Map<String, OverlayCategory> categories = new LinkedHashMap<>();
    private final Map<String, OverlayIcon> icons = new LinkedHashMap<>();
    private final Map<String, WorldOverlays> worlds = new HashMap<>();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(Listener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public synchronized void putCategory(OverlayCategory category) {
        categories.put(category.id(), category);
        fire(null, OverlayPayloadEncoder.categoryPut(category));
    }

    public synchronized boolean removeCategory(String id) {
        if (categories.remove(id) == null) {
            return false;
        }
        fire(null, OverlayPayloadEncoder.categoryRemove(id));
        return true;
    }

    public synchronized String putIcon(OverlayIcon icon) {
        if (icons.containsKey(icon.hash())) {
            return icon.hash();
        }
        Set<String> hashes = new LinkedHashSet<>(icons.keySet());
        hashes.add(icon.hash());
        byte[] manifest = OverlayPayloadEncoder.iconManifest(hashes);
        icons.put(icon.hash(), icon);
        fire(null, manifest);
        return icon.hash();
    }

    public synchronized List<OverlayIcon> getIcons(Collection<String> hashes) {
        List<OverlayIcon> found = new ArrayList<>();
        for (String hash : hashes) {
            OverlayIcon icon = icons.get(hash);
            if (icon != null && !found.contains(icon)) {
                found.add(icon);
            }
        }
        return found;
    }

    public synchronized void putRegion(String worldId, OverlayRegion region) {
        world(worldId).regions.put(region.id(), region);
        fire(worldId, OverlayPayloadEncoder.regionPut(region));
    }

    public synchronized boolean removeRegion(String worldId, String id) {
        WorldOverlays world = worlds.get(worldId);
        if (world == null || world.regions.remove(id) == null) {
            return false;
        }
        fire(worldId, OverlayPayloadEncoder.regionRemove(id));
        return true;
    }

    public synchronized void putMarker(String worldId, OverlayMarker marker) {
        if (!marker.iconHash().isEmpty() && !icons.containsKey(marker.iconHash())) {
            throw new IllegalArgumentException("Icon " + marker.iconHash() + " is not registered");
        }
        world(worldId).markers.put(marker.id(), marker);
        fire(worldId, OverlayPayloadEncoder.markerPut(marker));
    }

    public synchronized boolean removeMarker(String worldId, String id) {
        WorldOverlays world = worlds.get(worldId);
        if (world == null || world.markers.remove(id) == null) {
            return false;
        }
        fire(worldId, OverlayPayloadEncoder.markerRemove(id));
        return true;
    }

    public synchronized List<byte[]> createFullSync(String worldId) {
        WorldOverlays world = worlds.get(worldId);
        return OverlayPayloadEncoder.fullSync(
                categories.values(),
                world == null ? ImmutableList.of() : world.regions.values(),
                world == null ? ImmutableList.of() : world.markers.values(),
                icons.keySet()
        );
    }

    public synchronized void replace(OverlayStore previous, OverlayStore next) {
        next.icons.values().forEach(this::putIcon);
        next.categories.values().forEach(this::putCategory);
        next.worlds.forEach((worldId, world) -> {
            world.regions.values().forEach(region -> putRegion(worldId, region));
            world.markers.values().forEach(marker -> putMarker(worldId, marker));
        });
        previous.categories.keySet().stream().filter(id -> !next.categories.containsKey(id)).forEach(this::removeCategory);
        previous.worlds.forEach((worldId, world) -> {
            WorldOverlays kept = next.worlds.getOrDefault(worldId, new WorldOverlays());
            world.regions.keySet().stream().filter(id -> !kept.regions.containsKey(id)).forEach(id -> removeRegion(worldId, id));
            world.markers.keySet().stream().filter(id -> !kept.markers.containsKey(id)).forEach(id -> removeMarker(worldId, id));
        });
    }

    public synchronized String summary() {
        int regions = worlds.values().stream().mapToInt(world -> world.regions.size()).sum();
        int markers = worlds.values().stream().mapToInt(world -> world.markers.size()).sum();
        return categories.size() + " categories, " + regions + " regions, " + markers + " markers";
    }

    private WorldOverlays world(String worldId) {
        return worlds.computeIfAbsent(Objects.requireNonNull(worldId, "worldId"), id -> new WorldOverlays());
    }

    private void fire(String worldId, byte[] payload) {
        for (Listener listener : listeners) {
            listener.onChange(worldId, payload);
        }
    }

    public interface Listener {
        void onChange(String worldId, byte[] payload);
    }

    private static final class WorldOverlays {
        private final Map<String, OverlayRegion> regions = new LinkedHashMap<>();
        private final Map<String, OverlayMarker> markers = new LinkedHashMap<>();
    }
}
