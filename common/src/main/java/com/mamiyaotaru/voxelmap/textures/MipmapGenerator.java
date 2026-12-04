package com.mamiyaotaru.voxelmap.textures;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.ResourceLocation;

public final class MipmapGenerator {
    private MipmapGenerator() {
    }

    public static NativeImage[] generateMipLevels(ResourceLocation location, NativeImage[] images, int levels, MipmapStrategy strategy, float alphaCutoffBias) {
        if (levels + 1 <= images.length) {
            return images;
        }
        NativeImage[] result = new NativeImage[levels + 1];
        result[0] = images[0];
        for (int level = 1; level <= levels; level++) {
            if (level < images.length) {
                result[level] = images[level];
                continue;
            }
            NativeImage source = result[level - 1];
            NativeImage target = new NativeImage(source.getWidth() >> 1, source.getHeight() >> 1, false);
            for (int x = 0; x < target.getWidth(); x++) {
                for (int y = 0; y < target.getHeight(); y++) {
                    int mean = ARGB.meanLinear(
                            ARGB.fromABGR(source.getPixelRGBA(x * 2, y * 2)),
                            ARGB.fromABGR(source.getPixelRGBA(x * 2 + 1, y * 2)),
                            ARGB.fromABGR(source.getPixelRGBA(x * 2, y * 2 + 1)),
                            ARGB.fromABGR(source.getPixelRGBA(x * 2 + 1, y * 2 + 1)));
                    target.setPixelRGBA(x, y, ARGB.toABGR(mean));
                }
            }
            result[level] = target;
        }
        return result;
    }
}
