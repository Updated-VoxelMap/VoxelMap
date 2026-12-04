package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import org.joml.Quaternionf;

public class GuiPoseStack extends PoseStack {
    public static GuiPoseStack of(PoseStack pose) {
        if (pose instanceof GuiPoseStack guiPose) {
            return guiPose;
        }
        GuiPoseStack copy = new GuiPoseStack();
        JomlMath.load(copy.last().pose(), pose.last().pose());
        copy.last().normal().load(pose.last().normal());
        return copy;
    }

    public void setIdentity() {
        last().pose().setIdentity();
        last().normal().setIdentity();
    }

    public void mulPoseMatrix(com.mamiyaotaru.voxelmap.legacy.Matrix4f matrix) {
        last().pose().multiply(matrix);
    }

    public void mulPose(Quaternionf rotation) {
        mulPose(JomlMath.toMojang(rotation));
    }

    public void mulPoseMatrix(org.joml.Matrix4f matrix) {
        mulPoseMatrix(JomlMath.toMojang(matrix));
    }
}
