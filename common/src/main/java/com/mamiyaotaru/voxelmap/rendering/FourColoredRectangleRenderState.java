package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Matrix4f;

public record FourColoredRectangleRenderState(
        RenderPipeline pipeline,
        Matrix4f pose,
        float x0,
        float y0,
        float x1,
        float y1,
        int color00,
        int color10,
        int color01,
        int color11) implements GuiElementRenderState {

    @Override
    public ResourceLocation texture() {
        return null;
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        vertexConsumer.vertex(this.pose(), this.x0(), this.y0(), 0.0F).color(this.color00()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x0(), this.y1(), 0.0F).color(this.color01()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y1(), 0.0F).color(this.color11()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y0(), 0.0F).color(this.color10()).endVertex();
    }
}
