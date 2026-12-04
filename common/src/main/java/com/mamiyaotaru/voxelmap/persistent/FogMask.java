package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.util.ARGB;

import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

final class FogMask {
    static final int SIZE = 128;
    private static final float DIAGONAL = (float) Math.sqrt(2.0);

    private FogMask() {
    }

    static NativeImage build(int[] colors, int width) {
        int[] alphas = alphas(colors, width);
        if (alphas == null) {
            return null;
        }
        NativeImage mask = new NativeImage(SIZE, SIZE, true);
        for (int i = 0; i < alphas.length; i++) {
            mask.setPixelRGBA(i % SIZE, i / SIZE, ARGB.toABGR(alphas[i] << 24 | CachedRegion.FOG_COLOR & 0x00FFFFFF));
        }
        return mask;
    }

    static int[] alphas(int[] colors, int width) {
        int height = colors.length / width;
        float[] distance = new float[colors.length];
        Arrays.fill(distance, Float.MAX_VALUE);
        boolean any = false;
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] >>> 24 == 0) {
                distance[i] = 0.0F;
                any = true;
            }
        }
        if (!any) {
            return null;
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                float d = distance[i];
                if (x > 0) d = Math.min(d, distance[i - 1] + 1.0F);
                if (y > 0) {
                    d = Math.min(d, distance[i - width] + 1.0F);
                    if (x > 0) d = Math.min(d, distance[i - width - 1] + DIAGONAL);
                    if (x < width - 1) d = Math.min(d, distance[i - width + 1] + DIAGONAL);
                }
                distance[i] = d;
            }
        }
        for (int y = height - 1; y >= 0; y--) {
            for (int x = width - 1; x >= 0; x--) {
                int i = y * width + x;
                float d = distance[i];
                if (x < width - 1) d = Math.min(d, distance[i + 1] + 1.0F);
                if (y < height - 1) {
                    d = Math.min(d, distance[i + width] + 1.0F);
                    if (x < width - 1) d = Math.min(d, distance[i + width + 1] + DIAGONAL);
                    if (x > 0) d = Math.min(d, distance[i + width - 1] + DIAGONAL);
                }
                distance[i] = d;
            }
        }
        int scaleX = width / SIZE;
        int scaleY = height / SIZE;
        int[] alphas = new int[SIZE * SIZE];
        for (int my = 0; my < SIZE; my++) {
            for (int mx = 0; mx < SIZE; mx++) {
                float d = Float.MAX_VALUE;
                for (int y = my * scaleY; y < (my + 1) * scaleY; y++) {
                    for (int x = mx * scaleX; x < (mx + 1) * scaleX; x++) {
                        d = Math.min(d, distance[y * width + x]);
                    }
                }
                float t = Math.min(d / CachedRegion.FOG_EDGE, 1.0F);
                alphas[my * SIZE + mx] = Math.round((1.0F - t * t * (3.0F - 2.0F * t)) * 255.0F);
            }
        }
        return alphas;
    }

    static ResourceLocation register(ResourceLocation id, NativeImage mask) {
        if (mask == null) {
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), id);
            return null;
        }
        ConfiguredDynamicTexture texture = new ConfiguredDynamicTexture(() -> "VoxelMap fog mask", mask);
        texture.setSampler(RenderUtils.getSampler(true, false));
        Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), id);
        Minecraft.getMinecraft().getTextureManager().loadTexture(id, texture);
        return id;
    }
}
