package com.mamiyaotaru.voxelmap.fabric;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.PackRegistrar;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class FabricPackRegistrar implements PackRegistrar {
    @Override
    public void registerPack(ResourceLocation location, Component displayName) {
        FabricLoader.getInstance().getModContainer(VoxelConstants.MOD_ID).ifPresent(container -> {
            ResourceManagerHelper.registerBuiltinResourcePack(location, container, displayName.getString(), ResourcePackActivationType.NORMAL);
        });
    }
}
