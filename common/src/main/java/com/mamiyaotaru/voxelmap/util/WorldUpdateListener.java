package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.interfaces.IChangeObserver;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import com.mamiyaotaru.voxelmap.legacy.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.IWorldAccess;

public class WorldUpdateListener implements IWorldAccess {
    private final List<IChangeObserver> chunkProcessors = new ArrayList<>();
    private final java.util.HashSet<Long> lightNotified = new java.util.HashSet<>();
    private int lightNotifiedTick = Integer.MIN_VALUE;

    public void addListener(IChangeObserver chunkProcessor) {
        chunkProcessors.add(chunkProcessor);
    }

    public void notifyObservers(int chunkX, int chunkZ) {
        try {
            for (IChangeObserver chunkProcessor : this.chunkProcessors) {
                chunkProcessor.handleChangeInWorld(chunkX, chunkZ);
            }
        } catch (RuntimeException exception) {
            VoxelConstants.getLogger().error("Exception", exception);
        }
    }

    private void notifyBlockArea(BlockPos pos) {
        int minSectionX = (pos.getX() - 1) >> 4;
        int maxSectionX = (pos.getX() + 1) >> 4;
        int minSectionZ = (pos.getZ() - 1) >> 4;
        int maxSectionZ = (pos.getZ() + 1) >> 4;

        for (int x = minSectionX; x <= maxSectionX; ++x) {
            for (int z = minSectionZ; z <= maxSectionZ; ++z) {
                this.notifyObservers(x, z);
            }
        }
    }

    @Override
    public void markBlockForUpdate(int x, int y, int z) {
        this.notifyBlockArea(new BlockPos(x, y, z));
    }

    @Override
    public void markBlockForRenderUpdate(int x, int y, int z) {
        int tick = VoxelConstants.getElapsedTicks();
        if (tick != this.lightNotifiedTick) {
            this.lightNotifiedTick = tick;
            this.lightNotified.clear();
        }

        for (int cx = (x - 1) >> 4; cx <= (x + 1) >> 4; ++cx) {
            for (int cz = (z - 1) >> 4; cz <= (z + 1) >> 4; ++cz) {
                if (this.lightNotified.add(ChunkCoordIntPair.chunkXZ2Int(cx, cz))) {
                    this.notifyObservers(cx, cz);
                }
            }
        }
    }

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1 >> 4; x <= x2 >> 4; ++x) {
            for (int z = z1 >> 4; z <= z2 >> 4; ++z) {
                this.notifyObservers(x, z);
            }
        }
    }

    @Override
    public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
    }

    @Override
    public void playSoundToNearExcept(EntityPlayer player, String sound, double x, double y, double z, float volume, float pitch) {
    }

    @Override
    public void spawnParticle(String particle, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
    }

    @Override
    public void onEntityCreate(Entity entity) {
    }

    @Override
    public void onEntityDestroy(Entity entity) {
    }

    @Override
    public void playRecord(String sound, int x, int y, int z) {
    }

    @Override
    public void broadcastSound(int soundID, int x, int y, int z, int data) {
    }

    @Override
    public void playAuxSFX(EntityPlayer player, int type, int x, int y, int z, int data) {
    }

    @Override
    public void destroyBlockPartially(int breakerId, int x, int y, int z, int progress) {
    }

    @Override
    public void onStaticEntitiesChanged() {
    }
}
