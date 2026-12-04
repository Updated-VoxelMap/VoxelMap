package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

public record QuadRenderState(
        Matrix3x2f pose,
        float x0, float y0,
        float x1, float y1,
        float x2, float y2,
        float x3, float y3,
        int color,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds) implements GuiElementRenderState {

    public QuadRenderState(Matrix3x2f pose, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int color, @Nullable ScreenRectangle scissorArea) {
        this(pose, x0, y0, x1, y1, x2, y2, x3, y3, color, scissorArea, bounds(pose, scissorArea, x0, y0, x1, y1, x2, y2, x3, y3));
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float cross = (this.x1 - this.x0) * (this.y2 - this.y0) - (this.y1 - this.y0) * (this.x2 - this.x0);
        if (cross > 0.0F) {
            vertexConsumer.addVertexWith2DPose(this.pose, this.x0, this.y0).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x3, this.y3).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x2, this.y2).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x1, this.y1).setColor(this.color);
        } else {
            vertexConsumer.addVertexWith2DPose(this.pose, this.x0, this.y0).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x1, this.y1).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x2, this.y2).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, this.x3, this.y3).setColor(this.color);
        }
    }

    private static @Nullable ScreenRectangle bounds(Matrix3x2f pose, @Nullable ScreenRectangle scissor, float... points) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < points.length; i += 2) {
            minX = Math.min(minX, points[i]);
            maxX = Math.max(maxX, points[i]);
            minY = Math.min(minY, points[i + 1]);
            maxY = Math.max(maxY, points[i + 1]);
        }
        ScreenRectangle rect = new ScreenRectangle(Mth.floor(minX), Mth.floor(minY), Math.max(1, Mth.ceil(maxX - minX)), Math.max(1, Mth.ceil(maxY - minY))).transformMaxBounds(pose);
        return scissor != null ? scissor.intersection(rect) : rect;
    }
}
