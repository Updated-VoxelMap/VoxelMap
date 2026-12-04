package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;

@Desugar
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
        vertexConsumer.vertex(this.pose(), this.x0(), this.y0(), 0.0F).color(ARGB.red(this.color00()), ARGB.green(this.color00()), ARGB.blue(this.color00()), ARGB.alpha(this.color00())).endVertex();
        vertexConsumer.vertex(this.pose(), this.x0(), this.y1(), 0.0F).color(ARGB.red(this.color01()), ARGB.green(this.color01()), ARGB.blue(this.color01()), ARGB.alpha(this.color01())).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y1(), 0.0F).color(ARGB.red(this.color11()), ARGB.green(this.color11()), ARGB.blue(this.color11()), ARGB.alpha(this.color11())).endVertex();
        vertexConsumer.vertex(this.pose(), this.x1(), this.y0(), 0.0F).color(ARGB.red(this.color10()), ARGB.green(this.color10()), ARGB.blue(this.color10()), ARGB.alpha(this.color10())).endVertex();
    }
}
