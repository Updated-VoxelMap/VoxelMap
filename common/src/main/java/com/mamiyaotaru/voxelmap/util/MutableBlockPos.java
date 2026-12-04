package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.legacy.BlockPos;

public class MutableBlockPos extends BlockPos {
    public int x;
    public int y;
    public int z;

    public MutableBlockPos(int x, int y, int z) {
        super(0, 0, 0);
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public com.mamiyaotaru.voxelmap.util.MutableBlockPos withXYZ(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public com.mamiyaotaru.voxelmap.util.MutableBlockPos set(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public BlockPos getImmutable() {
        return new BlockPos(this.x, this.y, this.z);
    }

    public void setXYZ(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public int getX() {
        return this.x;
    }

    @Override
    public int getY() {
        return this.y;
    }

    @Override
    public int getZ() {
        return this.z;
    }
}
