package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class WorldMapExportTest {
    @Test
    void sizeFollowsScaleAndArea() {
        assertEquals(512, WorldMapExport.pixels(0, 255, 2));
        assertEquals(256, WorldMapExport.pixels(-128, 127, 1));
        assertEquals(32, WorldMapExport.pixels(0, 255, -8));
        assertEquals(33, WorldMapExport.pixels(0, 256, -8));
        assertEquals(1, WorldMapExport.pixels(5, 5, -4));
        assertEquals(4L * 60_000_001L, WorldMapExport.pixels(-30_000_000, 30_000_000, 4));
    }

    @Test
    void pixelsMapBackToBlocks() {
        assertEquals(-100, WorldMapExport.blockAt(-100, 0, 4));
        assertEquals(-100, WorldMapExport.blockAt(-100, 3, 4));
        assertEquals(-99, WorldMapExport.blockAt(-100, 4, 4));
        assertEquals(12, WorldMapExport.blockAt(0, 1, -8));
        assertEquals(1, WorldMapExport.blockAt(0, 0, -2));
    }

    @Test
    void limitsAndEstimates() {
        assertTrue(WorldMapExport.fits(WorldMapExport.MAX_SIDE, 1));
        assertFalse(WorldMapExport.fits(WorldMapExport.MAX_SIDE + 1L, 1));
        assertFalse(WorldMapExport.fits(0, 10));
        assertEquals(2L * 1024 * 1024, WorldMapExport.estimatedBytes(1024, 1024));
        assertEquals("~2.0 MB", WorldMapExportPanel.formatBytes(2L * 1024 * 1024));
        assertEquals("~1 KB", WorldMapExportPanel.formatBytes(10));
    }

    @Test
    void exploredBoundsCoverRegionFiles() {
        assertArrayEquals(new int[] { -512, 0, 511, 511 }, WorldMapExport.exploredBounds(new String[] { "-2,0.zip", "1,1.zip", "images", "bad.zip", "x,y.zip" }));
        assertNull(WorldMapExport.exploredBounds(new String[] { "control" }));
    }

    @Test
    void pngWriterRoundTrips() throws Exception {
        int[] pixels = { 0xFF102030, 0x00000000, 0x80FF0000, 0xFF00FF00, 0xFFFFFFFF, 0x40123456 };
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (WorldMapExport.PngWriter png = new WorldMapExport.PngWriter(bytes, 3, 2)) {
            png.rows(pixels, 3, 1);
            png.rows(new int[] { pixels[3], pixels[4], pixels[5] }, 3, 1);
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes.toByteArray()));
        assertEquals(3, image.getWidth());
        assertEquals(2, image.getHeight());
        for (int i = 0; i < pixels.length; i++) {
            assertEquals(pixels[i], image.getRGB(i % 3, i / 3));
        }
    }

    @Test
    void simplifyDropsNearDuplicatesAndClosingPoint() {
        float[] raw = { 0, 0, 0.1F, 0.1F, 10, 0, 10, 0.2F, 10, 10, 0, 10, 0.2F, 0.1F };
        assertArrayEquals(new float[] { 0, 0, 10, 0, 10, 10, 0, 10 }, WorldMapExport.simplify(raw, 0.5F));
        assertNull(WorldMapExport.simplify(new float[] { 0, 0, 0.1F, 0, 5, 5, 5.1F, 5 }, 0.5F));
        assertNull(WorldMapExport.simplify(new float[] { 0, 0, 5, 0, 10, 0 }, 0.5F));
        assertArrayEquals(new int[] { -3, 2, 9, 6 }, WorldMapExport.shapeBounds(new float[] { -2.5F, 2, 10, 3, 4, 6.5F }));
    }

    @Test
    void maskRowFillsConcaveShapeEvenOdd() {
        float[] u = { 0, 0, 3, 0, 3, 8, 6, 8, 6, 0, 9, 0, 9, 10, 0, 10 };
        int[] blockX = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 };
        double[] scratch = new double[u.length / 2];
        int[] upper = filled(blockX.length);
        WorldMapExport.maskRow(u, 4.5, blockX, scratch, upper, 0);
        assertArrayEquals(new int[] { 1, 1, 1, 0, 0, 0, 1, 1, 1, 0, 0 }, upper);
        int[] lower = filled(blockX.length);
        WorldMapExport.maskRow(u, 9.5, blockX, scratch, lower, 0);
        assertArrayEquals(new int[] { 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0 }, lower);
        int[] outside = filled(blockX.length);
        WorldMapExport.maskRow(u, 10.5, blockX, scratch, outside, 0);
        assertArrayEquals(new int[blockX.length], outside);
    }

    private static int[] filled(int length) {
        int[] values = new int[length];
        Arrays.fill(values, 1);
        return values;
    }
}
