package com.mamiyaotaru.voxelmap.legacy;

import java.nio.FloatBuffer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

public final class RenderSystem {
	private static final FloatBuffer MATRIX_BUFFER = GLAllocation.createDirectFloatBuffer(16);
	private static final FloatBuffer LIGHT_BUFFER = GLAllocation.createDirectFloatBuffer(4);

	private RenderSystem() {
	}

	public static boolean isOnRenderThread() {
		return Legacy.isClientThread();
	}

	public static boolean isOnRenderThreadOrInit() {
		return isOnRenderThread();
	}

	public static boolean isOnGameThread() {
		return isOnRenderThread();
	}

	public static void assertThread(Supplier<Boolean> supplier) {
		if (!supplier.get()) {
			throw new IllegalStateException("Rendersystem called from wrong thread");
		}
	}

	public static void recordRenderCall(Runnable call) {
		Legacy.addScheduledTask(call);
	}

	public static void disableAlphaTest() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableAlpha();
	}

	public static void enableAlphaTest() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableAlpha();
	}

	public static void alphaFunc(int func, float ref) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.alphaFunc(func, ref);
	}

	public static void defaultAlphaFunc() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
	}

	public static void enableLighting() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableLighting();
	}

	public static void disableLighting() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableLighting();
	}

	public static void enableColorMaterial() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableColorMaterial();
	}

	public static void disableColorMaterial() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableColorMaterial();
	}

	public static void enableDepthTest() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableDepth();
	}

	public static void disableDepthTest() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableDepth();
	}

	public static void enableScissor(int x, int y, int width, int height) {
		GlStateManager._enableScissorTest();
		GlStateManager._scissorBox(x, y, width, height);
	}

	public static void disableScissor() {
		GlStateManager._disableScissorTest();
	}

	public static void depthFunc(int func) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.depthFunc(func);
	}

	public static void depthMask(boolean flag) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.depthMask(flag);
	}

	public static void enableBlend() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableBlend();
	}

	public static void disableBlend() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableBlend();
	}

	public static void blendFunc(int source, int dest) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.blendFunc(source, dest);
	}

	public static void blendFuncSeparate(int source, int dest, int sourceAlpha, int destAlpha) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.tryBlendFuncSeparate(source, dest, sourceAlpha, destAlpha);
	}

	public static void defaultBlendFunc() {
		blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
	}

	public static void enableFog() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableFog();
	}

	public static void disableFog() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableFog();
	}

	public static void enableCull() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableCull();
	}

	public static void disableCull() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableCull();
	}

	public static void enablePolygonOffset() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enablePolygonOffset();
	}

	public static void disablePolygonOffset() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disablePolygonOffset();
	}

	public static void polygonOffset(float factor, float units) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.doPolygonOffset(factor, units);
	}

	public static void activeTexture(int texture) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.setActiveTexture(texture);
	}

	public static void enableTexture() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableTexture2D();
	}

	public static void disableTexture() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableTexture2D();
	}

	public static void texParameter(int target, int name, int value) {
		org.lwjgl.opengl.GL11.glTexParameteri(target, name, value);
	}

	public static void deleteTexture(int texture) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.deleteTexture(texture);
	}

	public static void bindTexture(int texture) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.bindTexture(texture);
	}

	public static void shadeModel(int mode) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.shadeModel(mode);
	}

	public static void enableRescaleNormal() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableRescaleNormal();
	}

	public static void disableRescaleNormal() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.disableRescaleNormal();
	}

	public static void viewport(int x, int y, int width, int height) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.viewport(x, y, width, height);
	}

	public static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.colorMask(red, green, blue, alpha);
	}

	public static void clearDepth(double depth) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.clearDepth(depth);
	}

	public static void clearColor(float red, float green, float blue, float alpha) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.clearColor(red, green, blue, alpha);
	}

	public static void clear(int mask, boolean checkError) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.clear(mask);
	}

	public static void matrixMode(int mode) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.matrixMode(mode);
	}

	public static void loadIdentity() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.loadIdentity();
	}

	public static void pushMatrix() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.pushMatrix();
	}

	public static void popMatrix() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.popMatrix();
	}

	public static void ortho(double left, double right, double bottom, double top, double zNear, double zFar) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.ortho(left, right, bottom, top, zNear, zFar);
	}

	public static void rotatef(float angle, float x, float y, float z) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.rotate(angle, x, y, z);
	}

	public static void scalef(float x, float y, float z) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.scale(x, y, z);
	}

	public static void scaled(double x, double y, double z) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.scale(x, y, z);
	}

	public static void translatef(float x, float y, float z) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.translate(x, y, z);
	}

	public static void translated(double x, double y, double z) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.translate(x, y, z);
	}

	public static void multMatrix(Matrix4f matrix) {
		MATRIX_BUFFER.clear();
		matrix.store(MATRIX_BUFFER);
		MATRIX_BUFFER.rewind();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.multMatrix(MATRIX_BUFFER);
	}

	public static void color4f(float red, float green, float blue, float alpha) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.color(red, green, blue, alpha);
	}

	public static void color3f(float red, float green, float blue) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.color(red, green, blue);
	}

	public static void clearCurrentColor() {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.resetColor();
	}

	public static void drawArrays(int mode, int first, int count) {
		org.lwjgl.opengl.GL11.glDrawArrays(mode, first, count);
	}

	public static void lineWidth(float width) {
		org.lwjgl.opengl.GL11.glLineWidth(width);
	}

	public static void pixelStore(int name, int value) {
		org.lwjgl.opengl.GL11.glPixelStorei(name, value);
	}

	public static int maxSupportedTextureSize() {
		return Minecraft.getGLMaximumTextureSize();
	}

	public static void setupLevelDiffuseLighting(Vector3f light0, Vector3f light1, Matrix4f matrix) {
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.pushMatrix();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.loadIdentity();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableLight(0);
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.enableLight(1);
		Vector4f direction0 = new Vector4f(light0);
		direction0.transform(matrix);
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT0, GL11.GL_POSITION, lightBuffer(direction0.x(), direction0.y(), direction0.z(), 0.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT0, GL11.GL_DIFFUSE, lightBuffer(0.6F, 0.6F, 0.6F, 1.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT0, GL11.GL_AMBIENT, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT0, GL11.GL_SPECULAR, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		Vector4f direction1 = new Vector4f(light1);
		direction1.transform(matrix);
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT1, GL11.GL_POSITION, lightBuffer(direction1.x(), direction1.y(), direction1.z(), 0.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT1, GL11.GL_DIFFUSE, lightBuffer(0.6F, 0.6F, 0.6F, 1.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT1, GL11.GL_AMBIENT, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		org.lwjgl.opengl.GL11.glLight(GL11.GL_LIGHT1, GL11.GL_SPECULAR, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.shadeModel(GL11.GL_FLAT);
		org.lwjgl.opengl.GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, lightBuffer(0.4F, 0.4F, 0.4F, 1.0F));
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.popMatrix();
	}

	public static void setupGuiFlatDiffuseLighting(Vector3f light0, Vector3f light1) {
		Matrix4f matrix = new Matrix4f();
		matrix.setIdentity();
		matrix.multiply(Matrix4f.createScaleMatrix(1.0F, -1.0F, 1.0F));
		matrix.multiply(Vector3f.YP.rotationDegrees(-22.5F));
		matrix.multiply(Vector3f.XP.rotationDegrees(135.0F));
		setupLevelDiffuseLighting(light0, light1, matrix);
	}

	public static void setupGui3DDiffuseLighting(Vector3f light0, Vector3f light1) {
		Matrix4f matrix = new Matrix4f();
		matrix.setIdentity();
		matrix.multiply(Vector3f.YP.rotationDegrees(62.0F));
		matrix.multiply(Vector3f.XP.rotationDegrees(185.5F));
		matrix.multiply(Matrix4f.createScaleMatrix(1.0F, -1.0F, 1.0F));
		matrix.multiply(Vector3f.YP.rotationDegrees(-22.5F));
		matrix.multiply(Vector3f.XP.rotationDegrees(135.0F));
		setupLevelDiffuseLighting(light0, light1, matrix);
	}

	private static FloatBuffer lightBuffer(float a, float b, float c, float d) {
		LIGHT_BUFFER.clear();
		LIGHT_BUFFER.put(a).put(b).put(c).put(d);
		LIGHT_BUFFER.flip();
		return LIGHT_BUFFER;
	}

	public static void glMultiTexCoord2f(int texture, float u, float v) {
		OpenGlHelper.setLightmapTextureCoords(texture, u, v);
	}

	public static Tesselator renderThreadTesselator() {
		return Tesselator.getInstance();
	}
}
