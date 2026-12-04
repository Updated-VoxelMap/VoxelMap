package com.mamiyaotaru.voxelmap.multiloader;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IChatComponent;

public interface PackRegistrar {
    public void registerPack(ResourceLocation location, IChatComponent displayName);
}
