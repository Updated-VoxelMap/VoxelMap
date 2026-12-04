package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorldMapLookTest {
    @Test
    void fogMaskFadesSmoothlyFromUnexploredEdge() {
        int width = 256;
        int[] colors = new int[width * width];
        for (int i = 0; i < colors.length; i++) {
            if (i % width >= 64) {
                colors[i] = 0xFFFFFFFF;
            }
        }
        int[] alphas = FogMask.alphas(colors, width);
        int row = 10 * FogMask.SIZE;
        assertEquals(255, alphas[row + 31]);
        assertTrue(alphas[row + 32] > 200);
        assertTrue(alphas[row + 33] < alphas[row + 32]);
        assertTrue(alphas[row + 34] < alphas[row + 33]);
        assertEquals(0, alphas[row + 40]);
        java.util.Arrays.fill(colors, 0xFFFFFFFF);
        assertNull(FogMask.alphas(colors, width));
    }

    @Test
    void moonlightLiftsNightSkyButKeepsCavesAndBrightLight() {
        int night = PersistentMap.moonlight(0xFF202020, 15);
        assertTrue((night & 0xFF) >= 0xB0);
        assertTrue((night >> 16 & 0xFF) > (night & 0xFF));
        assertEquals(0xFF101010, PersistentMap.moonlight(0xFF101010, 0));
        assertEquals(0xFFFFFFFF, PersistentMap.moonlight(0xFFFFFFFF, 15));
    }

    @Test
    void persistenceWaitsForSubworldNameAfterLevelChange() {
        long switchedAt = 1000L;
        long until = switchedAt + PersistentMap.SUBWORLD_WAIT;
        assertTrue(PersistentMap.subworldPending("", until, switchedAt + 50L));
        assertTrue(!PersistentMap.subworldPending("survival", until, switchedAt + 50L));
        assertTrue(!PersistentMap.subworldPending("", until, until));
        assertTrue(!PersistentMap.subworldPending("", 0L, switchedAt));
    }
}
