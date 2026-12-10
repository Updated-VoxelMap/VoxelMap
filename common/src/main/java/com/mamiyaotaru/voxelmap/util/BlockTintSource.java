package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.mamiyaotaru.voxelmap.legacy.Legacy;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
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
                if ((method.getName().equals("colorMultiplier") || method.getName().equals("func_180662_a")) && method.getReturnType() == int.class && params.length == 3 && params[0] == IBlockAccess.class && params[1] == BlockPos.class && params[2] == int.class) {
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
            return new BlockTintSource((blockState, level, pos, index) -> Legacy.redstoneColor(blockState.getValue(BlockRedstoneWire.POWER)), tintIndex);
        }
        return new BlockTintSource((blockState, level, pos, index) -> level == null || pos == null ? blockState.getBlock().getRenderColor(blockState) : blockState.getBlock().colorMultiplier(level, pos, index), tintIndex);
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
