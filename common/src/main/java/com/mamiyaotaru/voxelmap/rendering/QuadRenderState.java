package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Matrix4f;

public record QuadRenderState(
        Matrix4f pose,
        float x0, float y0,
        float x1, float y1,
        float x2, float y2,
        float x3, float y3,
        int color) implements GuiElementRenderState {

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public ResourceLocation texture() {
        return null;
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float cross = (this.x1 - this.x0) * (this.y2 - this.y0) - (this.y1 - this.y0) * (this.x2 - this.x0);
        if (cross > 0.0F) {
            vertexConsumer.vertex(this.pose, this.x0, this.y0, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x3, this.y3, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x2, this.y2, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x1, this.y1, 0.0F).color(this.color).endVertex();
        } else {
            vertexConsumer.vertex(this.pose, this.x0, this.y0, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x1, this.y1, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x2, this.y2, 0.0F).color(this.color).endVertex();
            vertexConsumer.vertex(this.pose, this.x3, this.y3, 0.0F).color(this.color).endVertex();
        }
    }
}
