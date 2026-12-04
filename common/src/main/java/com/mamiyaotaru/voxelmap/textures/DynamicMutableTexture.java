package com.mamiyaotaru.voxelmap.textures;

import com.mamiyaotaru.voxelmap.util.ColorUtils;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import com.mamiyaotaru.voxelmap.legacy.DynamicTexture;

public class DynamicMutableTexture extends DynamicTexture implements VoxelMapTexture {
    private final Object bufferLock = new Object();
    private GpuSampler sampler;

    public DynamicMutableTexture(String label, int width, int height, boolean clear) {
        super(width, height, clear);
    }

    public int getWidth() {
        return this.getPixels().getWidth();
    }

    public int getHeight() {
        return this.getPixels().getHeight();
    }

    @Override
    public void setSampler(GpuSampler sampler) {
        this.sampler = sampler;
        sampler.apply(getId());
    }

    @Override
    public void upload() {
        super.upload();
        if (this.sampler != null) {
            this.sampler.apply(getId());
        }
    }

    public void moveX(int offset) {
        synchronized (this.bufferLock) {
            int[] pixels = this.getPixels().getPixelsRGBA();
            int size = this.getWidth() * this.getHeight();
            if (offset > 0) {
                System.arraycopy(pixels, offset, pixels, 0, size - offset);
            } else if (offset < 0) {
                System.arraycopy(pixels, 0, pixels, -offset, size + offset);
            }

        }
    }

    public void moveY(int offset) {
        synchronized (this.bufferLock) {
            int[] pixels = this.getPixels().getPixelsRGBA();
            int size = this.getPixels().getHeight() * this.getPixels().getWidth();
            int width = this.getPixels().getWidth();
            if (offset > 0) {
                System.arraycopy(pixels, offset * width, pixels, 0, size - offset * width);
            } else if (offset < 0) {
                System.arraycopy(pixels, 0, pixels, -offset * width, size + offset * width);
            }

        }
    }

    public void setRGB(int x, int y, int color24) {
        this.getPixels().setPixelRGBA(x, y, ColorUtils.premultiplyWithAlpha(color24));
    }
}
