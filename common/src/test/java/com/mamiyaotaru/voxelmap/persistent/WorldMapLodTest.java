package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorldMapLodTest {
    @Test
    void sliderAndPowerRoundTrip() {
        for (int power = PersistentMapSettingsManager.MIN_ZOOM_POWER; power <= PersistentMapSettingsManager.MAX_ZOOM_POWER; power++) {
            assertEquals(power, PersistentMapSettingsManager.sliderToPower(PersistentMapSettingsManager.powerToSlider(power)));
        }
        assertEquals(0.0F, PersistentMapSettingsManager.powerToSlider(-7));
        assertEquals(1.0F, PersistentMapSettingsManager.powerToSlider(5));
        assertEquals(-7, PersistentMapSettingsManager.sliderToPower(-1.0F));
        assertEquals(5, PersistentMapSettingsManager.sliderToPower(2.0F));
        assertEquals(-3, PersistentMapSettingsManager.powerOf(0.125F));
        assertEquals(-7, PersistentMapSettingsManager.powerOf(0.001F));
        assertEquals(-3, PersistentMapSettingsManager.powerOf(0.0F));
    }

    @Test
    void defaultsAndOldConfigsLoad() throws IOException {
        PersistentMapSettingsManager defaults = new PersistentMapSettingsManager();
        assertEquals(1.0F, defaults.zoom);
        assertEquals(0.0078125F, defaults.minZoom);
        assertEquals(32.0F, defaults.maxZoom);
        assertEquals(5000, defaults.cacheSize);
        assertEquals(0.125F, defaults.fullResMinZoom());

        File file = Files.createTempFile("voxelmap", ".properties").toFile();
        try {
            Files.writeString(file.toPath(), "Worldmap Zoom:4.0\nWorldmap Minimum Zoom:0.5\nWorldmap Maximum Zoom:16.0\nWorldmap Cache Size:500\n");
            PersistentMapSettingsManager old = new PersistentMapSettingsManager();
            old.loadAll(file);
            assertEquals(4.0F, old.zoom);
            assertEquals(0.5F, old.minZoom);
            assertEquals(16.0F, old.maxZoom);
            assertEquals(500, old.cacheSize);
            assertEquals(0.5F, old.fullResMinZoom());

            Files.writeString(file.toPath(), "Worldmap Zoom:0.001\nWorldmap Minimum Zoom:0.00390625\nWorldmap Maximum Zoom:32.0\nWorldmap Cache Size:5000\n");
            PersistentMapSettingsManager far = new PersistentMapSettingsManager();
            far.loadAll(file);
            assertEquals(0.0078125F, far.minZoom);
            assertEquals(0.0078125F, far.zoom);
            assertEquals(5000, far.cacheSize);
        } finally {
            file.delete();
        }
    }

    @Test
    void fullResCacheStaysBounded() {
        assertTrue(PersistentMapSettingsManager.minCacheSize(0.125F) <= 5000);
        PersistentMapSettingsManager options = new PersistentMapSettingsManager();
        options.cacheSize = 300;
        assertEquals(0.5F, options.fullResMinZoom());
    }

    @Test
    void levelKeepsTexelsAtMostOnePixel() {
        assertEquals(0, WorldMapLod.levelFor(1.0F));
        assertEquals(0, WorldMapLod.levelFor(0.3F));
        assertEquals(0, WorldMapLod.levelFor(0.2F));
        assertEquals(0, WorldMapLod.levelFor(0.125F));
        assertEquals(0, WorldMapLod.levelFor(0.1F));
        assertEquals(1, WorldMapLod.levelFor(0.0625F));
        assertEquals(2, WorldMapLod.levelFor(1.0F / 32.0F));
        assertEquals(4, WorldMapLod.levelFor(1.0F / 128.0F));
        assertEquals(4, WorldMapLod.levelFor(1.0F / 4096.0F));
        assertEquals(128, WorldMapLod.blocksPerTexel(WorldMapLod.LEVELS - 1));
        for (float ppb = 1.0F / 128.0F; ppb < 0.25F; ppb *= 1.26F) {
            int level = WorldMapLod.levelFor(ppb);
            assertTrue(level == 0 || WorldMapLod.blocksPerTexel(level) * ppb <= 1.001F);
            assertTrue(level == WorldMapLod.LEVELS - 1 || WorldMapLod.blocksPerTexel(level + 1) * ppb > 1.001F);
        }
        assertEquals(2048, WorldMapLod.tileBlocks(0));
        assertEquals(32768, WorldMapLod.tileBlocks(4));
    }

    @Test
    void visibleTileBudgetIgnoresAlignment() {
        for (float zoom = 1.0F / 128.0F; zoom < 0.125F; zoom *= 1.05F) {
            float ppb = zoom * 2560.0F / 1600.0F;
            assertTrue(WorldMapLod.maxTiles(2560.0F / ppb, 1440.0F / ppb, WorldMapLod.levelFor(ppb)) <= WorldMapLod.MAX_VISIBLE);
        }
        float ppb4k = 0.99F / WorldMapLod.blocksPerTexel(1);
        assertTrue(WorldMapLod.maxTiles(3840.0F / ppb4k, 2160.0F / ppb4k, 0) > WorldMapLod.MAX_VISIBLE);
        assertTrue(WorldMapLod.maxTiles(3840.0F / ppb4k, 2160.0F / ppb4k, 1) <= WorldMapLod.MAX_VISIBLE);
        assertTrue(WorldMapLod.MAX_VISIBLE * 4 / 3 < WorldMapLod.MAX_TEXTURES);
    }

    @Test
    void obsoleteTileDirsAreDeletedOnlyInsideLod() throws IOException {
        File cache = Files.createTempDirectory("voxelmap").toFile();
        try {
            File keep = new File(cache, "lod/v3/abc/0/0,0.png");
            File v2 = new File(cache, "lod/v2/abc/0/0,0.png");
            File v1 = new File(cache, "lod/abc/1/0,0.png");
            File region = new File(cache, "0,0.zip");
            for (File file : new File[] { keep, v2, v1, region }) {
                file.getParentFile().mkdirs();
                Files.writeString(file.toPath(), "x");
            }
            WorldMapLod.deleteObsolete(cache);
            assertTrue(keep.isFile());
            assertTrue(region.isFile());
            assertFalse(new File(cache, "lod/v2").exists());
            assertFalse(new File(cache, "lod/abc").exists());
            WorldMapLod.deleteObsolete(new File(cache, "missing"));
            File other = new File(cache, "other");
            File victim = new File(other, "lod/v2/x.png");
            victim.getParentFile().mkdirs();
            Files.writeString(victim.toPath(), "x");
            File linked = new File(cache, "linked");
            linked.mkdirs();
            try {
                Files.createSymbolicLink(new File(linked, "lod").toPath(), new File(other, "lod").toPath());
            } catch (IOException | UnsupportedOperationException e) {
                return;
            }
            WorldMapLod.deleteObsolete(linked);
            assertTrue(victim.isFile());
        } finally {
            try (var paths = Files.walk(cache.toPath())) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Test
    void downsampleAveragesByAlpha() {
        int[] src = { 0xFFFF0000, 0xFF0000FF, 0x00000000, 0x00000000 };
        assertArrayEquals(new int[] { 0x7F7F007F }, WorldMapLod.downsample(src, 2, 2));
        assertArrayEquals(new int[] { 0 }, WorldMapLod.downsample(new int[4], 2, 2));
        int[] opaque = new int[16];
        java.util.Arrays.fill(opaque, 0xFF102030);
        assertArrayEquals(new int[] { 0xFF102030, 0xFF102030, 0xFF102030, 0xFF102030 }, WorldMapLod.downsample(opaque, 4, 2));
        int[] target = new int[16];
        WorldMapLod.downsampleInto(opaque, 4, 4, target, 4, 3, 2);
        assertEquals(0xFF102030, target[2 * 4 + 3]);
        assertEquals(0, target[0]);
    }

    @Test
    void lruEvictsOldestBeyondCapacity() {
        List<Integer> evicted = new ArrayList<>();
        WorldMapLod.Lru<Integer, Integer> lru = new WorldMapLod.Lru<>(3, evicted::add);
        lru.put(1, 1);
        lru.put(2, 2);
        lru.put(3, 3);
        lru.get(1);
        lru.put(4, 4);
        assertEquals(List.of(2), evicted);
        assertFalse(lru.containsKey(2));
        for (int i = 5; i < 500; i++) {
            lru.put(i, i);
            assertTrue(lru.size() <= 3);
        }
        assertEquals(3, lru.size());
        assertEquals(496, evicted.size());
    }
}
