package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

@Desugar
public record TextureContents(NativeImage image) {
    public static TextureContents load(ResourceManager resourceManager, ResourceLocation location) throws IOException {
        try (InputStream inputStream = Resource.getOrThrow(resourceManager, location).open()) {
            return new TextureContents(NativeImage.read(inputStream));
        }
    }
}
