package com.mamiyaotaru.voxelmap.persistent.columns;

import java.io.ByteArrayOutputStream;

public final class VarInt {
    private VarInt() {
    }

    public static void write(ByteArrayOutputStream out, int value) {
        while ((value & ~0x7F) != 0) {
            out.write((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }

    static int write(byte[] out, int pos, int value) {
        while ((value & ~0x7F) != 0) {
            out[pos++] = (byte) ((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out[pos++] = (byte) value;
        return pos;
    }

    public static void writeSigned(ByteArrayOutputStream out, int value) {
        write(out, (value << 1) ^ (value >> 31));
    }

    public static final class Reader {
        private final byte[] data;
        private int pos;

        public Reader(byte[] data, int pos) {
            this.data = data;
            this.pos = pos;
        }

        public int pos() {
            return this.pos;
        }

        public void skip(int count) {
            this.pos += count;
        }

        public int readByte() {
            return this.data[this.pos++] & 0xFF;
        }

        public int read() {
            int value = 0;
            for (int shift = 0; shift < 35; shift += 7) {
                int b = this.data[this.pos++];
                value |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    return value;
                }
            }
            throw new IllegalArgumentException("VarInt too long");
        }

        public int readSigned() {
            int raw = this.read();
            return (raw >>> 1) ^ -(raw & 1);
        }
    }
}
