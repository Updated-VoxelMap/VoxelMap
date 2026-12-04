package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderType {
	private final String name;
	private final VertexFormat format;
	private final int mode;
	private final int bufferSize;
	private final boolean affectsCrumbling;
	private final boolean sortOnUpload;
	private final Runnable setupState;
	private final Runnable clearState;

	public RenderType(String name, VertexFormat format, int mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
		this.name = name;
		this.format = format;
		this.mode = mode;
		this.bufferSize = bufferSize;
		this.affectsCrumbling = affectsCrumbling;
		this.sortOnUpload = sortOnUpload;
		this.setupState = setupState;
		this.clearState = clearState;
	}

	public static RenderType beaconBeam(ResourceLocation texture, boolean translucent) {
		return new RenderType("beacon_beam", DefaultVertexFormat.BLOCK, GL11.GL_QUADS, 256, false, true, () -> {
			RenderSystem.enableTexture();
			Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
			if (translucent) {
				RenderSystem.enableBlend();
				RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			} else {
				RenderSystem.disableBlend();
			}
			RenderSystem.depthMask(!translucent);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(GL11.GL_LEQUAL);
			RenderSystem.enableCull();
			RenderSystem.disableLighting();
			RenderSystem.disableAlphaTest();
			RenderSystem.shadeModel(GL11.GL_SMOOTH);
			LightTexture.turnOffLightLayer();
		}, () -> {
			if (translucent) {
				RenderSystem.disableBlend();
				RenderSystem.defaultBlendFunc();
			}
			RenderSystem.depthMask(true);
			RenderSystem.enableAlphaTest();
			RenderSystem.shadeModel(GL11.GL_FLAT);
		});
	}

	public void end(BufferBuilder builder, int cameraX, int cameraY, int cameraZ) {
		if (builder.building()) {
			builder.end();
			this.setupRenderState();
			BufferUploader.end(builder);
			this.clearRenderState();
		}
	}

	public void setupRenderState() {
		this.setupState.run();
	}

	public void clearRenderState() {
		this.clearState.run();
	}

	public int bufferSize() {
		return this.bufferSize;
	}

	public VertexFormat format() {
		return this.format;
	}

	public int mode() {
		return this.mode;
	}

	public boolean affectsCrumbling() {
		return this.affectsCrumbling;
	}

	public boolean sortOnUpload() {
		return this.sortOnUpload;
	}

	@Override
	public String toString() {
		return this.name;
	}
}
