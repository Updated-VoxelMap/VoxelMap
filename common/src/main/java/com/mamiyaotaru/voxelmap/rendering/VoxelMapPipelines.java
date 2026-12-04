package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

public class VoxelMapPipelines {

    public static final RenderPipeline GUI_TEXTURED_GEQUAL_DEPTH = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/gui_textured_gequal_depth"))
            .withShader(GameRenderer::getPositionTexColorShader, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.LEQUAL)
            .withDepthWrite(true)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED_ANY_DEPTH = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/gui_textured_any_depth"))
            .withShader(GameRenderer::getPositionTexColorShader, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(true)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED_ANY_DEPTH_MASKED = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/gui_textured_any_depth_masked"))
            .withShader(GameRenderer::getPositionTexColorShader, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(true)
            .withAlphaWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline TEXT_BACKGROUND_GEQUAL_DEPTH = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/text_background_gequal_depth"))
            .withShader(GameRenderer::getPositionColorShader, DefaultVertexFormat.POSITION_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.LEQUAL)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline TEXT_BACKGROUND_ANY_DEPTH = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/text_background_any_depth"))
            .withShader(GameRenderer::getPositionColorShader, DefaultVertexFormat.POSITION_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline ENTITY_ICON = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/entity_icon"))
            .withShader(GameRenderer::getRendertypeEntityTranslucentShader, DefaultVertexFormat.NEW_ENTITY)
            .withOverlayAndLightmap()
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(false)
            .build();

    public static final RenderPipeline MAP_3D = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/map_3d"))
            .withShader(VoxelMapShaders::getMap3dShader, DefaultVertexFormat.NEW_ENTITY)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(true)
            .build();

    public static final RenderPipeline ENTITY_ICON_CULLED = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "pipeline/entity_icon_culled"))
            .withShader(GameRenderer::getRendertypeEntityTranslucentCullShader, DefaultVertexFormat.NEW_ENTITY)
            .withOverlayAndLightmap()
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(true)
            .build();
}
