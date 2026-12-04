package com.mamiyaotaru.voxelmap.entityrender;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;

public interface ModelPartAccess {
    List<ModelPart> voxelmap$children();

    float[] voxelmap$initialPosition();

    static Stream<ModelPart> allParts(ModelPart part) {
        return Stream.concat(Stream.of(part), ((ModelPartAccess) part).voxelmap$children().stream().flatMap(ModelPartAccess::allParts));
    }

    static void resetPose(ModelPart part) {
        float[] position = ((ModelPartAccess) part).voxelmap$initialPosition();
        if (position != null) {
            part.setPos(position[0], position[1], position[2]);
        }
    }
}
