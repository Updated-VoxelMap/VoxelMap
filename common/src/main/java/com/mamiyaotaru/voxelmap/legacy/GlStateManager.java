package com.mamiyaotaru.voxelmap.legacy;

import java.nio.IntBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

public final class GlStateManager {
	private GlStateManager() {
	}

	public static void _bindTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.bindTexture(texture);
	}

	public static void _texParameter(int target, int name, int value) {
		net.minecraft.client.renderer.GlStateManager.glTexParameteri(target, name, value);
	}

	public static void _texParameter(int target, int name, float value) {
		net.minecraft.client.renderer.GlStateManager.glTexParameterf(target, name, value);
	}

	public static int _getTexLevelParameter(int target, int level, int name) {
		return net.minecraft.client.renderer.GlStateManager.glGetTexLevelParameteri(target, level, name);
	}

	public static void _texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, IntBuffer pixels) {
		net.minecraft.client.renderer.GlStateManager.glTexImage2D(target, level, internalFormat, width, height, border, format, type, pixels);
	}

	public static void _glBindFramebuffer(int target, int framebuffer) {
		OpenGlHelper.glBindFramebuffer(target, framebuffer);
	}

	public static int glGenFramebuffers() {
		return OpenGlHelper.glGenFramebuffers();
	}

	public static void _glDeleteFramebuffers(int framebuffer) {
		OpenGlHelper.glDeleteFramebuffers(framebuffer);
	}

	public static void _glFramebufferTexture2D(int target, int attachment, int texTarget, int texture, int level) {
		OpenGlHelper.glFramebufferTexture2D(target, attachment, texTarget, texture, level);
	}

	public static int glCheckFramebufferStatus(int target) {
		return OpenGlHelper.glCheckFramebufferStatus(target);
	}

	public static void _viewport(int x, int y, int width, int height) {
		net.minecraft.client.renderer.GlStateManager.viewport(x, y, width, height);
	}

	public static void _scissorBox(int x, int y, int width, int height) {
		GL11.glScissor(x, y, width, height);
	}

	public static void _enableScissorTest() {
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
	}

	public static void _disableScissorTest() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	public static void _activeTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.setActiveTexture(texture);
	}

	public static void _enableTexture() {
		net.minecraft.client.renderer.GlStateManager.enableTexture2D();
	}

	public static void _disableTexture() {
		net.minecraft.client.renderer.GlStateManager.disableTexture2D();
	}

	public static void _depthMask(boolean flag) {
		net.minecraft.client.renderer.GlStateManager.depthMask(flag);
	}

	public static void _colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		net.minecraft.client.renderer.GlStateManager.colorMask(red, green, blue, alpha);
	}

	public static void _enableDepthTest() {
		net.minecraft.client.renderer.GlStateManager.enableDepth();
	}

	public static void _disableDepthTest() {
		net.minecraft.client.renderer.GlStateManager.disableDepth();
	}

	public static void _enableBlend() {
		net.minecraft.client.renderer.GlStateManager.enableBlend();
	}

	public static void _disableBlend() {
		net.minecraft.client.renderer.GlStateManager.disableBlend();
	}

	public static void _blendFuncSeparate(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
		net.minecraft.client.renderer.GlStateManager.tryBlendFuncSeparate(srcColor, dstColor, srcAlpha, dstAlpha);
	}

	public static void _clearColor(float red, float green, float blue, float alpha) {
		net.minecraft.client.renderer.GlStateManager.clearColor(red, green, blue, alpha);
	}

	public static void _clearDepth(double depth) {
		net.minecraft.client.renderer.GlStateManager.clearDepth(depth);
	}

	public static void _clear(int mask, boolean checkError) {
		net.minecraft.client.renderer.GlStateManager.clear(mask);
	}

	public static int _genTexture() {
		return net.minecraft.client.renderer.GlStateManager.generateTexture();
	}

	public static void _deleteTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.deleteTexture(texture);
	}

	public enum SourceFactor {
		CONSTANT_ALPHA(32771),
		CONSTANT_COLOR(32769),
		DST_ALPHA(772),
		DST_COLOR(774),
		ONE(1),
		ONE_MINUS_CONSTANT_ALPHA(32772),
		ONE_MINUS_CONSTANT_COLOR(32770),
		ONE_MINUS_DST_ALPHA(773),
		ONE_MINUS_DST_COLOR(775),
		ONE_MINUS_SRC_ALPHA(771),
		ONE_MINUS_SRC_COLOR(769),
		SRC_ALPHA(770),
		SRC_ALPHA_SATURATE(776),
		SRC_COLOR(768),
		ZERO(0);

		public final int value;

		SourceFactor(int value) {
			this.value = value;
		}
	}

	public enum DestFactor {
		CONSTANT_ALPHA(32771),
		CONSTANT_COLOR(32769),
		DST_ALPHA(772),
		DST_COLOR(774),
		ONE(1),
		ONE_MINUS_CONSTANT_ALPHA(32772),
		ONE_MINUS_CONSTANT_COLOR(32770),
		ONE_MINUS_DST_ALPHA(773),
		ONE_MINUS_DST_COLOR(775),
		ONE_MINUS_SRC_ALPHA(771),
		ONE_MINUS_SRC_COLOR(769),
		SRC_ALPHA(770),
		SRC_COLOR(768),
		ZERO(0);

		public final int value;

		DestFactor(int value) {
			this.value = value;
		}
	}
}
