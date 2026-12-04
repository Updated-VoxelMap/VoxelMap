package com.mamiyaotaru.voxelmap.textures;

import com.mojang.blaze3d.platform.NativeImage;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.DynamicTexture;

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
