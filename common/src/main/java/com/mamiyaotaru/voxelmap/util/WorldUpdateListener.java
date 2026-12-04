package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.interfaces.IChangeObserver;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;

public class WorldUpdateListener implements IWorldEventListener {
    private final List<IChangeObserver> chunkProcessors = new ArrayList<>();
    private final LongOpenHashSet lightNotified = new LongOpenHashSet();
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
    public void notifyBlockUpdate(World world, BlockPos pos, IBlockState oldState, IBlockState newState, int flags) {
        this.notifyBlockArea(pos);
    }

    @Override
    public void notifyLightSet(BlockPos pos) {
        int tick = VoxelConstants.getElapsedTicks();
        if (tick != this.lightNotifiedTick) {
            this.lightNotifiedTick = tick;
            this.lightNotified.clear();
        }

        int minSectionX = (pos.getX() - 1) >> 4;
        int maxSectionX = (pos.getX() + 1) >> 4;
        int minSectionZ = (pos.getZ() - 1) >> 4;
        int maxSectionZ = (pos.getZ() + 1) >> 4;

        for (int x = minSectionX; x <= maxSectionX; ++x) {
            for (int z = minSectionZ; z <= maxSectionZ; ++z) {
                if (this.lightNotified.add(ChunkPos.asLong(x, z))) {
                    this.notifyObservers(x, z);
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
    public void playSoundToAllNearExcept(EntityPlayer player, SoundEvent sound, SoundCategory category, double x, double y, double z, float volume, float pitch) {
    }

    @Override
    public void playRecord(SoundEvent sound, BlockPos pos) {
    }

    @Override
    public void spawnParticle(int particleID, boolean ignoreRange, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
    }

    @Override
    public void spawnParticle(int id, boolean ignoreRange, boolean minimiseParticleLevel, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
    }

    @Override
    public void onEntityAdded(Entity entity) {
    }

    @Override
    public void onEntityRemoved(Entity entity) {
    }

    @Override
    public void broadcastSound(int soundID, BlockPos pos, int data) {
    }

    @Override
    public void playEvent(EntityPlayer player, int type, BlockPos pos, int data) {
    }

    @Override
    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {
    }
}
