package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class CompressibleMapDataSurfaceTest {
    @Test
    void snapshotMatchesDataAndInvalidatesOnWrite() {
        CompressibleMapData data = new CompressibleMapData(null);
        data.setHeight(3, 200, -37);
        data.setLight(3, 200, 0xA7);
        CompressibleMapData.Surface surface = data.surface();
        assertEquals(data.getHeight(3, 200), surface.height(3, 200));
        assertEquals(-37, surface.height(3, 200));
        assertEquals(0xA7, surface.light(3, 200));
        assertEquals(Short.MIN_VALUE, surface.height(0, 0));
        assertNull(surface.state(3, 200));
        assertNull(surface.biome(0, 0));
        assertSame(surface, data.surface());
        data.setHeight(3, 200, 90);
        CompressibleMapData.Surface updated = data.surface();
        assertNotSame(surface, updated);
        assertEquals(-37, surface.height(3, 200));
        assertEquals(90, updated.height(3, 200));
        data.compress();
        assertEquals(90, data.surface().height(3, 200));
    }
}
