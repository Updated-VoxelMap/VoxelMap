package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.mamiyaotaru.voxelmap.legacy.Legacy;
import net.minecraft.block.Block;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;
import net.minecraft.init.Blocks;
import com.mamiyaotaru.voxelmap.legacy.BlockPos;
import net.minecraft.world.IBlockAccess;

@Desugar
public record BlockTintSource(BlockColor blockColor, int tintIndex) {
    private static final BlockColor TERRAIN_PARTICLES_ONLY = (state, level, pos, tintIndex) -> -1;
    private static final Map<Class<?>, Boolean> TINTED = new ConcurrentHashMap<>();

    private static boolean tinted(Class<?> type) {
        return TINTED.computeIfAbsent(type, BlockTintSource::declaresTint);
    }

    private static boolean declaresTint(Class<?> type) {
        for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (method.getReturnType() == int.class && params.length == 4 && params[0] == IBlockAccess.class && params[1] == int.class && params[2] == int.class && params[3] == int.class) {
                    return true;
                }
            }
        }
        return false;
    }

    public static BlockTintSource get(IBlockState state, int tintIndex) {
        Block block = state.getBlock();
        if (!tinted(block.getClass())) {
            return null;
        }
        if (block == Blocks.water || block == Blocks.flowing_water) {
            return new BlockTintSource(TERRAIN_PARTICLES_ONLY, tintIndex);
        }
        if (block == Blocks.redstone_wire) {
            return new BlockTintSource((blockState, level, pos, index) -> Legacy.redstoneColor(blockState.getMeta()), tintIndex);
        }
        return new BlockTintSource((blockState, level, pos, index) -> level == null || pos == null ? blockState.getBlock().getRenderColor(blockState.getMeta()) : blockState.getBlock().colorMultiplier(level, pos.getX(), pos.getY(), pos.getZ()), tintIndex);
    }

    public int color(IBlockState state) {
        return this.blockColor.colorMultiplier(state, null, null, this.tintIndex);
    }

    public int colorInWorld(IBlockState state, IBlockAccess level, BlockPos pos) {
        return this.blockColor.colorMultiplier(state, level, pos, this.tintIndex);
    }

    public interface BlockColor {
        int colorMultiplier(IBlockState state, IBlockAccess level, BlockPos pos, int tintIndex);
    }
}
