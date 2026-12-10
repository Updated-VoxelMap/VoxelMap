package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.DebugRenderState;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.interfaces.IChangeObserver;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.chunk.Chunk;

public class MapChunk {
    private final int x;
    private final int z;
    private Chunk chunk;
    private final AtomicBoolean isChanged = new AtomicBoolean(true);
    private boolean isLoaded;
    private boolean isSurroundedByLoaded;

    public MapChunk(int x, int z) {
        this.x = x;
        this.z = z;
        this.chunk = VoxelConstants.getPlayer().worldObj.getChunkFromChunkCoords(x, z);
        this.isLoaded = this.chunk != null && !this.chunk.isEmpty() && Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, x, z) != null;
        this.isSurroundedByLoaded = false;
    }

    public void checkIfChunkChanged(IChangeObserver changeObserver) {
        boolean loadedOrUnloaded = this.hasChunkLoadedOrUnloaded();
        if (this.isChanged.getAndSet(false) || loadedOrUnloaded) {
            DebugRenderState.checkChunkX = x;
            DebugRenderState.checkChunkZ = z;
            DebugRenderState.chunksChanged++;
            changeObserver.processChunk(this.chunk);
        }

    }

    private boolean hasChunkLoadedOrUnloaded() {
        boolean hasChanged = false;
        if (!this.isLoaded) {
            this.chunk = VoxelConstants.getPlayer().worldObj.getChunkFromChunkCoords(this.x, this.z);
            if (this.chunk != null && !this.chunk.isEmpty() && Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, this.x, this.z) != null) {
                this.isLoaded = true;
                hasChanged = true;
            }
        } else if (this.chunk == null || this.chunk.isEmpty() || Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, this.x, this.z) == null) {
            this.isLoaded = false;
            hasChanged = true;
        }

        return hasChanged;
    }

    public void checkIfChunkBecameSurroundedByLoaded(IChangeObserver changeObserver) {
        this.chunk = VoxelConstants.getPlayer().worldObj.getChunkFromChunkCoords(this.x, this.z);
        this.isLoaded = this.chunk != null && !this.chunk.isEmpty() && Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, this.x, this.z) != null;
        if (this.isLoaded) {
            boolean formerSurroundedByLoaded = this.isSurroundedByLoaded;
            this.isSurroundedByLoaded = this.isSurroundedByLoaded();
            if (!formerSurroundedByLoaded && this.isSurroundedByLoaded) {
                changeObserver.processChunk(this.chunk);
            }
        } else {
            this.isSurroundedByLoaded = false;
        }

    }

    public boolean isSurroundedByLoaded() {
        this.chunk = VoxelConstants.getPlayer().worldObj.getChunkFromChunkCoords(this.x, this.z);
        this.isLoaded = this.chunk != null && !this.chunk.isEmpty() && Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, this.x, this.z) != null;
        boolean neighborsLoaded = this.isLoaded;

        for (int t = this.x - 1; t <= this.x + 1 && neighborsLoaded; ++t) {
            for (int s = this.z - 1; s <= this.z + 1 && neighborsLoaded; ++s) {
                Chunk neighborChunk = VoxelConstants.getPlayer().worldObj.getChunkFromChunkCoords(t, s);
                neighborsLoaded = neighborChunk != null && !neighborChunk.isEmpty() && Legacy.loadedChunk(VoxelConstants.getPlayer().worldObj, t, s) != null;
            }
        }

        return neighborsLoaded;
    }

    public int getX() {
        return this.x;
    }

    public int getZ() {
        return this.z;
    }

    public void setModified(boolean isModified) {
        this.isChanged.set(isModified);
    }
}
