package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnChunk;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRegion;
import com.mamiyaotaru.voxelmap.persistent.columns.LevelChunkColumnSource;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import com.mamiyaotaru.voxelmap.util.Waypoint;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.chunk.Chunk;

public final class ColumnStore {
    private static final long SAVE_INTERVAL = 30000L;
    private static final double NEARBY_RADIUS = 256.0;

    private final Map<String, ColumnRegion> regions = new ConcurrentHashMap<>();
    final Set<String> dirty = ConcurrentHashMap.newKeySet();
    private final Map<Long, Long> changes = new ConcurrentHashMap<>();
    private final Map<String, Long> lastAccess = new ConcurrentHashMap<>();
    private final MissingMemo absent = new MissingMemo(10000L, 4096);
    private volatile int generation;
    private static final long IDLE_EVICT = 120000L;
    private final Set<Long> pendingCaptures = ConcurrentHashMap.newKeySet();
    private volatile WorldClient level;
    private volatile File directory;
    private long lastSave = System.currentTimeMillis();
    private final Map<Long, Integer> visitTicks = new ConcurrentHashMap<>();
    private final Set<Long> visited = ConcurrentHashMap.newKeySet();
    private boolean visitsLoaded;
    private boolean visitsDirty;
    private long lastVisit;

    public synchronized void newWorld(WorldClient level) {
        File oldDir = this.directory;
        Map<String, ColumnRegion> toSave = new java.util.HashMap<>();
        for (String key : this.dirty) {
            ColumnRegion region = this.regions.get(key);
            if (region != null) {
                toSave.put(key, region);
            }
        }
        if (oldDir != null) {
            for (Map.Entry<String, ColumnRegion> entry : toSave.entrySet()) {
                Path file = regionFile(oldDir.toPath(), entry.getKey());
                ThreadManager.submitSave(file, () -> {
                    try {
                        Files.createDirectories(oldDir.toPath());
                        entry.getValue().save(file);
                    } catch (IOException e) {
                        VoxelConstants.getLogger().warn("Could not save 3D map region " + entry.getKey(), e);
                    }
                });
            }
            if (this.visitsDirty) {
                String visits = this.visitsText();
                Path file = oldDir.toPath().resolve("visited.txt");
                ThreadManager.submitSave(file, () -> {
                    try {
                        Files.createDirectories(oldDir.toPath());
                        ThreadManager.writeAtomically(file, visits.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        VoxelConstants.getLogger().warn("Could not save visited areas", e);
                    }
                });
            }
        }
        this.regions.clear();
        this.absent.clear();
        this.changes.clear();
        this.lastAccess.clear();
        this.dirty.clear();
        this.pendingCaptures.clear();
        this.generation++;
        this.level = level;
        this.directory = null;
        this.visitTicks.clear();
        this.visited.clear();
        this.visitsLoaded = false;
        this.visitsDirty = false;
    }

    public void recordVisit(int blockX, int blockZ) {
        if (this.level == null) {
            return;
        }
        this.loadVisits();
        long key = (long) (blockX >> 6) << 32 | ((blockZ >> 6) & 0xFFFFFFFFL);
        if (this.visited.contains(key)) {
            return;
        }
        long now = System.currentTimeMillis();
        int elapsed = (int) Math.min(1000L, Math.max(0L, now - this.lastVisit));
        this.lastVisit = now;
        int millis = this.visitTicks.merge(key, elapsed, Integer::sum);
        if (millis >= 60000) {
            this.visited.add(key);
            this.visitsDirty = true;
        }
    }

    private boolean nearVisited(int x, int z) {
        this.loadVisits();
        int cellX = x >> 6;
        int cellZ = z >> 6;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (this.visited.contains((long) (cellX + dx) << 32 | ((cellZ + dz) & 0xFFFFFFFFL))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void loadVisits() {
        if (this.visitsLoaded) {
            return;
        }
        File dir = this.directory();
        if (dir == null) {
            return;
        }
        this.visitsLoaded = true;
        Path file = dir.toPath().resolve("visited.txt");
        ThreadManager.awaitSave(file);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file)) {
                String[] parts = line.trim().split(",");
                if (parts.length == 2) {
                    this.visited.add((long) Integer.parseInt(parts[0]) << 32 | (Integer.parseInt(parts[1]) & 0xFFFFFFFFL));
                }
            }
        } catch (IOException | NumberFormatException e) {
            VoxelConstants.getLogger().warn("Could not read visited areas", e);
        }
    }

    private void saveVisits(File dir) throws IOException {
        if (!this.visitsDirty) {
            return;
        }
        this.visitsDirty = false;
        try {
            Files.createDirectories(dir.toPath());
            ThreadManager.writeAtomically(dir.toPath().resolve("visited.txt"), this.visitsText().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            this.visitsDirty = true;
            throw e;
        }
    }

    private String visitsText() {
        StringBuilder builder = new StringBuilder();
        for (long key : this.visited) {
            builder.append((int) (key >> 32)).append(',').append((int) key).append('\n');
        }
        return builder.toString();
    }

    public boolean captureEnabled(MapSettingsManager options) {
        return options.map3dAllowed && options.map3dCapture != 0;
    }

    public void capture(Chunk chunk, MapSettingsManager options) {
        WorldClient currentLevel = this.level;
        if (currentLevel == null || chunk == null || chunk.isEmpty() || !this.captureEnabled(options)) {
            return;
        }
        int chunkX = chunk.getChunkCoordIntPair().chunkXPos;
        int chunkZ = chunk.getChunkCoordIntPair().chunkZPos;
        if (options.map3dCapture == 2 && !this.nearPointOfInterest(chunkX * 16 + 8, chunkZ * 16 + 8)) {
            return;
        }
        if (options.map3dCapture == 3 && !this.nearVisited(chunkX * 16 + 8, chunkZ * 16 + 8)) {
            return;
        }
        long key = (long) chunkX << 32 | (chunkZ & 0xFFFFFFFFL);
        int captureGeneration = this.generation;
        if (!this.pendingCaptures.add(key)) {
            return;
        }
        ThreadManager.saveExecutorService.execute(() -> {
            if (captureGeneration != this.generation) {
                return;
            }
            this.pendingCaptures.remove(key);
            try {
                ColumnRegion region = this.captureRegion(captureGeneration, chunkX >> 4, chunkZ >> 4);
                if (region == null) {
                    return;
                }
                ColumnChunk encoded = LevelChunkColumnSource.encode(currentLevel, chunk, (x, z) -> Legacy.loadedChunk(currentLevel, x, z), region);
                if (Legacy.loadedChunk(currentLevel, chunkX, chunkZ) != chunk) {
                    return;
                }
                synchronized (this) {
                    if (captureGeneration != this.generation) {
                        return;
                    }
                    if (region.putChunk(chunkX, chunkZ, encoded)) {
                        this.changes.put(key, (System.nanoTime() / 1000000L));
                    }
                    this.dirty.add(key(chunkX >> 4, chunkZ >> 4));
                }
            } catch (RuntimeException e) {
                VoxelConstants.getLogger().warn("3D capture failed for chunk " + chunkX + "," + chunkZ, e);
            }
        });
    }

    int generation() {
        return this.generation;
    }

    synchronized ColumnRegion captureRegion(int captureGeneration, int regionX, int regionZ) {
        return captureGeneration == this.generation ? this.region(regionX, regionZ, true) : null;
    }

    public ColumnRegion region(int regionX, int regionZ, boolean create) {
        String key = key(regionX, regionZ);
        this.lastAccess.put(key, System.currentTimeMillis());
        ColumnRegion region = this.regions.get(key);
        if (region != null || !create && this.absent.contains(key, System.currentTimeMillis())) {
            return region;
        }
        int resolvedGeneration = this.generation;
        File dir = this.directory();
        Path file = dir == null ? null : dir.toPath().resolve(ColumnRegion.fileName(regionX, regionZ));
        if (file != null) {
            ThreadManager.awaitSave(file);
        }
        synchronized (this) {
            if (resolvedGeneration != this.generation) {
                return null;
            }
            region = this.regions.get(key);
            if (region != null) {
                return region;
            }
            if (file != null) {
                if (Files.isRegularFile(file)) {
                    try {
                        region = ColumnRegion.load(file);
                    } catch (IOException e) {
                        VoxelConstants.getLogger().warn("Could not read 3D map region " + file, e);
                    }
                }
            }
            if (region == null) {
                if (!create) {
                    if (dir != null) {
                        this.absent.add(key, System.currentTimeMillis());
                    }
                    return null;
                }
                region = new ColumnRegion();
            }
            this.absent.remove(key);
            this.regions.put(key, region);
            return region;
        }
    }

    public ColumnChunk chunk(int chunkX, int chunkZ) {
        ColumnRegion region = this.region(chunkX >> 4, chunkZ >> 4, false);
        return region == null ? null : region.getChunk(chunkX, chunkZ);
    }

    public long changedAt(int chunkX, int chunkZ) {
        return this.changes.getOrDefault((long) chunkX << 32 | (chunkZ & 0xFFFFFFFFL), 0L);
    }

    public void tick() {
        if (System.currentTimeMillis() - this.lastSave > SAVE_INTERVAL) {
            this.lastSave = System.currentTimeMillis();
            ThreadManager.saveExecutorService.execute(() -> {
                this.saveAll();
                this.evictIdle();
            });
        }
    }

    private synchronized void evictIdle() {
        long now = System.currentTimeMillis();
        this.regions.keySet().removeIf(key -> !this.dirty.contains(key) && now - this.lastAccess.getOrDefault(key, 0L) > IDLE_EVICT);
        this.lastAccess.keySet().retainAll(this.regions.keySet());
    }

    public synchronized void saveAll() {
        File dir = this.directory();
        if (dir == null) {
            return;
        }
        try {
            this.saveVisits(dir);
        } catch (IOException e) {
            VoxelConstants.getLogger().warn("Could not save visited areas", e);
        }
        this.saveDirty(dir.toPath());
    }

    synchronized void saveDirty(Path dir) {
        for (String key : new ArrayList<>(this.dirty)) {
            ColumnRegion region = this.regions.get(key);
            if (region == null) {
                this.dirty.remove(key);
                continue;
            }
            try {
                Files.createDirectories(dir);
                region.save(regionFile(dir, key));
                this.dirty.remove(key);
                this.absent.remove(key);
            } catch (IOException e) {
                VoxelConstants.getLogger().warn("Could not save 3D map region " + key, e);
            }
        }
    }

    private static Path regionFile(Path dir, String key) {
        String[] parts = key.split(",");
        return dir.resolve(ColumnRegion.fileName(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
    }

    private File directory() {
        int resolvedGeneration = this.generation;
        File dir = this.directory;
        WorldClient currentLevel = this.level;
        if (dir != null || currentLevel == null || VoxelConstants.getVoxelMapInstance().getPersistentMap().subworldPending()) {
            return dir;
        }
        String subworld = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
        String subworldPart = subworld == null || subworld.isEmpty() ? "" : TextUtils.scrubNameFile(subworld) + "/";
        String dimension = TextUtils.scrubNameFile(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(currentLevel).getStorageName());
        dir = new File(VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir(subworldPart + dimension), "3d");
        synchronized (this) {
            if (resolvedGeneration != this.generation) {
                return null;
            }
            if (this.directory == null) {
                this.directory = dir;
            }
            return this.directory;
        }
    }

    private boolean nearPointOfInterest(int x, int z) {
        double radiusSq = NEARBY_RADIUS * NEARBY_RADIUS;
        for (Waypoint waypoint : VoxelConstants.getVoxelMapInstance().getWaypointManager().getWaypoints()) {
            if (waypoint.inWorld && waypoint.inDimension) {
                double dx = waypoint.getX() - x;
                double dz = waypoint.getZ() - z;
                if (dx * dx + dz * dz <= radiusSq) {
                    return true;
                }
            }
        }
        for (OverlayMarker marker : OverlayManager.markers()) {
            double dx = marker.x() - x;
            double dz = marker.z() - z;
            if (dx * dx + dz * dz <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    private static String key(int regionX, int regionZ) {
        return regionX + "," + regionZ;
    }

    static final class MissingMemo {
        private final Map<String, Long> misses = new ConcurrentHashMap<>();
        private final long ttl;
        private final int maxEntries;

        MissingMemo(long ttl, int maxEntries) {
            this.ttl = ttl;
            this.maxEntries = maxEntries;
        }

        boolean contains(String key, long now) {
            Long at = this.misses.get(key);
            if (at == null) {
                return false;
            }
            if (now - at < this.ttl) {
                return true;
            }
            this.misses.remove(key, at);
            return false;
        }

        void add(String key, long now) {
            if (this.misses.size() >= this.maxEntries) {
                this.misses.clear();
            }
            this.misses.put(key, now);
        }

        void remove(String key) {
            this.misses.remove(key);
        }

        void clear() {
            this.misses.clear();
        }

        int size() {
            return this.misses.size();
        }
    }
}
