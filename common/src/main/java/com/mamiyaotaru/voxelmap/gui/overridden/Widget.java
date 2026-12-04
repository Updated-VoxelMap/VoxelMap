package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;

public interface Widget {
    void render(PoseStack pose, int mouseX, int mouseY, float delta);
}
