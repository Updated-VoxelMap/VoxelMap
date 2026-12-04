package com.mamiyaotaru.voxelmap.rendering;

import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class VoxelMapRenderTypes {
    public static final Function<ResourceLocation, RenderType> GUI_TEXTURED_GEQUAL_DEPTH = VoxelMapPipelines.GUI_TEXTURED_GEQUAL_DEPTH::renderType;

    public static final Function<ResourceLocation, RenderType> GUI_TEXTURED_ANY_DEPTH = VoxelMapPipelines.GUI_TEXTURED_ANY_DEPTH::renderType;

    public static final Function<ResourceLocation, RenderType> GUI_TEXTURED_ANY_DEPTH_MASKED = VoxelMapPipelines.GUI_TEXTURED_ANY_DEPTH_MASKED::renderType;

    public static final RenderType TEXT_BACKGROUND_GEQUAL_DEPTH = VoxelMapPipelines.TEXT_BACKGROUND_GEQUAL_DEPTH.renderType(null);

    public static final RenderType TEXT_BACKGROUND_ANY_DEPTH = VoxelMapPipelines.TEXT_BACKGROUND_ANY_DEPTH.renderType(null);
}
