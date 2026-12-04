package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.biome.BiomeColorHelper;

@Desugar
public record FluidModel(String stillMaterial, BlockTintSource tintSource) {
    private static final FluidModel WATER = new FluidModel("minecraft:blocks/water_still", new BlockTintSource((state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColorHelper.getWaterColorAtPos(level, pos) : -1, 0));
    private static final FluidModel LAVA = new FluidModel("minecraft:blocks/lava_still", null);
    private static final FluidModel MISSING = new FluidModel("missingno", null);

    public static FluidModel get(IBlockState fluid) {
        if (fluid.getBlock().getMaterial() == Material.water) {
            return WATER;
        }
        if (fluid.getBlock().getMaterial() == Material.lava) {
            return LAVA;
        }
        return MISSING;
    }

    public TextureAtlasSprite stillSprite() {
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(this.stillMaterial);
    }
}
