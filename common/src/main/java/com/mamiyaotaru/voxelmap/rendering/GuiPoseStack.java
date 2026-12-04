package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

public class GuiPoseStack extends PoseStack {
    public static GuiPoseStack of(PoseStack pose) {
        if (pose instanceof GuiPoseStack guiPose) {
            return guiPose;
        }
        GuiPoseStack copy = new GuiPoseStack();
        copy.last().pose().load(pose.last().pose());
        copy.last().normal().load(pose.last().normal());
        return copy;
    }

    public void mulPose(Quaternionf rotation) {
        mulPose(JomlMath.toMojang(rotation));
    }

    public void mulPoseMatrix(org.joml.Matrix4f matrix) {
        mulPoseMatrix(JomlMath.toMojang(matrix));
    }
}
