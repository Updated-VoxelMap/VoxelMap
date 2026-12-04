package com.mamiyaotaru.voxelmap.multiloader;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public interface PackRegistrar {
    public void registerPack(ResourceLocation location, Component displayName);
}
