package com.mamiyaotaru.voxelmap.legacy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.apache.commons.io.IOUtils;

public final class TextureUtil {
	private TextureUtil() {
	}

	public static int generateTextureId() {
		RenderSystem.assertThread(RenderSystem::isOnRenderThreadOrInit);
		return com.mamiyaotaru.voxelmap.legacy.GlStateManager.generateTexture();
	}

	public static void releaseTextureId(int id) {
		RenderSystem.assertThread(RenderSystem::isOnRenderThreadOrInit);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.deleteTexture(id);
	}

	public static void prepareImage(int id, int width, int height) {
		prepareImage(NativeImage.InternalGlFormat.RGBA, id, 0, width, height);
	}

	public static void prepareImage(NativeImage.InternalGlFormat format, int id, int width, int height) {
		prepareImage(format, id, 0, width, height);
	}

	public static void prepareImage(int id, int mipLevels, int width, int height) {
		prepareImage(NativeImage.InternalGlFormat.RGBA, id, mipLevels, width, height);
	}

	public static void prepareImage(NativeImage.InternalGlFormat format, int id, int mipLevels, int width, int height) {
		RenderSystem.assertThread(RenderSystem::isOnRenderThreadOrInit);
		GlStateManager._bindTexture(id);
		if (mipLevels >= 0) {
			GlStateManager._texParameter(3553, 33085, mipLevels);
			GlStateManager._texParameter(3553, 33082, 0);
			GlStateManager._texParameter(3553, 33083, mipLevels);
			GlStateManager._texParameter(3553, 34049, 0.0F);
		}
		for (int level = 0; level <= mipLevels; level++) {
			GlStateManager._texImage2D(3553, level, format.glFormat(), width >> level, height >> level, 0, 6408, 5121, null);
		}
	}

	public static ByteBuffer readResource(InputStream inputStream) throws IOException {
		byte[] bytes = IOUtils.toByteArray(inputStream);
		ByteBuffer buffer = ByteBuffer.allocateDirect(bytes.length).order(ByteOrder.nativeOrder());
		buffer.put(bytes);
		buffer.flip();
		return buffer;
	}

	public static String readResourceAsString(InputStream inputStream) {
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			IOUtils.copy(inputStream, out);
			return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (IOException e) {
			return null;
		}
	}
}
