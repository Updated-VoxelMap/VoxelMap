package com.mamiyaotaru.voxelmap.persistent.columns;

public record ColumnRun(int paletteIndex, int topY, int length, int light) {
    public int bottomY() {
        return this.topY - this.length + 1;
    }

    public int skyLight() {
        return (this.light >> 4) & 0xF;
    }

    public int blockLight() {
        return this.light & 0xF;
    }
}
