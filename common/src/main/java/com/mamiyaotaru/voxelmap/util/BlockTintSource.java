package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

@Desugar
public record BlockTintSource(BlockColor blockColor, int tintIndex) {
    private static final Map<Block, BlockColor> BLOCK_COLORS = new ConcurrentHashMap<>();
    private static final BlockColor TERRAIN_PARTICLES_ONLY = (state, level, pos, tintIndex) -> -1;

    public static void register(BlockColor blockColor, Block... blocks) {
        for (Block block : blocks) {
            BLOCK_COLORS.put(block, block == Blocks.WATER || block == Blocks.BUBBLE_COLUMN ? TERRAIN_PARTICLES_ONLY : blockColor);
        }
    }

    public static BlockTintSource get(BlockState state, int tintIndex) {
        BlockColor blockColor = BLOCK_COLORS.get(state.getBlock());
        return blockColor == null ? null : new BlockTintSource(blockColor, tintIndex);
    }

    public int color(BlockState state) {
        return this.blockColor.getColor(state, null, null, this.tintIndex);
    }

    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return this.blockColor.getColor(state, level, pos, this.tintIndex);
    }
}
