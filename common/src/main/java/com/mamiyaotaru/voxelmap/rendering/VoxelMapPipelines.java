package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormat;
import net.minecraft.util.ResourceLocation;

public class VoxelMapPipelines {

    public static final RenderPipeline GUI_TEXTURED_GEQUAL_DEPTH = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui_textured_gequal_depth"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.LEQUAL)
            .withDepthWrite(true)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED_ANY_DEPTH = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui_textured_any_depth"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(true)
            .withCull(false)
            .build();

    public static final RenderPipeline GUI_TEXTURED_ANY_DEPTH_MASKED = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/gui_textured_any_depth_masked"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(true)
            .withAlphaWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline TEXT_BACKGROUND_GEQUAL_DEPTH = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/text_background_gequal_depth"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.LEQUAL)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline TEXT_BACKGROUND_ANY_DEPTH = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/text_background_any_depth"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withDepthTest(RenderPipeline.DepthTest.ALWAYS)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    public static final RenderPipeline ENTITY_ICON = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/entity_icon"))
            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY)
            .withOverlayAndLightmap()
            .withAlphaCutout(0.1F)
            .withDiffuseLighting()
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(false)
            .build();

    public static final RenderPipeline MAP_3D = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/map_3d"))
            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY)
            .withAlphaCutout(0.5F)
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(true)
            .build();

    public static final RenderPipeline ENTITY_ICON_CULLED = RenderPipeline.builder()
            .withLocation(new ResourceLocation(VoxelConstants.MOD_ID, "pipeline/entity_icon_culled"))
            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY)
            .withOverlayAndLightmap()
            .withAlphaCutout(0.1F)
            .withDiffuseLighting()
            .withBlend(RenderPipeline.Blend.TRANSLUCENT)
            .withCull(true)
            .build();
}
