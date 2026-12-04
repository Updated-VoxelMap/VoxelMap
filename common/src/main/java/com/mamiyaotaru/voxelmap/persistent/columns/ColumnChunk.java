package com.mamiyaotaru.voxelmap.persistent.columns;

import java.util.ArrayList;
import java.util.List;

public final class ColumnChunk {
    public static final int NONE = Integer.MIN_VALUE;

    private final byte[] payload;
    private final int minY;
    private final int height;
    private final int offsetWidth;
    private final int tableStart;
    private final int dataStart;

    public ColumnChunk(byte[] payload) {
        this.payload = payload;
        VarInt.Reader reader = new VarInt.Reader(payload, 0);
        this.minY = reader.readSigned();
        this.height = reader.read();
        this.offsetWidth = reader.readByte();
        if (this.offsetWidth != 2 && this.offsetWidth != 4) {
            throw new IllegalArgumentException("Bad column offset width " + this.offsetWidth);
        }
        this.tableStart = reader.pos();
        this.dataStart = this.tableStart + 256 * this.offsetWidth;
        if (this.dataStart > payload.length) {
            throw new IllegalArgumentException("Truncated column chunk");
        }
    }

    byte[] payload() {
        return this.payload;
    }

    public int minY() {
        return this.minY;
    }

    public int maxY() {
        return this.minY + this.height - 1;
    }

    public int sizeInBytes() {
        return this.payload.length;
    }

    public List<ColumnRun> runs(int localX, int localZ) {
        VarInt.Reader reader = this.column(localX, localZ);
        int count = reader.read();
        List<ColumnRun> runs = new ArrayList<>(count);
        int top = this.maxY();
        for (int i = 0; i < count; i++) {
            int paletteIndex = reader.read();
            int length = reader.read();
            int light = reader.readByte();
            runs.add(new ColumnRun(paletteIndex, top, length, light));
            top -= length;
        }
        return runs;
    }

    public int stateAt(int localX, int y, int localZ) {
        if (y < this.minY || y > this.maxY()) {
            return 0;
        }
        VarInt.Reader reader = this.column(localX, localZ);
        int count = reader.read();
        int top = this.maxY();
        for (int i = 0; i < count; i++) {
            int paletteIndex = reader.read();
            int length = reader.read();
            reader.skip(1);
            if (y > top - length) {
                return paletteIndex;
            }
            top -= length;
        }
        return 0;
    }

    public int topNonAir(int localX, int localZ) {
        return this.firstSolidAtOrBelow(localX, this.maxY(), localZ);
    }

    public int firstSolidAtOrBelow(int localX, int y, int localZ) {
        VarInt.Reader reader = this.column(localX, localZ);
        int count = reader.read();
        int top = this.maxY();
        for (int i = 0; i < count; i++) {
            int paletteIndex = reader.read();
            int length = reader.read();
            reader.skip(1);
            int bottom = top - length + 1;
            if (paletteIndex != 0 && bottom <= y) {
                return Math.min(top, y);
            }
            top = bottom - 1;
        }
        return NONE;
    }

    private VarInt.Reader column(int localX, int localZ) {
        int entry = this.tableStart + ((localZ & 15) * 16 + (localX & 15)) * this.offsetWidth;
        int offset = 0;
        for (int i = 0; i < this.offsetWidth; i++) {
            offset = (offset << 8) | (this.payload[entry + i] & 0xFF);
        }
        return new VarInt.Reader(this.payload, this.dataStart + offset);
    }
}
