package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;

public interface GuiElementRenderState {
    RenderPipeline pipeline();

    ResourceLocation texture();

    void buildVertices(VertexConsumer vertexConsumer);
}
