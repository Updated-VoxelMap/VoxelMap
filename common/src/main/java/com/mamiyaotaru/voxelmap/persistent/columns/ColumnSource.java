package com.mamiyaotaru.voxelmap.persistent.columns;

public interface ColumnSource {
    int MISSING = -1;

    int minY();

    int maxY();

    int stateId(int localX, int y, int localZ);

    boolean isOpaqueFull(int stateId);

    int light(int localX, int y, int localZ);
}
