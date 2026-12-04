package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

@Desugar
public record FluidModel(Material stillMaterial, BlockTintSource tintSource) {
    private static final FluidModel WATER = new FluidModel(new Material(TextureAtlas.LOCATION_BLOCKS, new ResourceLocation("block/water_still")), new BlockTintSource((state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : -1, 0));
    private static final FluidModel LAVA = new FluidModel(new Material(TextureAtlas.LOCATION_BLOCKS, new ResourceLocation("block/lava_still")), null);
    private static final FluidModel MISSING = new FluidModel(new Material(TextureAtlas.LOCATION_BLOCKS, MissingTextureAtlasSprite.getLocation()), null);

    public static FluidModel get(FluidState fluid) {
        if (fluid.getType() == Fluids.WATER || fluid.getType() == Fluids.FLOWING_WATER) {
            return WATER;
        }
        if (fluid.getType() == Fluids.LAVA || fluid.getType() == Fluids.FLOWING_LAVA) {
            return LAVA;
        }
        return MISSING;
    }

    public TextureAtlasSprite stillSprite() {
        return this.stillMaterial.sprite();
    }
}
