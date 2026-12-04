package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;

public final class SingleBlockAccess implements IBlockAccess {
    private final IBlockState state;

    public SingleBlockAccess(IBlockState state) {
        this.state = state;
    }

    public static boolean isSideSolid(IBlockState state, EnumFacing side) {
        return state.getBlock().isSideSolid(new SingleBlockAccess(state), 0, 0, 0, ForgeDirection.getOrientation(side.getIndex()));
    }

    private boolean origin(int x, int y, int z) {
        return x == 0 && y == 0 && z == 0;
    }

    @Override
    public Block getBlock(int x, int y, int z) {
        return this.origin(x, y, z) ? this.state.getBlock() : Blocks.air;
    }

    @Override
    public TileEntity getTileEntity(int x, int y, int z) {
        return null;
    }

    @Override
    public int getLightBrightnessForSkyBlocks(int x, int y, int z, int lightValue) {
        return 15 << 20 | 15 << 4;
    }

    @Override
    public int getBlockMetadata(int x, int y, int z) {
        return this.origin(x, y, z) ? this.state.getMeta() : 0;
    }

    @Override
    public int isBlockProvidingPowerTo(int x, int y, int z, int direction) {
        return 0;
    }

    @Override
    public boolean isAirBlock(int x, int y, int z) {
        return this.getBlock(x, y, z).isAir(this, x, y, z);
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(int x, int z) {
        return BiomeGenBase.plains;
    }

    @Override
    public int getHeight() {
        return 256;
    }

    @Override
    public boolean extendedLevelsInChunkCache() {
        return false;
    }

    @Override
    public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean _default) {
        return this.getBlock(x, y, z).isSideSolid(this, x, y, z, side);
    }
}
