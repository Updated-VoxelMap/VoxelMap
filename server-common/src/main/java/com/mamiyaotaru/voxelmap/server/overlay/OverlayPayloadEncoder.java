package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.common.collect.ImmutableList;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class OverlayPayloadEncoder {
    public static final int PROTOCOL_VERSION = 1;
    public static final int MAX_PAYLOAD_BYTES = 32000;
    public static final int MAX_ICON_CHUNK_BYTES = 30000;
    private static final int HEADER_RESERVE = 1 + 5;

    static final int RESET = 0;
    static final int CATEGORY_PUT = 1;
    static final int CATEGORY_REMOVE = 2;
    static final int REGION_PUT = 3;
    static final int REGION_REMOVE = 4;
    static final int MARKER_PUT = 5;
    static final int MARKER_REMOVE = 6;
    static final int ICON_MANIFEST = 7;
    static final int ICON_DATA = 8;
    static final int PLAYER_PUT = 9;
    static final int PLAYER_REMOVE = 10;

    private OverlayPayloadEncoder() {
    }

    public static List<byte[]> fullSync(Collection<OverlayCategory> categories, Collection<OverlayRegion> regions, Collection<OverlayMarker> markers, Collection<String> iconHashes) {
        List<byte[]> ops = new ArrayList<>();
        ops.add(new OpWriter(RESET).toByteArray());
        for (OverlayCategory category : categories) {
            ops.add(categoryPutOp(category));
        }
        for (OverlayRegion region : regions) {
            ops.add(regionPutOp(region));
        }
        for (OverlayMarker marker : markers) {
            ops.add(markerPutOp(marker));
        }
        ops.add(iconManifestOp(iconHashes));
        return pack(ops);
    }

    public static byte[] categoryPut(OverlayCategory category) {
        return single(categoryPutOp(category));
    }

    public static byte[] categoryRemove(String id) {
        return single(removeOp(CATEGORY_REMOVE, id));
    }

    public static byte[] regionPut(OverlayRegion region) {
        return single(regionPutOp(region));
    }

    public static byte[] regionRemove(String id) {
        return single(removeOp(REGION_REMOVE, id));
    }

    public static byte[] markerPut(OverlayMarker marker) {
        return single(markerPutOp(marker));
    }

    public static byte[] markerRemove(String id) {
        return single(removeOp(MARKER_REMOVE, id));
    }

    public static byte[] iconManifest(Collection<String> iconHashes) {
        return single(iconManifestOp(iconHashes));
    }

    public static List<byte[]> iconData(Collection<OverlayIcon> icons) {
        List<byte[]> ops = new ArrayList<>();
        for (OverlayIcon icon : icons) {
            byte[] png = icon.pngUnsafe();
            for (int offset = 0; offset < png.length; offset += MAX_ICON_CHUNK_BYTES) {
                int length = Math.min(MAX_ICON_CHUNK_BYTES, png.length - offset);
                OpWriter op = new OpWriter(ICON_DATA);
                op.writeString(icon.hash());
                op.writeVarInt(png.length);
                op.writeVarInt(offset);
                op.writeVarInt(length);
                op.out.write(png, offset, length);
                ops.add(op.toByteArray());
            }
        }
        return pack(ops);
    }

    public static List<byte[]> livePlayers(Collection<LivePlayerTracker.Position> puts, Collection<UUID> removes, int ttlMillis) {
        List<byte[]> ops = new ArrayList<>();
        for (UUID id : removes) {
            OpWriter op = new OpWriter(PLAYER_REMOVE);
            op.writeString(id.toString());
            ops.add(op.toByteArray());
        }
        for (LivePlayerTracker.Position position : puts) {
            OpWriter op = new OpWriter(PLAYER_PUT);
            op.writeString(position.id().toString());
            op.writeString(position.name());
            op.writeInt(position.x());
            op.writeInt(position.y());
            op.writeInt(position.z());
            op.writeVarInt(ttlMillis);
            ops.add(op.toByteArray());
        }
        return pack(ops);
    }

    private static byte[] categoryPutOp(OverlayCategory category) {
        OpWriter op = new OpWriter(CATEGORY_PUT);
        op.writeString(category.id());
        op.writeString(category.name());
        op.writeInt(category.colorArgb());
        op.writeBoolean(category.defaultVisible());
        op.writeVarInt(category.sortOrder());
        return op.toByteArray();
    }

    private static byte[] regionPutOp(OverlayRegion region) {
        OpWriter op = new OpWriter(REGION_PUT);
        op.writeString(region.id());
        op.writeString(region.categoryId());
        op.writeString(region.label());
        op.writeString(region.tooltip());
        op.writeInt(region.fillArgb());
        op.writeInt(region.strokeArgb());
        OverlayRegion.Shape shape = region.shape();
        if (shape instanceof OverlayRegion.Rectangle rectangle) {
            op.out.write(0);
            op.writeInt(rectangle.x1());
            op.writeInt(rectangle.z1());
            op.writeInt(rectangle.x2());
            op.writeInt(rectangle.z2());
        } else if (shape instanceof OverlayRegion.Polygon polygon) {
            op.out.write(1);
            op.writeVarInt(polygon.points().size());
            for (OverlayRegion.Point point : polygon.points()) {
                op.writeInt(point.x());
                op.writeInt(point.z());
            }
        } else if (shape instanceof OverlayRegion.Circle circle) {
            op.out.write(2);
            op.writeInt(circle.centerX());
            op.writeInt(circle.centerZ());
            op.writeInt(circle.radius());
        }
        OverlayRegion.YRange yRange = region.yRange();
        op.writeBoolean(yRange != null);
        if (yRange != null) {
            op.writeInt(yRange.minY());
            op.writeInt(yRange.maxY());
        }
        return op.toByteArray();
    }

    private static byte[] markerPutOp(OverlayMarker marker) {
        OpWriter op = new OpWriter(MARKER_PUT);
        op.writeString(marker.id());
        op.writeString(marker.categoryId());
        op.writeString(marker.label());
        op.writeString(marker.tooltip());
        op.writeInt(marker.x());
        op.writeInt(marker.y());
        op.writeInt(marker.z());
        op.writeString(marker.iconHash());
        op.writeInt(marker.colorArgb());
        return op.toByteArray();
    }

    private static byte[] removeOp(int opCode, String id) {
        OverlayChecks.requireId(id, "id");
        OpWriter op = new OpWriter(opCode);
        op.writeString(id);
        return op.toByteArray();
    }

    private static byte[] iconManifestOp(Collection<String> iconHashes) {
        OpWriter op = new OpWriter(ICON_MANIFEST);
        op.writeVarInt(iconHashes.size());
        for (String hash : iconHashes) {
            op.writeString(OverlayChecks.requireIconHash(hash, false));
        }
        return op.toByteArray();
    }

    private static byte[] single(byte[] op) {
        return pack(ImmutableList.of(op)).get(0);
    }

    static List<byte[]> pack(List<byte[]> ops) {
        List<byte[]> payloads = new ArrayList<>();
        List<byte[]> current = new ArrayList<>();
        int currentSize = 0;
        for (byte[] op : ops) {
            if (HEADER_RESERVE + op.length >= MAX_PAYLOAD_BYTES) {
                throw new IllegalArgumentException("Overlay op of " + op.length + " bytes does not fit into one payload");
            }
            if (!current.isEmpty() && HEADER_RESERVE + currentSize + op.length >= MAX_PAYLOAD_BYTES) {
                payloads.add(payload(current, currentSize));
                current = new ArrayList<>();
                currentSize = 0;
            }
            current.add(op);
            currentSize += op.length;
        }
        if (!current.isEmpty()) {
            payloads.add(payload(current, currentSize));
        }
        return payloads;
    }

    private static byte[] payload(List<byte[]> ops, int opsSize) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(HEADER_RESERVE + opsSize);
        out.write(PROTOCOL_VERSION);
        writeVarInt(out, ops.size());
        for (byte[] op : ops) {
            out.write(op, 0, op.length);
        }
        return out.toByteArray();
    }

    private static void writeVarInt(ByteArrayOutputStream out, int value) {
        while ((value & -128) != 0) {
            out.write(value & 127 | 128);
            value >>>= 7;
        }

        out.write(value);
    }

    private static final class OpWriter {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        private OpWriter(int opCode) {
            writeVarInt(opCode);
        }

        private void writeVarInt(int value) {
            OverlayPayloadEncoder.writeVarInt(out, value);
        }

        private void writeInt(int value) {
            out.write(value >>> 24);
            out.write(value >>> 16);
            out.write(value >>> 8);
            out.write(value);
        }

        private void writeBoolean(boolean value) {
            out.write(value ? 1 : 0);
        }

        private void writeString(String value) {
            byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
            writeVarInt(utf8.length);
            out.write(utf8, 0, utf8.length);
        }

        private byte[] toByteArray() {
            return out.toByteArray();
        }
    }
}
