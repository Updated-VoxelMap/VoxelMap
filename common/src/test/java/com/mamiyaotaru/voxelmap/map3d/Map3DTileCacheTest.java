package com.mamiyaotaru.voxelmap.map3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

class Map3DTileCacheTest {
    private static final ObliqueMapView.Spec SPEC = new ObliqueMapView.Spec(false, 1, 0, false, Integer.MAX_VALUE, 0);

    private static Map3DTileCache.Tile tile(long bytes) {
        return new Map3DTileCache.Tile(SPEC, null, 0, 0, bytes, 1, Set.of(), 0L, 0L);
    }

    @Test
    void evictsLeastRecentlyUsedButKeepsWanted() {
        Map3DTileCache cache = new Map3DTileCache(30, 100);
        cache.put(1, tile(10), Set.of());
        cache.put(2, tile(10), Set.of());
        cache.put(3, tile(10), Set.of());
        cache.get(1);
        cache.put(4, tile(10), Set.of(2L, 4L));
        assertNull(cache.get(3));
        assertNotNull(cache.get(1));
        assertNotNull(cache.get(2));
        assertEquals(30, cache.bytes());
    }

    @Test
    void replacingAndClearingTracksBytesAndEpoch() {
        Map3DTileCache cache = new Map3DTileCache(100, 100);
        cache.anchor(1024, -1024);
        cache.put(1, tile(10), Set.of());
        cache.put(1, tile(25), Set.of());
        assertEquals(25, cache.bytes());
        assertEquals(1, cache.size());
        int epoch = cache.epoch();
        cache.clear();
        assertEquals(0, cache.bytes());
        assertEquals(0, cache.size());
        assertEquals(epoch + 1, cache.epoch());
        assertEquals(false, cache.anchored());
    }

    @Test
    void capsEntriesAndReportsFullBudget() {
        Map3DTileCache cache = new Map3DTileCache(15, 2);
        cache.put(1, tile(0), Set.of());
        cache.put(2, tile(0), Set.of());
        cache.put(3, tile(0), Set.of());
        assertEquals(2, cache.size());
        assertNull(cache.get(1));
        cache.put(4, tile(10), Set.of(3L, 4L));
        cache.put(5, tile(10), Set.of(3L, 4L, 5L));
        assertEquals(true, cache.full());
        assertEquals(3, cache.size());
    }
}
