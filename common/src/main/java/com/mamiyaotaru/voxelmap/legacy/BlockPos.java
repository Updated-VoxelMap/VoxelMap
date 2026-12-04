package com.mamiyaotaru.voxelmap.legacy;

public class BlockPos extends Vec3i {
    public BlockPos(int x, int y, int z) {
        super(x, y, z);
    }

    public BlockPos(double x, double y, double z) {
        super((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    public BlockPos add(int x, int y, int z) {
        return new BlockPos(this.getX() + x, this.getY() + y, this.getZ() + z);
    }

    public BlockPos offset(EnumFacing facing) {
        return this.add(facing.getFrontOffsetX(), facing.getFrontOffsetY(), facing.getFrontOffsetZ());
    }

    public BlockPos up() {
        return this.add(0, 1, 0);
    }

    public BlockPos down() {
        return this.add(0, -1, 0);
    }
}
