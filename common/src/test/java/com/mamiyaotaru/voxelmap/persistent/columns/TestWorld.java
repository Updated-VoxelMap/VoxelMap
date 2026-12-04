package com.mamiyaotaru.voxelmap.persistent.columns;

import java.util.Set;

final class TestWorld implements ColumnSource {
    interface Blocks {
        int at(int x, int y, int z);
    }

    interface Light {
        int at(int x, int y, int z);
    }

    private final int minY;
    private final int maxY;
    private final int originX;
    private final int originZ;
    private final Blocks blocks;
    private final Light light;
    private final Set<Integer> opaque;
    private final boolean neighbours;

    TestWorld(int minY, int maxY, int originX, int originZ, Blocks blocks, Light light, Set<Integer> opaque, boolean neighbours) {
        this.minY = minY;
        this.maxY = maxY;
        this.originX = originX;
        this.originZ = originZ;
        this.blocks = blocks;
        this.light = light;
        this.opaque = opaque;
        this.neighbours = neighbours;
    }

    @Override
    public int minY() {
        return this.minY;
    }

    @Override
    public int maxY() {
        return this.maxY;
    }

    @Override
    public int stateId(int localX, int y, int localZ) {
        boolean inside = localX >= 0 && localX < 16 && localZ >= 0 && localZ < 16;
        if (!inside && !this.neighbours) {
            return MISSING;
        }
        return this.blocks.at(this.originX + localX, y, this.originZ + localZ);
    }

    @Override
    public boolean isOpaqueFull(int stateId) {
        return this.opaque.contains(stateId);
    }

    @Override
    public int light(int localX, int y, int localZ) {
        return this.light.at(this.originX + localX, y, this.originZ + localZ);
    }
}
