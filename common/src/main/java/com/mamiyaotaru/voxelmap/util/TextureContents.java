package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;

@Desugar
public record TextureContents(NativeImage image) {
    public static TextureContents load(IResourceManager resourceManager, ResourceLocation location) throws IOException {
        try (InputStream inputStream = Resource.getOrThrow(resourceManager, location).open()) {
            return new TextureContents(NativeImage.read(inputStream));
        }
    }
}
