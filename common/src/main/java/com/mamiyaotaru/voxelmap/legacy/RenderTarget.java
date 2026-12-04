package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;

public class RenderTarget {
	private static RenderTarget main;
	public int width;
	public int height;
	public int viewWidth;
	public int viewHeight;
	public final boolean useDepth;
	public int frameBufferId;
	private int colorTextureId;
	private int depthBufferId;
	public final float[] clearChannels;
	public int filterMode;
	private final Framebuffer wrapped;

	public RenderTarget(int width, int height, boolean useDepth, boolean clearError) {
		this.useDepth = useDepth;
		this.frameBufferId = -1;
		this.colorTextureId = -1;
		this.depthBufferId = -1;
		this.clearChannels = new float[]{1.0F, 1.0F, 1.0F, 0.0F};
		this.wrapped = null;
		this.resize(width, height, clearError);
	}

	private RenderTarget(Framebuffer framebuffer) {
		this.useDepth = framebuffer.useDepth;
		this.clearChannels = framebuffer.framebufferColor;
		this.wrapped = framebuffer;
	}

	public static RenderTarget main() {
		Framebuffer framebuffer = Minecraft.getMinecraft().getFramebuffer();
		if (main == null || main.wrapped != framebuffer) {
			main = new RenderTarget(framebuffer);
		}
		main.syncWrapped();
		return main;
	}

	private void syncWrapped() {
		this.width = this.wrapped.framebufferTextureWidth;
		this.height = this.wrapped.framebufferTextureHeight;
		this.viewWidth = this.wrapped.framebufferWidth;
		this.viewHeight = this.wrapped.framebufferHeight;
		this.frameBufferId = OpenGlHelper.isFramebufferEnabled() ? this.wrapped.framebufferObject : 0;
		this.colorTextureId = this.wrapped.framebufferTexture;
		this.depthBufferId = this.wrapped.depthBuffer;
		this.filterMode = this.wrapped.framebufferFilter;
	}

	public void resize(int width, int height, boolean clearError) {
		if (this.wrapped != null) {
			this.wrapped.createBindFramebuffer(width, height);
			this.syncWrapped();
			return;
		}
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableDepth();
		if (this.frameBufferId >= 0) {
			this.destroyBuffers();
		}
		this.createBuffers(width, height, clearError);
		GlStateManager._glBindFramebuffer(OpenGlHelper.field_153198_e, 0);
	}

	public void destroyBuffers() {
		if (this.wrapped != null) {
			return;
		}
		this.unbindRead();
		this.unbindWrite();
		if (this.depthBufferId > -1) {
			TextureUtil.releaseTextureId(this.depthBufferId);
			this.depthBufferId = -1;
		}
		if (this.colorTextureId > -1) {
			TextureUtil.releaseTextureId(this.colorTextureId);
			this.colorTextureId = -1;
		}
		if (this.frameBufferId > -1) {
			GlStateManager._glBindFramebuffer(OpenGlHelper.field_153198_e, 0);
			GlStateManager._glDeleteFramebuffers(this.frameBufferId);
			this.frameBufferId = -1;
		}
	}

	public void createBuffers(int width, int height, boolean clearError) {
		this.viewWidth = width;
		this.viewHeight = height;
		this.width = width;
		this.height = height;
		this.frameBufferId = GlStateManager.glGenFramebuffers();
		this.colorTextureId = TextureUtil.generateTextureId();
		if (this.useDepth) {
			this.depthBufferId = TextureUtil.generateTextureId();
			GlStateManager._bindTexture(this.depthBufferId);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, 0);
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_DEPTH_COMPONENT, this.width, this.height, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, (java.nio.FloatBuffer) null);
		}
		this.setFilterMode(GL11.GL_NEAREST);
		GlStateManager._bindTexture(this.colorTextureId);
		GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, this.width, this.height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, null);
		GlStateManager._glBindFramebuffer(OpenGlHelper.field_153198_e, this.frameBufferId);
		GlStateManager._glFramebufferTexture2D(OpenGlHelper.field_153198_e, OpenGlHelper.field_153200_g, GL11.GL_TEXTURE_2D, this.colorTextureId, 0);
		if (this.useDepth) {
			GlStateManager._glFramebufferTexture2D(OpenGlHelper.field_153198_e, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, this.depthBufferId, 0);
		}
		this.checkStatus();
		this.clear(clearError);
		this.unbindRead();
	}

	public void setFilterMode(int filterMode) {
		this.filterMode = filterMode;
		if (this.wrapped != null) {
			this.wrapped.setFramebufferFilter(filterMode);
			return;
		}
		GlStateManager._bindTexture(this.colorTextureId);
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filterMode);
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filterMode);
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
		GlStateManager._bindTexture(0);
	}

	public void checkStatus() {
		int status = GlStateManager.glCheckFramebufferStatus(OpenGlHelper.field_153198_e);
		if (status != OpenGlHelper.field_153202_i) {
			throw new RuntimeException("glCheckFramebufferStatus returned status: " + status);
		}
	}

	public void bindRead() {
		GlStateManager._bindTexture(this.colorTextureId);
	}

	public void unbindRead() {
		GlStateManager._bindTexture(0);
	}

	public void bindWrite(boolean setViewport) {
		if (this.wrapped != null) {
			this.wrapped.bindFramebuffer(setViewport);
			return;
		}
		GlStateManager._glBindFramebuffer(OpenGlHelper.field_153198_e, this.frameBufferId);
		if (setViewport) {
			GlStateManager._viewport(0, 0, this.viewWidth, this.viewHeight);
		}
	}

	public void unbindWrite() {
		GlStateManager._glBindFramebuffer(OpenGlHelper.field_153198_e, 0);
	}

	public void setClearColor(float red, float green, float blue, float alpha) {
		this.clearChannels[0] = red;
		this.clearChannels[1] = green;
		this.clearChannels[2] = blue;
		this.clearChannels[3] = alpha;
	}

	public void blitToScreen(int width, int height) {
		this.blitToScreen(width, height, true);
	}

	public void blitToScreen(int width, int height, boolean disableBlend) {
		GlStateManager._colorMask(true, true, true, false);
		GlStateManager._disableDepthTest();
		GlStateManager._depthMask(false);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.matrixMode(GL11.GL_PROJECTION);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.loadIdentity();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.ortho(0.0, width, height, 0.0, 1000.0, 3000.0);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.loadIdentity();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.translate(0.0F, 0.0F, -2000.0F);
		GlStateManager._viewport(0, 0, width, height);
		GlStateManager._enableTexture();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableLighting();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableAlpha();
		if (disableBlend) {
			GlStateManager._disableBlend();
			com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableColorMaterial();
		}
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.bindRead();
		float u = (float) this.viewWidth / this.width;
		float v = (float) this.viewHeight / this.height;
		Tesselator tesselator = Tesselator.getInstance();
		BufferBuilder bufferBuilder = tesselator.getBuilder();
		bufferBuilder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		bufferBuilder.vertex(0.0, height, 0.0).uv(0.0F, 0.0F).color(255, 255, 255, 255).endVertex();
		bufferBuilder.vertex(width, height, 0.0).uv(u, 0.0F).color(255, 255, 255, 255).endVertex();
		bufferBuilder.vertex(width, 0.0, 0.0).uv(u, v).color(255, 255, 255, 255).endVertex();
		bufferBuilder.vertex(0.0, 0.0, 0.0).uv(0.0F, v).color(255, 255, 255, 255).endVertex();
		tesselator.end();
		this.unbindRead();
		GlStateManager._depthMask(true);
		GlStateManager._colorMask(true, true, true, true);
	}

	public void clear(boolean clearError) {
		this.bindWrite(true);
		GlStateManager._clearColor(this.clearChannels[0], this.clearChannels[1], this.clearChannels[2], this.clearChannels[3]);
		int mask = GL11.GL_COLOR_BUFFER_BIT;
		if (this.useDepth) {
			GlStateManager._clearDepth(1.0);
			mask |= GL11.GL_DEPTH_BUFFER_BIT;
		}
		GlStateManager._clear(mask, clearError);
		this.unbindWrite();
	}

	public int getColorTextureId() {
		return this.colorTextureId;
	}

	public int getDepthTextureId() {
		return this.depthBufferId;
	}
}
