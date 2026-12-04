package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.common.io.BaseEncoding;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class OverlayIcon {
    public static final int MAX_BYTES = 32768;
    public static final int MAX_DIMENSION = 64;
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] IHDR = {'I', 'H', 'D', 'R'};

    private final byte[] png;
    private final String hash;

    public OverlayIcon(byte[] png) {
        if (png == null || png.length > MAX_BYTES) {
            throw new IllegalArgumentException("Icon PNG must be at most " + MAX_BYTES + " bytes");
        }
        if (png.length < 24
                || !ByteBuffer.wrap(png, 0, 8).equals(ByteBuffer.wrap(PNG_SIGNATURE, 0, 8))
                || !ByteBuffer.wrap(png, 12, 4).equals(ByteBuffer.wrap(IHDR, 0, 4))) {
            throw new IllegalArgumentException("Icon is not a PNG");
        }

        ByteBuffer buffer = ByteBuffer.wrap(png);
        int width = buffer.getInt(16);
        int height = buffer.getInt(20);
        if (width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IllegalArgumentException("Icon must be at most " + MAX_DIMENSION + "x" + MAX_DIMENSION + " pixels, got " + width + "x" + height);
        }

        this.png = png.clone();
        this.hash = sha256Hex(this.png);
    }

    public String hash() {
        return hash;
    }

    public byte[] png() {
        return png.clone();
    }

    public int size() {
        return png.length;
    }

    byte[] pngUnsafe() {
        return png;
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return BaseEncoding.base16().lowerCase().encode(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
