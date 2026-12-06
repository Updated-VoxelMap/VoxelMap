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
        float[] points,
        int count,
        int color,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds) implements GuiElementRenderState {

    public QuadRenderState(Matrix3x2f pose, float[] points, int count, int color, @Nullable ScreenRectangle scissorArea) {
        this(pose, points, count, color, scissorArea, bounds(pose, scissorArea, points, count));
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
        float[] p = this.points;
        for (int i = 0; i + 7 < this.count; i += 8) {
            float cross = (p[i + 2] - p[i]) * (p[i + 5] - p[i + 1]) - (p[i + 3] - p[i + 1]) * (p[i + 4] - p[i]);
            int a = cross > 0.0F ? 6 : 2;
            int c = cross > 0.0F ? 2 : 6;
            vertexConsumer.addVertexWith2DPose(this.pose, p[i], p[i + 1]).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, p[i + a], p[i + a + 1]).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, p[i + 4], p[i + 5]).setColor(this.color);
            vertexConsumer.addVertexWith2DPose(this.pose, p[i + c], p[i + c + 1]).setColor(this.color);
        }
    }

    private static @Nullable ScreenRectangle bounds(Matrix3x2f pose, @Nullable ScreenRectangle scissor, float[] points, int count) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i + 1 < count; i += 2) {
            minX = Math.min(minX, points[i]);
            maxX = Math.max(maxX, points[i]);
            minY = Math.min(minY, points[i + 1]);
            maxY = Math.max(maxY, points[i + 1]);
        }
        ScreenRectangle rect = new ScreenRectangle(Mth.floor(minX), Mth.floor(minY), Math.max(1, Mth.ceil(maxX - minX)), Math.max(1, Mth.ceil(maxY - minY))).transformMaxBounds(pose);
        return scissor != null ? scissor.intersection(rect) : rect;
    }
}
