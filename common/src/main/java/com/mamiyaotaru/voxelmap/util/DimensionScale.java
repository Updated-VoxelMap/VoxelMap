package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.world.level.dimension.DimensionType;

public final class DimensionScale {
    private DimensionScale() {
    }

    public static double of(DimensionType type) {
        double vanilla = type.coordinateScale();
        if (vanilla == 1.0) {
            return vanilla;
        }
        double override = VoxelConstants.getVoxelMapInstance().getMapOptions().netherScaleOverride();
        return override > 0.0 ? override : vanilla;
    }
}
