package com.mamiyaotaru.voxelmap.legacy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public final class NativeImage implements AutoCloseable {
	private static IntBuffer transferBuffer;
	private final Format format;
	private final int width;
	private final int height;
	private int[] pixels;

	public NativeImage(int width, int height, boolean calloc) {
		this(Format.RGBA, width, height, calloc);
	}

	public NativeImage(Format format, int width, int height, boolean calloc) {
		if (width <= 0 || height <= 0) {
			throw new IllegalArgumentException("Invalid texture size: " + width + "x" + height);
		}
		this.format = format;
		this.width = width;
		this.height = height;
		this.pixels = new int[width * height];
	}

	@Override
	public String toString() {
		return "NativeImage[" + this.format + " " + this.width + "x" + this.height + "]";
	}

	public static NativeImage read(InputStream inputStream) throws IOException {
		return read(Format.RGBA, inputStream);
	}

	public static NativeImage read(Format format, InputStream inputStream) throws IOException {
		BufferedImage image = ImageIO.read(inputStream);
		if (image == null) {
			throw new IOException("Could not load image");
		}
		return fromBufferedImage(image);
	}

	public static NativeImage read(ByteBuffer byteBuffer) throws IOException {
		byte[] bytes = new byte[byteBuffer.remaining()];
		byteBuffer.duplicate().get(bytes);
		return read(new java.io.ByteArrayInputStream(bytes));
	}

	public static NativeImage fromBufferedImage(BufferedImage image) {
		NativeImage nativeImage = new NativeImage(image.getWidth(), image.getHeight(), false);
		int[] argb = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
		for (int i = 0; i < argb.length; i++) {
			nativeImage.pixels[i] = swapRedBlue(argb[i]);
		}
		return nativeImage;
	}

	public BufferedImage toBufferedImage() {
		this.checkAllocated();
		BufferedImage image = new BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_ARGB);
		image.setRGB(0, 0, this.width, this.height, this.makePixelArray(), 0, this.width);
		return image;
	}

	private static int swapRedBlue(int color) {
		return color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
	}

	private void checkAllocated() {
		if (this.pixels == null) {
			throw new IllegalStateException("Image is not allocated.");
		}
	}

	@Override
	public void close() {
		this.pixels = null;
	}

	public int getWidth() {
		return this.width;
	}

	public int getHeight() {
		return this.height;
	}

	public Format format() {
		return this.format;
	}

	public int getPixelRGBA(int x, int y) {
		if (x < 0 || x >= this.width || y < 0 || y >= this.height) {
			throw new IllegalArgumentException(String.format("(%s, %s) outside of image bounds (%s, %s)", x, y, this.width, this.height));
		}
		this.checkAllocated();
		return this.pixels[x + y * this.width];
	}

	public void setPixelRGBA(int x, int y, int color) {
		if (x < 0 || x >= this.width || y < 0 || y >= this.height) {
			throw new IllegalArgumentException(String.format("(%s, %s) outside of image bounds (%s, %s)", x, y, this.width, this.height));
		}
		this.checkAllocated();
		this.pixels[x + y * this.width] = color;
	}

	public int[] getPixelsRGBA() {
		this.checkAllocated();
		return this.pixels;
	}

	public byte getLuminanceOrAlpha(int x, int y) {
		return (byte) getA(this.getPixelRGBA(x, y));
	}

	public void blendPixel(int x, int y, int color) {
		int dst = this.getPixelRGBA(x, y);
		float srcA = getA(color) / 255.0F;
		float srcB = getB(color) / 255.0F;
		float srcG = getG(color) / 255.0F;
		float srcR = getR(color) / 255.0F;
		float dstA = getA(dst) / 255.0F;
		float dstB = getB(dst) / 255.0F;
		float dstG = getG(dst) / 255.0F;
		float dstR = getR(dst) / 255.0F;
		float inv = 1.0F - srcA;
		float a = srcA * srcA + dstA * inv;
		float b = srcB * srcA + dstB * inv;
		float g = srcG * srcA + dstG * inv;
		float r = srcR * srcA + dstR * inv;
		this.setPixelRGBA(x, y, combine(clampByte(a), clampByte(b), clampByte(g), clampByte(r)));
	}

	private static int clampByte(float value) {
		return Math.max(0, Math.min(255, (int) (value * 255.0F)));
	}

	public int[] makePixelArray() {
		this.checkAllocated();
		int[] result = new int[this.width * this.height];
		for (int i = 0; i < result.length; i++) {
			result[i] = swapRedBlue(this.pixels[i]);
		}
		return result;
	}

	public void upload(int level, int x, int y, boolean mipmap) {
		this.upload(level, x, y, 0, 0, this.width, this.height, false, mipmap);
	}

	public void upload(int level, int x, int y, int skipX, int skipY, int width, int height, boolean mipmap, boolean autoClose) {
		this.upload(level, x, y, skipX, skipY, width, height, false, false, mipmap, autoClose);
	}

	public void upload(int level, int x, int y, int skipX, int skipY, int width, int height, boolean blur, boolean clamp, boolean mipmap, boolean autoClose) {
		RenderSystem.assertThread(RenderSystem::isOnRenderThreadOrInit);
		this.checkAllocated();
		setFilter(blur, mipmap);
		setClamp(clamp);
		IntBuffer data = transfer(this.pixels.length);
		data.put(this.pixels);
		data.flip();
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, width == this.width ? 0 : this.width);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, skipX);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, skipY);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
		GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, level, x, y, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
		if (autoClose) {
			this.close();
		}
	}

	private static IntBuffer transfer(int size) {
		if (transferBuffer == null || transferBuffer.capacity() < size) {
			transferBuffer = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
		}
		transferBuffer.clear();
		return transferBuffer;
	}

	private static void setClamp(boolean clamp) {
		int wrap = clamp ? GL12.GL_CLAMP_TO_EDGE : GL11.GL_REPEAT;
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
		GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
	}

	private static void setFilter(boolean blur, boolean mipmap) {
		if (blur) {
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
		} else {
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
			GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
		}
	}

	public void downloadTexture(int level, boolean opaque) {
		RenderSystem.assertThread(RenderSystem::isOnRenderThread);
		this.checkAllocated();
		IntBuffer data = transfer(this.pixels.length);
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
		GL11.glGetTexImage(GL11.GL_TEXTURE_2D, level, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
		data.get(this.pixels);
		if (opaque) {
			for (int i = 0; i < this.pixels.length; i++) {
				this.pixels[i] |= 0xFF000000;
			}
		}
	}

	public void writeToFile(File file) throws IOException {
		this.writeToFile(file.toPath());
	}

	public void writeToFile(Path path) throws IOException {
		try (OutputStream out = Files.newOutputStream(path)) {
			if (!ImageIO.write(this.toBufferedImage(), "png", out)) {
				throw new IOException("Could not write image to " + path);
			}
		}
	}

	public byte[] asByteArray() throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		if (!ImageIO.write(this.toBufferedImage(), "png", out)) {
			throw new IOException("Could not write image to byte array");
		}
		return out.toByteArray();
	}

	public void copyFrom(NativeImage image) {
		this.checkAllocated();
		image.checkAllocated();
		if (this.width == image.width) {
			System.arraycopy(image.pixels, 0, this.pixels, 0, Math.min(this.pixels.length, image.pixels.length));
		} else {
			int w = Math.min(this.width, image.width);
			int h = Math.min(this.height, image.height);
			for (int row = 0; row < h; row++) {
				System.arraycopy(image.pixels, row * image.width, this.pixels, row * this.width, w);
			}
		}
	}

	public void fillRect(int x, int y, int width, int height, int color) {
		for (int row = y; row < y + height; row++) {
			for (int col = x; col < x + width; col++) {
				this.setPixelRGBA(col, row, color);
			}
		}
	}

	public void copyRect(int x, int y, int dx, int dy, int width, int height, boolean flipX, boolean flipY) {
		for (int row = 0; row < height; row++) {
			for (int col = 0; col < width; col++) {
				int tx = flipX ? width - 1 - col : col;
				int ty = flipY ? height - 1 - row : row;
				this.setPixelRGBA(x + dx + tx, y + dy + ty, this.getPixelRGBA(x + col, y + row));
			}
		}
	}

	public void flipY() {
		this.checkAllocated();
		int[] row = new int[this.width];
		for (int y = 0; y < this.height / 2; y++) {
			int top = y * this.width;
			int bottom = (this.height - 1 - y) * this.width;
			System.arraycopy(this.pixels, top, row, 0, this.width);
			System.arraycopy(this.pixels, bottom, this.pixels, top, this.width);
			System.arraycopy(row, 0, this.pixels, bottom, this.width);
		}
	}

	public void resizeSubRectTo(int x, int y, int width, int height, NativeImage target) {
		this.checkAllocated();
		BufferedImage source = this.toBufferedImage().getSubimage(x, y, width, height);
		BufferedImage scaled = new BufferedImage(target.width, target.height, BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D graphics = scaled.createGraphics();
		graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		graphics.drawImage(source, 0, 0, target.width, target.height, null);
		graphics.dispose();
		target.copyFrom(fromBufferedImage(scaled));
	}

	public void untrack() {
	}

	public static int getA(int color) {
		return color >> 24 & 0xFF;
	}

	public static int getR(int color) {
		return color & 0xFF;
	}

	public static int getG(int color) {
		return color >> 8 & 0xFF;
	}

	public static int getB(int color) {
		return color >> 16 & 0xFF;
	}

	public static int combine(int a, int b, int g, int r) {
		return (a & 0xFF) << 24 | (b & 0xFF) << 16 | (g & 0xFF) << 8 | r & 0xFF;
	}

	public enum Format {
		RGBA(4, GL11.GL_RGBA, true, 24),
		RGB(3, GL11.GL_RGB, false, 255),
		LUMINANCE_ALPHA(2, GL11.GL_LUMINANCE_ALPHA, true, 8),
		LUMINANCE(1, GL11.GL_LUMINANCE, false, 255);

		private final int components;
		private final int glFormat;
		private final boolean hasAlpha;
		private final int alphaOffset;

		Format(int components, int glFormat, boolean hasAlpha, int alphaOffset) {
			this.components = components;
			this.glFormat = glFormat;
			this.hasAlpha = hasAlpha;
			this.alphaOffset = alphaOffset;
		}

		public int components() {
			return this.components;
		}

		public int glFormat() {
			return this.glFormat;
		}

		public boolean hasAlpha() {
			return this.hasAlpha;
		}

		public int alphaOffset() {
			return this.alphaOffset;
		}
	}

	public enum InternalGlFormat {
		RGBA(GL11.GL_RGBA),
		RGB(GL11.GL_RGB),
		LUMINANCE_ALPHA(GL11.GL_LUMINANCE_ALPHA),
		LUMINANCE(GL11.GL_LUMINANCE),
		INTENSITY(GL11.GL_INTENSITY);

		private final int glFormat;

		InternalGlFormat(int glFormat) {
			this.glFormat = glFormat;
		}

		public int glFormat() {
			return this.glFormat;
		}
	}
}
