package com.mamiyaotaru.voxelmap.entityrender;

import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

public interface ModelPartAccess {
    Map<String, ModelPart> voxelmap$children();

    PartPose voxelmap$initialPose();

    static boolean hasChild(ModelPart part, String name) {
        return ((ModelPartAccess) (Object) part).voxelmap$children().containsKey(name);
    }

    static void resetPose(ModelPart part) {
        PartPose pose = ((ModelPartAccess) (Object) part).voxelmap$initialPose();
        if (pose != null) {
            part.loadPose(pose);
        }
    }
}
