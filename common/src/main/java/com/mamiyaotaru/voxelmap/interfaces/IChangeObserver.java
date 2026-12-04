package com.mamiyaotaru.voxelmap.interfaces;

import net.minecraft.world.chunk.Chunk;

public interface IChangeObserver {
    void handleChangeInWorld(int chunkX, int chunkZ);

    void processChunk(Chunk chunk);
}
