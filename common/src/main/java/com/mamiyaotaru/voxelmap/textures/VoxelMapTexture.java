package com.mamiyaotaru.voxelmap.textures;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public abstract class VoxelMapTexture implements TextureHandle, AutoCloseable {
    private static final Map<Identifier, VoxelMapTexture> REGISTERED = new HashMap<>();
    protected @Nullable GpuTexture texture;
    protected @Nullable GpuTextureView textureView;
    protected GpuSampler sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.LINEAR, false);
    private @Nullable Identifier location;
    private @Nullable TextureResources published;

    public GpuTexture getTexture() {
        if (this.texture == null) {
            throw new IllegalStateException("Texture does not exist, can't get it before something initializes it");
        }
        return this.texture;
    }

    public GpuTextureView getTextureView() {
        if (this.textureView == null) {
            throw new IllegalStateException("Texture view does not exist, can't get it before something initializes it");
        }
        return this.textureView;
    }

    public GpuSampler getSampler() {
        return this.sampler;
    }

    @Override
    public GpuTextureView textureView() {
        return this.getTextureView();
    }

    @Override
    public GpuSampler sampler() {
        return this.sampler;
    }

    public void setSampler(GpuSampler sampler) {
        this.sampler = sampler;
        this.publish();
    }

    public static void release(Identifier location) {
        VoxelMapTexture texture = REGISTERED.get(location);
        if (texture != null) {
            texture.unregister();
            texture.close();
        }
    }

    public void register(Identifier location) {
        VoxelMapTexture previous = REGISTERED.get(location);
        if (previous != null && previous != this) {
            previous.unregister();
            previous.close();
        }
        REGISTERED.put(location, this);
        this.location = location;
        this.publish();
    }

    public void unregister() {
        if (this.location != null) {
            REGISTERED.remove(this.location, this);
            Minecraft.getInstance().getTextureManager().release(this.location);
            this.location = null;
            if (this.published != null) {
                this.published.close();
                this.published = null;
            }
        }
    }

    protected void publish() {
        if (this.location == null || this.texture == null || this.textureView == null) {
            return;
        }
        TextureResources resources = new TextureResources(this.texture, this.textureView, this.sampler);
        TextureResources previous = this.published;
        this.published = resources;
        Minecraft.getInstance().getTextureManager().registerProvider(this.location, new ExternalTextureProvider(resources));
        if (previous != null && previous.texture() != this.texture) {
            previous.close();
        }
    }

    protected void releaseTextures() {
        if (this.texture != null) {
            this.texture.close();
            this.texture = null;
        }
        if (this.textureView != null) {
            this.textureView.close();
            this.textureView = null;
        }
    }

    @Override
    public void close() {
        this.releaseTextures();
    }
}
