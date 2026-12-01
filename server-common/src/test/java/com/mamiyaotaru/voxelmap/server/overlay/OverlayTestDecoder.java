package com.mamiyaotaru.voxelmap.server.overlay;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class OverlayTestDecoder {
    record Reset() {
    }

    record Remove(int opCode, String id) {
    }

    record PlayerPut(String id, String name, int x, int y, int z, int ttlMillis) {
    }

    record PlayerRemove(String id) {
    }

    record Manifest(List<String> hashes) {
    }

    record IconChunk(String hash, int totalLength, int offset, byte[] chunk) {
    }

    private OverlayTestDecoder() {
    }

    static List<Object> decode(byte[] payload) {
        ByteBuffer buffer = ByteBuffer.wrap(payload);
        if (buffer.get() != 1) {
            throw new IllegalArgumentException("Bad protocol version");
        }

        int count = readVarInt(buffer);
        List<Object> ops = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ops.add(readOp(buffer));
        }
        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException("Trailing bytes");
        }
        return ops;
    }

    static List<Object> decodeAll(List<byte[]> payloads) {
        List<Object> ops = new ArrayList<>();
        for (byte[] payload : payloads) {
            ops.addAll(decode(payload));
        }
        return ops;
    }

    private static Object readOp(ByteBuffer buffer) {
        int opCode = readVarInt(buffer);
        return switch (opCode) {
            case 0 -> new Reset();
            case 1 -> new OverlayCategory(readString(buffer), readString(buffer), buffer.getInt(), buffer.get() != 0, readVarInt(buffer));
            case 2, 4, 6 -> new Remove(opCode, readString(buffer));
            case 3 -> readRegion(buffer);
            case 5 -> new OverlayMarker(readString(buffer), readString(buffer), readString(buffer), readString(buffer),
                    buffer.getInt(), buffer.getInt(), buffer.getInt(), readString(buffer), buffer.getInt());
            case 7 -> {
                int count = readVarInt(buffer);
                List<String> hashes = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    hashes.add(readString(buffer));
                }
                yield new Manifest(hashes);
            }
            case 8 -> {
                String hash = readString(buffer);
                int total = readVarInt(buffer);
                int offset = readVarInt(buffer);
                byte[] chunk = new byte[readVarInt(buffer)];
                buffer.get(chunk);
                yield new IconChunk(hash, total, offset, chunk);
            }
            case 9 -> new PlayerPut(readString(buffer), readString(buffer), buffer.getInt(), buffer.getInt(), buffer.getInt(), readVarInt(buffer));
            case 10 -> new PlayerRemove(readString(buffer));
            default -> throw new IllegalArgumentException("Unknown op " + opCode);
        };
    }

    private static OverlayRegion readRegion(ByteBuffer buffer) {
        String id = readString(buffer);
        String categoryId = readString(buffer);
        String label = readString(buffer);
        String tooltip = readString(buffer);
        int fill = buffer.getInt();
        int stroke = buffer.getInt();
        OverlayRegion.Shape shape = switch (buffer.get()) {
            case 0 -> new OverlayRegion.Rectangle(buffer.getInt(), buffer.getInt(), buffer.getInt(), buffer.getInt());
            case 1 -> {
                int count = readVarInt(buffer);
                List<OverlayRegion.Point> points = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    points.add(new OverlayRegion.Point(buffer.getInt(), buffer.getInt()));
                }
                yield new OverlayRegion.Polygon(points);
            }
            case 2 -> new OverlayRegion.Circle(buffer.getInt(), buffer.getInt(), buffer.getInt());
            default -> throw new IllegalArgumentException("Unknown shape");
        };
        OverlayRegion.YRange yRange = buffer.get() != 0 ? new OverlayRegion.YRange(buffer.getInt(), buffer.getInt()) : null;
        return new OverlayRegion(id, categoryId, label, tooltip, fill, stroke, shape, yRange);
    }

    private static String readString(ByteBuffer buffer) {
        byte[] utf8 = new byte[readVarInt(buffer)];
        buffer.get(utf8);
        return new String(utf8, StandardCharsets.UTF_8);
    }

    private static int readVarInt(ByteBuffer buffer) {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte b = buffer.get();
            value |= (b & 127) << shift;
            if ((b & 128) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("VarInt too big");
    }
}
