package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Matrix4f;

public record FloatBlitRenderState(
        RenderPipeline pipeline,
        ResourceLocation texture,
        Matrix4f pose,
        float x0,
        float y0,
        float x1,
        float y1,
        float u0,
        float u1,
        float v0,
        float v1,
        int color,
        int color2) implements GuiElementRenderState {

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        vertexConsumer.vertex(this.pose(), this.x0(), this.y0(), 0.0F).color(this.color()).uv(this.u0(), this.v0()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x0(), this.y1(), 0.0F).color(this.color2()).uv(this.u0(), this.v1()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y1(), 0.0F).color(this.color2()).uv(this.u1(), this.v1()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y0(), 0.0F).color(this.color()).uv(this.u1(), this.v0()).endVertex();
    }
}
