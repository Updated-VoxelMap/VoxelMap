package com.mamiyaotaru.voxelmap.legacy;

import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

public final class IBlockState {
    private static final AtomicReferenceArray<IBlockState> STATES = new AtomicReferenceArray<>(4096 << 4);
    private final Block block;
    private final int meta;

    private IBlockState(Block block, int meta) {
        this.block = block;
        this.meta = meta;
    }

    public static IBlockState of(Block block, int meta) {
        if (block == null) {
            block = Blocks.air;
        }
        int id = Block.getIdFromBlock(block);
        if (id < 0 || id >= 4096) {
            return new IBlockState(block, meta & 15);
        }
        int key = id << 4 | meta & 15;
        IBlockState state = STATES.get(key);
        if (state == null) {
            STATES.compareAndSet(key, null, new IBlockState(block, meta & 15));
            state = STATES.get(key);
        }
        return state;
    }

    public static IBlockState defaultState(Block block) {
        return of(block, 0);
    }

    public Block getBlock() {
        return this.block;
    }

    public int getMeta() {
        return this.meta;
    }

    public int stateId() {
        return Block.getIdFromBlock(this.block) << 4 | this.meta;
    }

    @Override
    public String toString() {
        return Block.blockRegistry.getNameForObject(this.block) + ":" + this.meta;
    }
}
