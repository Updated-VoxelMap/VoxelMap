package com.mamiyaotaru.voxelmap.legacy;

import java.nio.IntBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public final class GlStateManager {
	private GlStateManager() {
	}

	public static void _bindTexture(int texture) {
		GlStateManager.bindTexture(texture);
	}

	public static void _texParameter(int target, int name, int value) {
		org.lwjgl.opengl.GL11.glTexParameteri(target, name, value);
	}

	public static void _texParameter(int target, int name, float value) {
		org.lwjgl.opengl.GL11.glTexParameterf(target, name, value);
	}

	public static int _getTexLevelParameter(int target, int level, int name) {
		return org.lwjgl.opengl.GL11.glGetTexLevelParameteri(target, level, name);
	}

	public static void _texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, IntBuffer pixels) {
		org.lwjgl.opengl.GL11.glTexImage2D(target, level, internalFormat, width, height, border, format, type, pixels);
	}

	public static void _glBindFramebuffer(int target, int framebuffer) {
		OpenGlHelper.func_153171_g(target, framebuffer);
	}

	public static int glGenFramebuffers() {
		return OpenGlHelper.func_153165_e();
	}

	public static void _glDeleteFramebuffers(int framebuffer) {
		OpenGlHelper.func_153174_h(framebuffer);
	}

	public static void _glFramebufferTexture2D(int target, int attachment, int texTarget, int texture, int level) {
		OpenGlHelper.func_153188_a(target, attachment, texTarget, texture, level);
	}

	public static int glCheckFramebufferStatus(int target) {
		return OpenGlHelper.func_153167_i(target);
	}

	public static void _viewport(int x, int y, int width, int height) {
		GlStateManager.viewport(x, y, width, height);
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
		GlStateManager.setActiveTexture(texture);
	}

	public static void _enableTexture() {
		GlStateManager.enableTexture2D();
	}

	public static void _disableTexture() {
		GlStateManager.disableTexture2D();
	}

	public static void _depthMask(boolean flag) {
		GlStateManager.depthMask(flag);
	}

	public static void _colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		GlStateManager.colorMask(red, green, blue, alpha);
	}

	public static void _enableDepthTest() {
		GlStateManager.enableDepth();
	}

	public static void _disableDepthTest() {
		GlStateManager.disableDepth();
	}

	public static void _enableBlend() {
		GlStateManager.enableBlend();
	}

	public static void _disableBlend() {
		GlStateManager.disableBlend();
	}

	public static void _blendFuncSeparate(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
		GlStateManager.tryBlendFuncSeparate(srcColor, dstColor, srcAlpha, dstAlpha);
	}

	public static void _clearColor(float red, float green, float blue, float alpha) {
		GlStateManager.clearColor(red, green, blue, alpha);
	}

	public static void _clearDepth(double depth) {
		GlStateManager.clearDepth(depth);
	}

	public static void _clear(int mask, boolean checkError) {
		GlStateManager.clear(mask);
	}

	public static int _genTexture() {
		return GlStateManager.generateTexture();
	}

	public static void _deleteTexture(int texture) {
		GlStateManager.deleteTexture(texture);
	}

	public static void pushMatrix() {
		GL11.glPushMatrix();
	}

	public static void popMatrix() {
		GL11.glPopMatrix();
	}

	public static void matrixMode(int mode) {
		GL11.glMatrixMode(mode);
	}

	public static void loadIdentity() {
		GL11.glLoadIdentity();
	}

	public static void ortho(double left, double right, double bottom, double top, double zNear, double zFar) {
		GL11.glOrtho(left, right, bottom, top, zNear, zFar);
	}

	public static void multMatrix(java.nio.FloatBuffer matrix) {
		GL11.glMultMatrix(matrix);
	}

	public static void translate(float x, float y, float z) {
		GL11.glTranslatef(x, y, z);
	}

	public static void translate(double x, double y, double z) {
		GL11.glTranslated(x, y, z);
	}

	public static void scale(float x, float y, float z) {
		GL11.glScalef(x, y, z);
	}

	public static void scale(double x, double y, double z) {
		GL11.glScaled(x, y, z);
	}

	public static void rotate(float angle, float x, float y, float z) {
		GL11.glRotatef(angle, x, y, z);
	}

	public static void color(float red, float green, float blue, float alpha) {
		GL11.glColor4f(red, green, blue, alpha);
	}

	public static void color(float red, float green, float blue) {
		GL11.glColor4f(red, green, blue, 1.0F);
	}

	public static void resetColor() {
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static void enableTexture2D() {
		GL11.glEnable(GL11.GL_TEXTURE_2D);
	}

	public static void disableTexture2D() {
		GL11.glDisable(GL11.GL_TEXTURE_2D);
	}

	public static void bindTexture(int texture) {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
	}

	public static int generateTexture() {
		return GL11.glGenTextures();
	}

	public static void deleteTexture(int texture) {
		GL11.glDeleteTextures(texture);
	}

	public static void setActiveTexture(int texture) {
		OpenGlHelper.setActiveTexture(texture);
	}

	public static void enableBlend() {
		GL11.glEnable(GL11.GL_BLEND);
	}

	public static void disableBlend() {
		GL11.glDisable(GL11.GL_BLEND);
	}

	public static void blendFunc(int src, int dst) {
		GL11.glBlendFunc(src, dst);
	}

	public static void tryBlendFuncSeparate(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
		OpenGlHelper.glBlendFunc(srcColor, dstColor, srcAlpha, dstAlpha);
	}

	public static void enableDepth() {
		GL11.glEnable(GL11.GL_DEPTH_TEST);
	}

	public static void disableDepth() {
		GL11.glDisable(GL11.GL_DEPTH_TEST);
	}

	public static void depthFunc(int func) {
		GL11.glDepthFunc(func);
	}

	public static void depthMask(boolean flag) {
		GL11.glDepthMask(flag);
	}

	public static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		GL11.glColorMask(red, green, blue, alpha);
	}

	public static void enableAlpha() {
		GL11.glEnable(GL11.GL_ALPHA_TEST);
	}

	public static void disableAlpha() {
		GL11.glDisable(GL11.GL_ALPHA_TEST);
	}

	public static void alphaFunc(int func, float ref) {
		GL11.glAlphaFunc(func, ref);
	}

	public static void enableCull() {
		GL11.glEnable(GL11.GL_CULL_FACE);
	}

	public static void disableCull() {
		GL11.glDisable(GL11.GL_CULL_FACE);
	}

	public static void enableLighting() {
		GL11.glEnable(GL11.GL_LIGHTING);
	}

	public static void disableLighting() {
		GL11.glDisable(GL11.GL_LIGHTING);
	}

	public static void enableLight(int light) {
		GL11.glEnable(GL11.GL_LIGHT0 + light);
	}

	public static void disableLight(int light) {
		GL11.glDisable(GL11.GL_LIGHT0 + light);
	}

	public static void enableColorMaterial() {
		GL11.glEnable(GL11.GL_COLOR_MATERIAL);
	}

	public static void disableColorMaterial() {
		GL11.glDisable(GL11.GL_COLOR_MATERIAL);
	}

	public static void colorMaterial(int face, int mode) {
		GL11.glColorMaterial(face, mode);
	}

	public static void enableRescaleNormal() {
		GL11.glEnable(GL12.GL_RESCALE_NORMAL);
	}

	public static void disableRescaleNormal() {
		GL11.glDisable(GL12.GL_RESCALE_NORMAL);
	}

	public static void enableFog() {
		GL11.glEnable(GL11.GL_FOG);
	}

	public static void disableFog() {
		GL11.glDisable(GL11.GL_FOG);
	}

	public static void enablePolygonOffset() {
		GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
	}

	public static void disablePolygonOffset() {
		GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
	}

	public static void doPolygonOffset(float factor, float units) {
		GL11.glPolygonOffset(factor, units);
	}

	public static void enableColorLogic() {
		GL11.glEnable(GL11.GL_COLOR_LOGIC_OP);
	}

	public static void disableColorLogic() {
		GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
	}

	public static void colorLogicOp(int opcode) {
		GL11.glLogicOp(opcode);
	}

	public static void shadeModel(int mode) {
		GL11.glShadeModel(mode);
	}

	public static void viewport(int x, int y, int width, int height) {
		GL11.glViewport(x, y, width, height);
	}

	public static void clear(int mask) {
		GL11.glClear(mask);
	}

	public static void clearColor(float red, float green, float blue, float alpha) {
		GL11.glClearColor(red, green, blue, alpha);
	}

	public static void clearDepth(double depth) {
		GL11.glClearDepth(depth);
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
