package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderPipelines {
    public static final RenderPipeline GUI = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui"))
            .withShader(GameRenderer::getPositionColorShader, DefaultVertexFormat.POSITION_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui_textured"))
            .withShader(GameRenderer::getPositionColorTexShader, DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED_PREMULTIPLIED_ALPHA = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui_textured_premultiplied_alpha"))
            .withShader(GameRenderer::getPositionColorTexShader, DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT_PREMULTIPLIED_ALPHA)
            .withCull(false)
            .build();

    public static final RenderPipeline CROSSHAIR = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/crosshair"))
            .withShader(GameRenderer::getPositionColorTexShader, DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.INVERT)
            .withCull(false)
            .build();
}
