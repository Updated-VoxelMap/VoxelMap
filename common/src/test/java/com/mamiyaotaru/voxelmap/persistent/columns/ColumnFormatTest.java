package com.mamiyaotaru.voxelmap.persistent.columns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ColumnFormatTest {
    private final RegionPalette palette = new RegionPalette();
    private final int stone = this.palette.idFor("minecraft:stone");
    private final int glass = this.palette.idFor("minecraft:glass");
    private final int diamond = this.palette.idFor("minecraft:diamond_ore");
    private final int water = this.palette.idFor("minecraft:water[level=0]");
    private final Set<Integer> opaque = Set.of(this.stone, this.diamond);

    @Test
    void roundTripWithoutCulling() {
        TestWorld.Blocks blocks = (x, y, z) -> Math.floorMod(x * 7 + y * 3 + z * 11, 5) == 0 ? this.glass : y < 10 ? this.water : 0;
        TestWorld world = new TestWorld(-16, 31, 0, 0, blocks, (x, y, z) -> 0, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.OVERWORLD);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int total = 0;
                for (ColumnRun run : chunk.runs(x, z)) {
                    total += run.length();
                }
                assertEquals(48, total);
                for (int y = -16; y <= 31; y++) {
                    assertEquals(blocks.at(x, y, z), chunk.stateAt(x, y, z));
                }
            }
        }
        assertEquals(0, chunk.stateAt(0, 100, 0));
    }

    @Test
    void cullingMergesHiddenBlocks() {
        TestWorld.Blocks blocks = (x, y, z) -> y > 20 ? 0 : (y == 5 || y == -5) && x == 8 && z == 8 ? this.diamond : this.stone;
        TestWorld world = new TestWorld(-16, 31, 0, 0, blocks, (x, y, z) -> 0, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.OVERWORLD);
        int deepslate = this.palette.idFor("minecraft:deepslate[axis=y]");
        assertEquals(this.stone, chunk.stateAt(8, 5, 8));
        assertEquals(deepslate, chunk.stateAt(8, -5, 8));
        List<ColumnRun> runs = chunk.runs(8, 8);
        assertEquals(List.of(0, this.stone, deepslate, this.stone), runs.stream().map(ColumnRun::paletteIndex).toList());
        assertEquals(20, chunk.topNonAir(8, 8));
        assertEquals(-16, runs.get(3).topY());
        assertEquals(1, runs.get(3).length());

        ColumnChunk nether = ColumnEncoder.encode(world, this.palette, ColumnDimension.NETHER);
        assertEquals(this.palette.idFor("minecraft:netherrack"), nether.stateAt(8, -5, 8));
    }

    @Test
    void chunkBordersStayVisibleWithoutNeighbours() {
        TestWorld.Blocks blocks = (x, y, z) -> y > 20 ? 0 : y == 5 ? this.diamond : this.stone;
        TestWorld missing = new TestWorld(-16, 31, 0, 0, blocks, (x, y, z) -> 0, this.opaque, false);
        ColumnChunk chunk = ColumnEncoder.encode(missing, this.palette, ColumnDimension.OVERWORLD);
        assertEquals(this.diamond, chunk.stateAt(0, 5, 7));
        assertEquals(this.diamond, chunk.stateAt(15, 5, 7));
        assertEquals(this.diamond, chunk.stateAt(7, 5, 0));
        assertEquals(this.diamond, chunk.stateAt(7, 5, 15));
        assertEquals(this.stone, chunk.stateAt(7, 5, 7));
        assertEquals(this.stone, chunk.stateAt(1, 5, 7));

        TestWorld present = new TestWorld(-16, 31, 0, 0, blocks, (x, y, z) -> 0, this.opaque, true);
        assertEquals(this.stone, ColumnEncoder.encode(present, this.palette, ColumnDimension.OVERWORLD).stateAt(0, 5, 7));
    }

    @Test
    void waterSurroundedByWaterIsKept() {
        TestWorld.Blocks blocks = (x, y, z) -> y > 20 ? 0 : y > 10 ? this.water : this.stone;
        TestWorld world = new TestWorld(-16, 31, 0, 0, blocks, (x, y, z) -> 0, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.OVERWORLD);
        assertEquals(this.water, chunk.stateAt(4, 15, 4));
        assertEquals(this.stone, chunk.stateAt(4, 10, 4));
        assertEquals(5, chunk.runs(4, 4).size());
    }

    @Test
    void lightIsTakenAboveSolidRunTopAndAtAirRunTop() {
        TestWorld.Blocks blocks = (x, y, z) -> y > 20 ? 0 : y > 18 ? this.glass : this.stone;
        TestWorld.Light light = (x, y, z) -> ((y & 15) << 4) | (x & 15);
        TestWorld world = new TestWorld(-16, 31, 0, 0, blocks, light, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.OVERWORLD);
        List<ColumnRun> runs = chunk.runs(3, 9);
        assertEquals(31, runs.get(0).topY());
        assertEquals(31 & 15, runs.get(0).skyLight());
        assertEquals(3, runs.get(0).blockLight());
        assertEquals(this.glass, runs.get(1).paletteIndex());
        assertEquals(20, runs.get(1).topY());
        assertEquals(21 & 15, runs.get(1).skyLight());
        assertEquals(3, runs.get(1).blockLight());
        assertEquals(19 & 15, runs.get(2).skyLight());
        assertEquals(18, chunk.firstSolidAtOrBelow(3, 18, 9));
        assertEquals(20, chunk.firstSolidAtOrBelow(3, 25, 9));
    }

    @Test
    void firstSolidReturnsNoneInEmptyColumn() {
        TestWorld world = new TestWorld(0, 15, 0, 0, (x, y, z) -> 0, (x, y, z) -> 0xF0, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.END);
        assertEquals(ColumnChunk.NONE, chunk.topNonAir(0, 0));
        assertEquals(1, chunk.runs(0, 0).size());
        assertEquals(15, chunk.runs(0, 0).get(0).skyLight());
    }

    @Test
    void varIntEdgeCases() {
        int[] values = { 0, 1, 127, 128, 255, 16383, 16384, 2097151, 2097152, Integer.MAX_VALUE, -1, Integer.MIN_VALUE };
        int[] sizes = { 1, 1, 1, 2, 2, 2, 3, 3, 4, 5, 5, 5 };
        for (int i = 0; i < values.length; i++) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            VarInt.write(out, values[i]);
            assertEquals(sizes[i], out.size(), "size of " + values[i]);
            VarInt.writeSigned(out, values[i]);
            VarInt.Reader reader = new VarInt.Reader(out.toByteArray(), 0);
            assertEquals(values[i], reader.read());
            assertEquals(values[i], reader.readSigned());
            assertEquals(out.size(), reader.pos());
        }
        ByteArrayOutputStream small = new ByteArrayOutputStream();
        VarInt.writeSigned(small, -64);
        assertEquals(1, small.size());
        assertThrows(IllegalArgumentException.class, () -> new VarInt.Reader(new byte[] { -1, -1, -1, -1, -1, 1 }, 0).read());
    }

    @Test
    void wideOffsetTable() {
        TestWorld.Blocks blocks = (x, y, z) -> (y & 1) == 0 ? this.glass : this.water;
        TestWorld world = new TestWorld(-64, 319, 0, 0, blocks, (x, y, z) -> y & 0xFF, this.opaque, true);
        ColumnChunk chunk = ColumnEncoder.encode(world, this.palette, ColumnDimension.OVERWORLD);
        assertTrue(chunk.sizeInBytes() > 0xFFFF);
        assertEquals(this.glass, chunk.stateAt(15, 318, 15));
        assertEquals(this.water, chunk.stateAt(15, 319, 15));
    }

    @Test
    void regionFileRoundTrip(@TempDir Path dir) throws IOException {
        ColumnRegion region = new ColumnRegion();
        RegionPalette regionPalette = region.palette();
        int dirt = regionPalette.idFor("minecraft:dirt");
        int grass = regionPalette.idFor("minecraft:grass_block");
        TestWorld.Blocks blocks = (x, y, z) -> y > 64 + (x & 3) ? 0 : y == 64 + (x & 3) ? grass : dirt;
        TestWorld world = new TestWorld(-64, 319, 32, 48, blocks, (x, y, z) -> 0xF0, Set.of(dirt), true);
        ColumnChunk chunk = ColumnEncoder.encode(world, regionPalette, ColumnDimension.OVERWORLD);
        region.putChunk(2, 3, chunk);
        region.putChunk(-1, -1, chunk);

        Path file = dir.resolve(ColumnRegion.fileName(-1, 2));
        region.save(file);
        assertEquals("-1,2.v3d", file.getFileName().toString());
        assertTrue(Files.exists(file));
        assertTrue(Files.notExists(dir.resolve("-1,2.v3d.tmp")));
        byte[] raw = Files.readAllBytes(file);
        assertEquals('V', raw[0]);
        assertEquals('D', raw[3]);
        assertEquals(2, raw[4]);

        ColumnRegion loaded = ColumnRegion.load(file);
        assertNull(loaded.getChunk(0, 0));
        assertNotNull(loaded.getChunk(15, 15));
        ColumnChunk copy = loaded.getChunk(2, 3);
        assertEquals(regionPalette.size(), loaded.palette().size());
        for (int i = 0; i < regionPalette.size(); i++) {
            assertEquals(regionPalette.name(i), loaded.palette().name(i));
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                assertEquals(chunk.runs(x, z), copy.runs(x, z));
            }
        }
        assertEquals(66, copy.topNonAir(2, 0));

        Files.write(file, Arrays.copyOf(raw, raw.length / 2));
        assertThrows(IOException.class, () -> ColumnRegion.load(file));
        Files.write(file, new byte[] { 'V', 'M', '3', 'D', 1, 5, 5, 5 });
        assertThrows(IOException.class, () -> ColumnRegion.load(file));
        Files.write(file, new byte[] { 'X', 'M', '3', 'D', 1 });
        assertThrows(IOException.class, () -> ColumnRegion.load(file));
    }

    @Test
    void realVersion1RegionsRoundTripAsVersion2() throws IOException {
        for (String name : List.of("0,-1.v3d", "0,0.v3d")) {
            byte[] v1;
            try (InputStream in = ColumnFormatTest.class.getResourceAsStream("/columns/" + name)) {
                assertNotNull(in, name);
                v1 = in.readAllBytes();
            }
            assertEquals(1, v1[4]);
            ColumnRegion original = ColumnRegion.fromBytes(v1);
            byte[] v2 = original.toBytes();
            assertEquals(ColumnRegion.VERSION, v2[4]);
            ColumnRegion copy = ColumnRegion.fromBytes(v2);
            int chunks = 0;
            for (int chunkZ = 0; chunkZ < 16; chunkZ++) {
                for (int chunkX = 0; chunkX < 16; chunkX++) {
                    ColumnChunk expected = original.getChunk(chunkX, chunkZ);
                    ColumnChunk actual = copy.getChunk(chunkX, chunkZ);
                    if (expected == null) {
                        assertNull(actual);
                        continue;
                    }
                    chunks++;
                    assertEquals(expected.minY(), actual.minY());
                    assertEquals(expected.maxY(), actual.maxY());
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            assertEquals(expected.runs(x, z), actual.runs(x, z), name + " chunk " + chunkX + "," + chunkZ + " column " + x + "," + z);
                        }
                    }
                }
            }
            assertEquals(original.palette().names(), copy.palette().names());
            assertTrue(v2.length < v1.length);
            System.out.printf("VM3D %s: %d chunks, v1 %d B/chunk, v2 %d B/chunk (%.2fx smaller), v2 decode %.1f ms%n",
                    name, chunks, v1.length / chunks, v2.length / chunks, v1.length / (double) v2.length, decodeMillis(v2));
        }

        ColumnRegion full = new ColumnRegion();
        ColumnRegion[] sources = { load("0,-1.v3d"), load("0,0.v3d") };
        List<String> names = sources[0].palette().names();
        List<ColumnChunk> available = new ArrayList<>();
        for (int i = 0; i < 256; i++) {
            ColumnChunk chunk = sources[0].getChunk(i & 15, i >> 4);
            if (chunk != null) {
                available.add(chunk);
            }
        }
        for (String paletteName : names) {
            full.palette().idFor(paletteName);
        }
        for (int i = 0; i < 256; i++) {
            full.putChunk(i & 15, i >> 4, available.get(i % available.size()));
        }
        byte[] fullBytes = full.toBytes();
        System.out.printf("VM3D full 256-chunk region (tiled): %d B, decode %.1f ms%n", fullBytes.length, decodeMillis(fullBytes));
        assertEquals(full.getChunk(5, 9).runs(3, 4), ColumnRegion.fromBytes(fullBytes).getChunk(5, 9).runs(3, 4));
    }

    private static ColumnRegion load(String name) throws IOException {
        try (InputStream in = ColumnFormatTest.class.getResourceAsStream("/columns/" + name)) {
            return ColumnRegion.fromBytes(in.readAllBytes());
        }
    }

    private static double decodeMillis(byte[] data) throws IOException {
        for (int i = 0; i < 5; i++) {
            ColumnRegion.fromBytes(data);
        }
        int rounds = 10;
        long start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            ColumnRegion.fromBytes(data);
        }
        return (System.nanoTime() - start) / 1e6 / rounds;
    }

    @Test
    void syntheticTypicalChunkSize() throws IOException {
        ColumnRegion region = new ColumnRegion();
        SyntheticTerrain terrain = new SyntheticTerrain(region.palette(), 64);
        int chunksPerSide = 4;
        long rawTotal = 0;
        long deflatedTotal = 0;
        for (int cx = 0; cx < chunksPerSide; cx++) {
            for (int cz = 0; cz < chunksPerSide; cz++) {
                TestWorld world = new TestWorld(-64, 319, cx * 16, cz * 16, terrain::block, terrain::light, terrain.opaque(), true);
                ColumnChunk chunk = ColumnEncoder.encode(world, region.palette(), ColumnDimension.OVERWORLD);
                region.putChunk(cx, cz, chunk);
                rawTotal += chunk.sizeInBytes();
                deflatedTotal += deflatedSize(chunk);
            }
        }
        int chunks = chunksPerSide * chunksPerSide;
        int regionBytes = region.toBytes().length;
        double perChunkInRegion = regionBytes / (double) chunks;
        System.out.printf("VM3D synthetic: %d chunks, raw %.0f B/chunk, deflated alone %.0f B/chunk, in region file %.0f B/chunk (%d B total)%n",
                chunks, rawTotal / (double) chunks, deflatedTotal / (double) chunks, perChunkInRegion, regionBytes);
        System.out.printf("VM3D synthetic: extrapolated region (256 chunks) ~%.0f KiB%n", perChunkInRegion * 256 / 1024.0);
        assertTrue(regionBytes > 0);
    }

    private static int deflatedSize(ColumnChunk chunk) {
        java.util.zip.Deflater deflater = new java.util.zip.Deflater(java.util.zip.Deflater.BEST_COMPRESSION);
        deflater.setInput(chunk.payload());
        deflater.finish();
        byte[] buffer = new byte[65536];
        int size = 0;
        while (!deflater.finished()) {
            size += deflater.deflate(buffer);
        }
        deflater.end();
        return size;
    }

    private static final class SyntheticTerrain {
        private final int air = 0;
        private final int grass;
        private final int dirt;
        private final int stone;
        private final int deepslate;
        private final int bedrock;
        private final int[] ores;
        private final Set<Long> carved = new HashSet<>();

        SyntheticTerrain(RegionPalette palette, int areaSize) {
            this.grass = palette.idFor("minecraft:grass_block");
            this.dirt = palette.idFor("minecraft:dirt");
            this.stone = palette.idFor("minecraft:stone");
            this.deepslate = palette.idFor("minecraft:deepslate");
            this.bedrock = palette.idFor("minecraft:bedrock");
            this.ores = new int[] {
                    palette.idFor("minecraft:coal_ore"), palette.idFor("minecraft:iron_ore"), palette.idFor("minecraft:copper_ore"),
                    palette.idFor("minecraft:gold_ore"), palette.idFor("minecraft:andesite"), palette.idFor("minecraft:gravel")
            };
            Random random = new Random(42);
            for (int worm = 0; worm < 12; worm++) {
                double x = random.nextDouble() * areaSize;
                double z = random.nextDouble() * areaSize;
                double y = -50 + random.nextDouble() * 100;
                double yaw = random.nextDouble() * Math.PI * 2;
                double pitch = 0;
                for (int step = 0; step < 120; step++) {
                    yaw += (random.nextDouble() - 0.5) * 0.6;
                    pitch = Math.max(-0.6, Math.min(0.6, pitch + (random.nextDouble() - 0.5) * 0.3));
                    x += Math.cos(yaw) * Math.cos(pitch);
                    z += Math.sin(yaw) * Math.cos(pitch);
                    y += Math.sin(pitch);
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                this.carved.add(key((int) Math.floor(x) + dx, (int) Math.floor(y) + dy, (int) Math.floor(z) + dz));
                            }
                        }
                    }
                }
            }
        }

        Set<Integer> opaque() {
            Set<Integer> set = new HashSet<>(Set.of(this.grass, this.dirt, this.stone, this.deepslate, this.bedrock));
            for (int ore : this.ores) {
                set.add(ore);
            }
            return set;
        }

        int surface(int x, int z) {
            return 64 + (int) Math.round(6 * Math.sin(x / 23.0) + 5 * Math.cos(z / 17.0) + 3 * Math.sin((x + z) / 7.0));
        }

        int block(int x, int y, int z) {
            int surface = this.surface(x, z);
            if (y > surface) {
                return this.air;
            }
            if (y == -64 || y < -59 && hash(x, y, z) % (y + 65) == 0) {
                return this.bedrock;
            }
            if (this.carved.contains(key(x, y, z))) {
                return this.air;
            }
            if (y == surface) {
                return this.grass;
            }
            if (y > surface - 4) {
                return this.dirt;
            }
            int h = hash(x, y, z);
            if (h % 100 < 2) {
                return this.ores[(h / 100) % this.ores.length];
            }
            return y >= 0 ? this.stone : this.deepslate;
        }

        int light(int x, int y, int z) {
            if (y > this.surface(x, z)) {
                return 0xF0;
            }
            return this.carved.contains(key(x, y, z)) && hash(x, y, z) % 50 == 0 ? 0x07 : 0;
        }

        private static long key(int x, int y, int z) {
            return ((long) x & 0x3FFFFF) << 42 | ((long) z & 0x3FFFFF) << 20 | (y & 0xFFFFF);
        }

        private static int hash(int x, int y, int z) {
            int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
            h ^= h >>> 13;
            h *= 0x5bd1e995;
            h ^= h >>> 15;
            return h & 0x7FFFFFFF;
        }
    }
}
