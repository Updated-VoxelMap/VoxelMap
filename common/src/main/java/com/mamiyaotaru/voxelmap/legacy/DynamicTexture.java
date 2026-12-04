package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.IResourceManager;

public class DynamicTexture extends AbstractTexture implements AutoCloseable {
	private NativeImage pixels;

	public DynamicTexture(NativeImage nativeImage) {
		this.pixels = nativeImage;
		if (!RenderSystem.isOnRenderThread()) {
			RenderSystem.recordRenderCall(() -> {
				TextureUtil.prepareImage(this.getId(), this.pixels.getWidth(), this.pixels.getHeight());
				this.upload();
			});
		} else {
			TextureUtil.prepareImage(this.getId(), this.pixels.getWidth(), this.pixels.getHeight());
			this.upload();
		}
	}

	public DynamicTexture(int width, int height, boolean calloc) {
		this.pixels = new NativeImage(width, height, calloc);
		TextureUtil.prepareImage(this.getId(), this.pixels.getWidth(), this.pixels.getHeight());
	}

	@Override
	public void loadTexture(IResourceManager resourceManager) {
	}

	public int getId() {
		return this.getGlTextureId();
	}

	public void bind() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.bindTexture(this.getId());
	}

	public void releaseId() {
		this.deleteGlTexture();
	}

	public void upload() {
		if (this.pixels != null) {
			this.bind();
			this.pixels.upload(0, 0, 0, false);
		}
	}

	public NativeImage getPixels() {
		return this.pixels;
	}

	public void setPixels(NativeImage nativeImage) {
		if (this.pixels != null) {
			this.pixels.close();
		}
		this.pixels = nativeImage;
	}

	@Override
	public void close() {
		if (this.pixels != null) {
			this.pixels.close();
			this.releaseId();
			this.pixels = null;
		}
	}
}
