package com.mamiyaotaru.voxelmap.legacy;

import java.util.Iterator;

public enum EnumFacing {
    DOWN(1, 0, -1, 0),
    UP(0, 0, 1, 0),
    NORTH(3, 0, 0, -1),
    SOUTH(2, 0, 0, 1),
    WEST(5, -1, 0, 0),
    EAST(4, 1, 0, 0);

    private final int opposite;
    private final Vec3i directionVec;

    EnumFacing(int opposite, int x, int y, int z) {
        this.opposite = opposite;
        this.directionVec = new Vec3i(x, y, z);
    }

    public int getIndex() {
        return this.ordinal();
    }

    public EnumFacing getOpposite() {
        return values()[this.opposite];
    }

    public int getFrontOffsetX() {
        return this.directionVec.getX();
    }

    public int getFrontOffsetY() {
        return this.directionVec.getY();
    }

    public int getFrontOffsetZ() {
        return this.directionVec.getZ();
    }

    public Vec3i getDirectionVec() {
        return this.directionVec;
    }

    public static EnumFacing getFront(int index) {
        return values()[Math.abs(index % 6)];
    }

    public enum Plane implements Iterable<EnumFacing> {
        HORIZONTAL;

        public EnumFacing[] facings() {
            return new EnumFacing[]{NORTH, EAST, SOUTH, WEST};
        }

        @Override
        public Iterator<EnumFacing> iterator() {
            return java.util.Arrays.asList(this.facings()).iterator();
        }
    }
}
