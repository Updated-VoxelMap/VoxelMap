package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import com.mamiyaotaru.voxelmap.legacy.BufferUploader;
import com.mamiyaotaru.voxelmap.legacy.Tesselator;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.legacy.RenderType;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;

public class VoxelMapGuiGraphics {
    private static void submitGuiElement(GuiGraphics graphics, GuiElementRenderState state) {
        graphics.flush();
        RenderType renderType = state.pipeline().renderType(state.texture());
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(renderType.mode(), renderType.format());
        state.buildVertices(builder);
        MeshData mesh = MeshData.of(builder);
        if (mesh != null) {
            renderType.setupRenderState();
            BufferUploader.end(mesh.buffer());
            renderType.clearRenderState();
        }
        RenderSystem.enableDepthTest();
    }

    public static void blitFloatGradient(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, float x, float y, float w, float h, float minu, float maxu, float minv, float maxv, int color, int color2) {
        GuiSprites.Region region = GuiSprites.region(texture);
        if (region != null) {
            texture = region.texture();
            minu = region.u(minu);
            maxu = region.u(maxu);
            minv = region.v(minv, false);
            maxv = region.v(maxv, false);
        }
        submitGuiElement(graphics, new FloatBlitRenderState(pipeline, texture,
                new Matrix4f(graphics.pose().last().pose()), x, y, x + w, y + h,
                minu, maxu, minv, maxv, color, color2));
    }

    public static void blitFloat(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, float x, float y, float w, float h, float minu, float maxu, float minv, float maxv, int color) {
        blitFloatGradient(graphics, pipeline, texture, x, y, w, h, minu, maxu, minv, maxv, color, color);
    }

    public static void blit(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        blit(graphics, pipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight, 0xFFFFFFFF);
    }

    public static void blit(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
        blit(graphics, pipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight, color);
    }

    public static void blit(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        blit(graphics, pipeline, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, 0xFFFFFFFF);
    }

    public static void blit(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color) {
        blitFloat(graphics, pipeline, texture, x, y, width, height, u / textureWidth, (u + regionWidth) / textureWidth, v / textureHeight, (v + regionHeight) / textureHeight, color);
    }

    public static void fillGradient(GuiGraphics graphics, float x0, float y0, float x1, float y1, int color00, int color10, int color01, int color11) {
        submitGuiElement(graphics, new FourColoredRectangleRenderState(
                RenderPipelines.GUI, new Matrix4f(graphics.pose().last().pose()), x0, y0, x1, y1, color00, color10, color01, color11));
    }

    public static void quad(GuiGraphics graphics, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        quads(graphics, new float[] { x0, y0, x1, y1, x2, y2, x3, y3 }, 8, color);
    }

    public static void quads(GuiGraphics graphics, float[] points, int count, int color) {
        if (count >= 8) {
            submitGuiElement(graphics, new QuadRenderState(new Matrix4f(graphics.pose().last().pose()), points, count, color));
        }
    }

    public static void triangle(GuiGraphics graphics, float x0, float y0, float x1, float y1, float x2, float y2, int color) {
        quad(graphics, x0, y0, x1, y1, x2, y2, x2, y2, color);
    }

    public static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-6F) {
            return;
        }
        float nx = -dy / length * width / 2.0F;
        float ny = dx / length * width / 2.0F;
        quad(graphics, x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny, color);
    }
}
