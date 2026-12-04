package com.mamiyaotaru.voxelmap.textures;

import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.IResourceManager;

public class AllocatedTexture extends AbstractTexture implements VoxelMapTexture {
    public AllocatedTexture(int textureId) {
        this.glTextureId = textureId;
    }

    @Override
    public void setSampler(GpuSampler sampler) {
        sampler.apply(this.glTextureId);
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) {
    }

    public int getId() {
        return this.glTextureId;
    }

    public void releaseId() {
        this.glTextureId = -1;
    }

    @Override
    public void deleteGlTexture() {
        this.glTextureId = -1;
    }
}
