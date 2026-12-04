package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

@Desugar
public record BlockTintSource(IBlockColor blockColor, int tintIndex) {
    private static final IBlockColor TERRAIN_PARTICLES_ONLY = (state, level, pos, tintIndex) -> -1;
    private static Field colorMapField;

    @SuppressWarnings("unchecked")
    private static Map<Object, IBlockColor> blockColorMap() {
        BlockColors blockColors = Minecraft.getMinecraft().getBlockColors();
        try {
            if (colorMapField == null) {
                Field field = BlockColors.class.getDeclaredField("blockColorMap");
                field.setAccessible(true);
                colorMapField = field;
            }
            return (Map<Object, IBlockColor>) colorMapField.get(blockColors);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Collections.emptyMap();
        }
    }

    public static BlockTintSource get(IBlockState state, int tintIndex) {
        Block block = state.getBlock();
        IBlockColor blockColor = blockColorMap().get(block.delegate);
        if (blockColor == null) {
            return null;
        }
        if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) {
            blockColor = TERRAIN_PARTICLES_ONLY;
        }
        return new BlockTintSource(blockColor, tintIndex);
    }

    public int color(IBlockState state) {
        return this.blockColor.colorMultiplier(state, null, null, this.tintIndex);
    }

    public int colorInWorld(IBlockState state, IBlockAccess level, BlockPos pos) {
        return this.blockColor.colorMultiplier(state, level, pos, this.tintIndex);
    }
}
