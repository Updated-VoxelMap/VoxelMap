package com.mamiyaotaru.voxelmap.map3d;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.VertexBuffer;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class Map3DTileCache {
    static final long MAX_BYTES = 256L << 20;
    static final int MAX_ENTRIES = 8192;

    private final LinkedHashMap<Long, Tile> tiles = new LinkedHashMap<>(16, 0.75F, true);
    private final long maxBytes;
    private final int maxEntries;
    private long bytes;
    private int epoch;
    private boolean anchored;
    private int anchorX;
    private int anchorZ;

    @Desugar
    record Tile(ObliqueMapView.Spec spec, VertexBuffer buffer, int indexCount, int solidIndexCount, long bytes, int quads, Set<Long> missing, long builtAt, long startedAt) {
    }

    Map3DTileCache(long maxBytes, int maxEntries) {
        this.maxBytes = maxBytes;
        this.maxEntries = maxEntries;
    }

    Tile get(long key) {
        return this.tiles.get(key);
    }

    void put(long key, Tile tile, Set<Long> keep) {
        this.remove(key);
        this.tiles.put(key, tile);
        this.bytes += tile.bytes;
        this.trim(keep);
    }

    void trim(Set<Long> keep) {
        Iterator<Map.Entry<Long, Tile>> iterator = this.tiles.entrySet().iterator();
        while ((this.bytes > this.maxBytes || this.tiles.size() > this.maxEntries) && iterator.hasNext()) {
            Map.Entry<Long, Tile> entry = iterator.next();
            if (!keep.contains(entry.getKey())) {
                iterator.remove();
                this.release(entry.getValue());
            }
        }
    }

    void remove(long key) {
        Tile tile = this.tiles.remove(key);
        if (tile != null) {
            this.release(tile);
        }
    }

    void clear() {
        for (Tile tile : this.tiles.values()) {
            this.release(tile);
        }
        this.tiles.clear();
        this.epoch++;
        this.anchored = false;
    }

    private void release(Tile tile) {
        this.bytes -= tile.bytes;
        if (tile.buffer != null) {
            tile.buffer.close();
        }
    }

    boolean full() {
        return this.bytes > this.maxBytes;
    }

    long bytes() {
        return this.bytes;
    }

    int size() {
        return this.tiles.size();
    }

    int epoch() {
        return this.epoch;
    }

    boolean anchored() {
        return this.anchored;
    }

    int anchorX() {
        return this.anchorX;
    }

    int anchorZ() {
        return this.anchorZ;
    }

    void anchor(int anchorX, int anchorZ) {
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.anchored = true;
    }
}
