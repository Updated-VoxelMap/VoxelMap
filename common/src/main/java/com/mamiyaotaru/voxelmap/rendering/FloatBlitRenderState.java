package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;

@Desugar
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
        vertexConsumer.vertex(this.pose(), this.x0(), this.y0(), 0.0F).color(ARGB.red(this.color()), ARGB.green(this.color()), ARGB.blue(this.color()), ARGB.alpha(this.color())).uv(this.u0(), this.v0()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x0(), this.y1(), 0.0F).color(ARGB.red(this.color2()), ARGB.green(this.color2()), ARGB.blue(this.color2()), ARGB.alpha(this.color2())).uv(this.u0(), this.v1()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y1(), 0.0F).color(ARGB.red(this.color2()), ARGB.green(this.color2()), ARGB.blue(this.color2()), ARGB.alpha(this.color2())).uv(this.u1(), this.v1()).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y0(), 0.0F).color(ARGB.red(this.color()), ARGB.green(this.color()), ARGB.blue(this.color()), ARGB.alpha(this.color())).uv(this.u1(), this.v0()).endVertex();
    }
}
