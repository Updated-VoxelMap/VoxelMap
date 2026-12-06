package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;

@Desugar
public record QuadRenderState(
        Matrix4f pose,
        float[] points,
        int count,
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
        float[] p = this.points;
        for (int i = 0; i + 7 < this.count; i += 8) {
            float cross = (p[i + 2] - p[i]) * (p[i + 5] - p[i + 1]) - (p[i + 3] - p[i + 1]) * (p[i + 4] - p[i]);
            int a = cross > 0.0F ? 6 : 2;
            int c = cross > 0.0F ? 2 : 6;
            vertexConsumer.vertex(this.pose, p[i], p[i + 1], 0.0F).color(ARGB.red(this.color), ARGB.green(this.color), ARGB.blue(this.color), ARGB.alpha(this.color)).endVertex();
            vertexConsumer.vertex(this.pose, p[i + a], p[i + a + 1], 0.0F).color(ARGB.red(this.color), ARGB.green(this.color), ARGB.blue(this.color), ARGB.alpha(this.color)).endVertex();
            vertexConsumer.vertex(this.pose, p[i + 4], p[i + 5], 0.0F).color(ARGB.red(this.color), ARGB.green(this.color), ARGB.blue(this.color), ARGB.alpha(this.color)).endVertex();
            vertexConsumer.vertex(this.pose, p[i + c], p[i + c + 1], 0.0F).color(ARGB.red(this.color), ARGB.green(this.color), ARGB.blue(this.color), ARGB.alpha(this.color)).endVertex();
        }
    }
}
