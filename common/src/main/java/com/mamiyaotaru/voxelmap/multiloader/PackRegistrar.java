package com.mamiyaotaru.voxelmap.multiloader;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

public interface PackRegistrar {
    public void registerPack(ResourceLocation location, ITextComponent displayName);
}
