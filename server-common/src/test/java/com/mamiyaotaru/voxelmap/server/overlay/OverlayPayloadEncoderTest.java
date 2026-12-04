package com.mamiyaotaru.voxelmap.server.overlay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class OverlayPayloadEncoderTest {
    private static final OverlayCategory CATEGORY = new OverlayCategory("claims", "Claims", 0xFF00FF00, true, 3);
    private static final OverlayRegion RECT = new OverlayRegion("spawn", "claims", "Spawn", "Protected", 0x4000FF00, 0xFF00FF00,
            new OverlayRegion.Rectangle(-10, -20, 30, 40), new OverlayRegion.YRange(-64, 320));
    private static final OverlayRegion POLYGON = new OverlayRegion("poly", "", "Pölygon", "", 1, 2,
            new OverlayRegion.Polygon(List.of(new OverlayRegion.Point(0, 0), new OverlayRegion.Point(10, 0), new OverlayRegion.Point(0, 10))), null);
    private static final OverlayRegion CIRCLE = new OverlayRegion("circle", "unknown", "C", "T", 3, 4,
            new OverlayRegion.Circle(100, -100, 25), null);

    @Test
    void fullSyncRoundTrips() {
        OverlayIcon icon = new OverlayIcon(png(16, 16, 100));
        OverlayMarker marker = new OverlayMarker("shop", "claims", "Shop", "Buy stuff", 1, 64, -1, icon.hash(), 0xFFFF0000);
        OverlayMarker plain = new OverlayMarker("plain", "", "", "", 0, 0, 0, "", 0);

        List<byte[]> payloads = OverlayPayloadEncoder.fullSync(List.of(CATEGORY), List.of(RECT, POLYGON, CIRCLE), List.of(marker, plain), List.of(icon.hash()));

        assertEquals(1, payloads.size());
        assertEquals(List.of(
                new OverlayTestDecoder.Reset(),
                CATEGORY,
                RECT,
                POLYGON,
                CIRCLE,
                marker,
                plain,
                new OverlayTestDecoder.Manifest(List.of(icon.hash()))
        ), OverlayTestDecoder.decode(payloads.get(0)));
    }

    @Test
    void deltasRoundTrip() {
        assertEquals(List.of(CATEGORY), OverlayTestDecoder.decode(OverlayPayloadEncoder.categoryPut(CATEGORY)));
        assertEquals(List.of(RECT), OverlayTestDecoder.decode(OverlayPayloadEncoder.regionPut(RECT)));
        assertEquals(List.of(new OverlayTestDecoder.Remove(2, "a")), OverlayTestDecoder.decode(OverlayPayloadEncoder.categoryRemove("a")));
        assertEquals(List.of(new OverlayTestDecoder.Remove(4, "b")), OverlayTestDecoder.decode(OverlayPayloadEncoder.regionRemove("b")));
        assertEquals(List.of(new OverlayTestDecoder.Remove(6, "c")), OverlayTestDecoder.decode(OverlayPayloadEncoder.markerRemove("c")));
        assertThrows(IllegalArgumentException.class, () -> OverlayPayloadEncoder.markerRemove(""));
    }

    @Test
    void rawBytesMatchSpec() {
        byte[] payload = OverlayPayloadEncoder.categoryRemove("ab");

        assertArrayEquals(new byte[]{1, 1, 2, 2, 'a', 'b'}, payload);
    }

    @Test
    void largeSyncIsSplitBelowOneMebibyte() {
        String tooltip = "x".repeat(30000);
        List<OverlayRegion> regions = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            regions.add(new OverlayRegion("r" + i, "", "", tooltip, 0, 0, new OverlayRegion.Circle(0, 0, i), null));
        }

        List<byte[]> payloads = OverlayPayloadEncoder.fullSync(List.of(CATEGORY), regions, List.of(), List.of());

        assertTrue(payloads.size() > 1);
        for (byte[] payload : payloads) {
            assertTrue(payload.length < OverlayPayloadEncoder.MAX_PAYLOAD_BYTES);
        }
        List<Object> ops = OverlayTestDecoder.decodeAll(payloads);
        assertEquals(new OverlayTestDecoder.Reset(), ops.get(0));
        assertEquals(1, Collections.frequency(ops, new OverlayTestDecoder.Reset()));
        assertEquals(CATEGORY, ops.get(1));
        assertEquals(regions, ops.subList(2, 102));
        assertEquals(new OverlayTestDecoder.Manifest(List.of()), ops.get(ops.size() - 1));
    }

    @Test
    void iconDataIsChunkedAndReassembles() {
        byte[] bytes = png(64, 64, OverlayIcon.MAX_BYTES);
        OverlayIcon big = new OverlayIcon(bytes);
        OverlayIcon small = new OverlayIcon(png(1, 1, 30));

        List<Object> ops = OverlayTestDecoder.decodeAll(OverlayPayloadEncoder.iconData(List.of(big, small)));

        assertEquals(3, ops.size());
        ByteArrayOutputStream reassembled = new ByteArrayOutputStream();
        for (Object op : ops.subList(0, 2)) {
            OverlayTestDecoder.IconChunk chunk = assertInstanceOf(OverlayTestDecoder.IconChunk.class, op);
            assertEquals(big.hash(), chunk.hash());
            assertEquals(bytes.length, chunk.totalLength());
            assertEquals(reassembled.size(), chunk.offset());
            assertTrue(chunk.chunk().length <= OverlayPayloadEncoder.MAX_ICON_CHUNK_BYTES);
            reassembled.writeBytes(chunk.chunk());
        }
        assertArrayEquals(bytes, reassembled.toByteArray());
        OverlayTestDecoder.IconChunk smallChunk = assertInstanceOf(OverlayTestDecoder.IconChunk.class, ops.get(2));
        assertEquals(small.hash(), smallChunk.hash());
        assertEquals(0, smallChunk.offset());
        assertArrayEquals(small.png(), smallChunk.chunk());
        assertTrue(OverlayPayloadEncoder.iconData(List.of()).isEmpty());
    }

    @Test
    void iconHashIsLowercaseSha256() {
        OverlayIcon icon = new OverlayIcon(png(2, 2, 40));

        assertEquals(64, icon.hash().length());
        assertEquals(icon.hash().toLowerCase(), icon.hash());
        assertEquals(icon.hash(), new OverlayIcon(png(2, 2, 40)).hash());
    }

    @Test
    void modelsEnforceLimits() {
        assertThrows(IllegalArgumentException.class, () -> new OverlayCategory("", "n", 0, true, 0));
        assertThrows(IllegalArgumentException.class, () -> new OverlayCategory("x".repeat(129), "n", 0, true, 0));
        new OverlayCategory("x".repeat(128), "n", 0, true, 0);
        assertThrows(IllegalArgumentException.class, () -> new OverlayRegion.Polygon(List.of(new OverlayRegion.Point(0, 0), new OverlayRegion.Point(1, 1))));
        List<OverlayRegion.Point> tooMany = Collections.nCopies(4097, new OverlayRegion.Point(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new OverlayRegion.Polygon(tooMany));
        new OverlayRegion.Polygon(tooMany.subList(0, 4096));
        assertThrows(IllegalArgumentException.class, () -> new OverlayRegion.YRange(10, 0));
        assertThrows(IllegalArgumentException.class, () -> new OverlayRegion.Circle(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new OverlayMarker("m", "", "", "", 0, 0, 0, "ABC", 0));
        assertThrows(IllegalArgumentException.class, () -> new OverlayMarker("m", "", "x".repeat(32768), "", 0, 0, 0, "", 0));
    }

    @Test
    void iconsEnforceLimits() {
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon(png(65, 1, 100)));
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon(png(1, 65, 100)));
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon(png(0, 1, 100)));
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon(png(64, 64, OverlayIcon.MAX_BYTES + 1)));
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon("not a png at all, really".getBytes(StandardCharsets.UTF_8)));
        assertThrows(IllegalArgumentException.class, () -> new OverlayIcon(new byte[0]));
    }

    @Test
    void iconRequestDecodes() {
        String hash = "a".repeat(64);
        byte[] request = request(2, hash);

        assertEquals(List.of(hash, hash), OverlayIconRequestDecoder.decode(request));
    }

    @Test
    void iconRequestRejectsBadInput() {
        assertEquals(256, OverlayIconRequestDecoder.decode(request(256, "h")).size());
        assertThrows(IllegalArgumentException.class, () -> OverlayIconRequestDecoder.decode(request(257, "h")));
        assertThrows(IllegalArgumentException.class, () -> OverlayIconRequestDecoder.decode(new byte[]{2, 0}));
        assertThrows(IllegalArgumentException.class, () -> OverlayIconRequestDecoder.decode(new byte[]{1, 1, 5, 'a'}));
        assertThrows(IllegalArgumentException.class, () -> OverlayIconRequestDecoder.decode(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> OverlayIconRequestDecoder.decode(new byte[]{1, 0, 0}));
    }

    @Test
    void storeFiresDeltasAndBuildsPerWorldSync() {
        OverlayStore store = new OverlayStore();
        List<String> worlds = new ArrayList<>();
        List<Object> ops = new ArrayList<>();
        store.addListener((worldId, payload) -> {
            worlds.add(worldId);
            ops.addAll(OverlayTestDecoder.decode(payload));
        });
        OverlayIcon icon = new OverlayIcon(png(8, 8, 50));
        OverlayMarker marker = new OverlayMarker("m", "", "", "", 0, 0, 0, icon.hash(), 0);

        store.putCategory(CATEGORY);
        store.putRegion("minecraft:overworld", RECT);
        assertThrows(IllegalArgumentException.class, () -> store.putMarker("minecraft:overworld", marker));
        assertEquals(icon.hash(), store.putIcon(icon));
        store.putIcon(icon);
        store.putMarker("minecraft:overworld", marker);
        assertTrue(store.removeRegion("minecraft:overworld", "spawn"));
        assertFalse(store.removeRegion("minecraft:the_nether", "spawn"));
        store.putRegion("minecraft:the_nether", CIRCLE);

        assertEquals(List.of(CATEGORY, RECT, new OverlayTestDecoder.Manifest(List.of(icon.hash())), marker,
                new OverlayTestDecoder.Remove(4, "spawn"), CIRCLE), ops);
        assertNull(worlds.get(0));
        assertEquals("minecraft:overworld", worlds.get(1));
        assertEquals(List.of(new OverlayTestDecoder.Reset(), CATEGORY, marker, new OverlayTestDecoder.Manifest(List.of(icon.hash()))),
                OverlayTestDecoder.decodeAll(store.createFullSync("minecraft:overworld")));
        assertEquals(List.of(new OverlayTestDecoder.Reset(), CATEGORY, new OverlayTestDecoder.Manifest(List.of(icon.hash()))),
                OverlayTestDecoder.decodeAll(store.createFullSync("minecraft:the_end")));
        assertEquals(List.of(icon), store.getIcons(List.of("0".repeat(64), icon.hash(), icon.hash())));
    }

    static byte[] png(int width, int height, int size) {
        ByteBuffer buffer = ByteBuffer.allocate(size);
        buffer.put(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        buffer.putInt(13);
        buffer.put(new byte[]{'I', 'H', 'D', 'R'});
        buffer.putInt(width);
        buffer.putInt(height);
        while (buffer.hasRemaining()) {
            buffer.put((byte) buffer.position());
        }
        return buffer.array();
    }

    private static byte[] request(int count, String hash) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(1);
        int value = count;
        while ((value & -128) != 0) {
            out.write(value & 127 | 128);
            value >>>= 7;
        }
        out.write(value);
        for (int i = 0; i < count; i++) {
            out.write(hash.length());
            out.writeBytes(hash.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }
}
