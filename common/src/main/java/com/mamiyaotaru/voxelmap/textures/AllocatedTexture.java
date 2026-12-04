package com.mamiyaotaru.voxelmap.textures;

import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.server.packs.resources.ResourceManager;

public class AllocatedTexture extends AbstractTexture implements VoxelMapTexture {
    public AllocatedTexture(int textureId) {
        this.id = textureId;
    }

    @Override
    public void setSampler(GpuSampler sampler) {
        sampler.apply(this.id);
    }

    @Override
    public void load(ResourceManager resourceManager) {
    }

    @Override
    public void releaseId() {
        this.id = -1;
    }
}
