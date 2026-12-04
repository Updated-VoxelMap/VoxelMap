package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.legacy.DimensionType;

public final class DimensionScale {
    private DimensionScale() {
    }

    public static double of(DimensionType type) {
        double vanilla = type == DimensionType.NETHER ? 8.0 : 1.0;
        if (vanilla == 1.0) {
            return vanilla;
        }
        double override = VoxelConstants.getVoxelMapInstance().getMapOptions().netherScaleOverride();
        return override > 0.0 ? override : vanilla;
    }
}
