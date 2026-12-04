package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import net.minecraft.util.ResourceLocation;

public interface GuiElementRenderState {
    RenderPipeline pipeline();

    ResourceLocation texture();

    void buildVertices(VertexConsumer vertexConsumer);
}
