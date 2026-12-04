package com.mamiyaotaru.voxelmap.util;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public record TextureContents(NativeImage image) {
    public static TextureContents load(ResourceManager resourceManager, ResourceLocation location) throws IOException {
        try (InputStream inputStream = resourceManager.getResourceOrThrow(location).open()) {
            return new TextureContents(NativeImage.read(inputStream));
        }
    }
}
