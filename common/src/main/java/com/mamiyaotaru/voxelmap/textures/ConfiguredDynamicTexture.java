package com.mamiyaotaru.voxelmap.textures;

import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import java.util.function.Supplier;
import com.mamiyaotaru.voxelmap.legacy.DynamicTexture;

public final class ConfiguredDynamicTexture extends DynamicTexture implements VoxelMapTexture {
    private GpuSampler sampler;

    public ConfiguredDynamicTexture(Supplier<String> label, NativeImage image) {
        super(image);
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
}
