package com.mamiyaotaru.voxelmap.server.overlay;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class OverlayIconRequestDecoder {
    public static final int MAX_HASHES = 256;

    private OverlayIconRequestDecoder() {
    }

    public static List<String> decode(byte[] payload) {
        try {
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            int version = buffer.get();
            if (version != OverlayPayloadEncoder.PROTOCOL_VERSION) {
                throw new IllegalArgumentException("Unsupported icon request version " + version);
            }

            int count = readVarInt(buffer);
            if (count < 0 || count > MAX_HASHES) {
                throw new IllegalArgumentException("Icon request count " + count + " is out of range");
            }

            List<String> hashes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                hashes.add(readString(buffer));
            }
            if (buffer.hasRemaining()) {
                throw new IllegalArgumentException("Icon request has trailing bytes");
            }
            return hashes;
        } catch (BufferUnderflowException e) {
            throw new IllegalArgumentException("Icon request is truncated", e);
        }
    }

    private static String readString(ByteBuffer buffer) {
        int length = readVarInt(buffer);
        if (length < 0 || length > OverlayChecks.MAX_STRING_LENGTH * 3 || length > buffer.remaining()) {
            throw new IllegalArgumentException("Invalid string length " + length);
        }

        byte[] utf8 = new byte[length];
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
        throw new IllegalArgumentException("VarInt is too big");
    }
}
