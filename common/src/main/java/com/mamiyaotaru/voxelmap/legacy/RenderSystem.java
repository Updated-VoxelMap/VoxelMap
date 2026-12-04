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
		return Minecraft.getMinecraft().isCallingFromMinecraftThread();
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
		Minecraft.getMinecraft().addScheduledTask(call);
	}

	public static void disableAlphaTest() {
		net.minecraft.client.renderer.GlStateManager.disableAlpha();
	}

	public static void enableAlphaTest() {
		net.minecraft.client.renderer.GlStateManager.enableAlpha();
	}

	public static void alphaFunc(int func, float ref) {
		net.minecraft.client.renderer.GlStateManager.alphaFunc(func, ref);
	}

	public static void defaultAlphaFunc() {
		net.minecraft.client.renderer.GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
	}

	public static void enableLighting() {
		net.minecraft.client.renderer.GlStateManager.enableLighting();
	}

	public static void disableLighting() {
		net.minecraft.client.renderer.GlStateManager.disableLighting();
	}

	public static void enableColorMaterial() {
		net.minecraft.client.renderer.GlStateManager.enableColorMaterial();
	}

	public static void disableColorMaterial() {
		net.minecraft.client.renderer.GlStateManager.disableColorMaterial();
	}

	public static void enableDepthTest() {
		net.minecraft.client.renderer.GlStateManager.enableDepth();
	}

	public static void disableDepthTest() {
		net.minecraft.client.renderer.GlStateManager.disableDepth();
	}

	public static void enableScissor(int x, int y, int width, int height) {
		GlStateManager._enableScissorTest();
		GlStateManager._scissorBox(x, y, width, height);
	}

	public static void disableScissor() {
		GlStateManager._disableScissorTest();
	}

	public static void depthFunc(int func) {
		net.minecraft.client.renderer.GlStateManager.depthFunc(func);
	}

	public static void depthMask(boolean flag) {
		net.minecraft.client.renderer.GlStateManager.depthMask(flag);
	}

	public static void enableBlend() {
		net.minecraft.client.renderer.GlStateManager.enableBlend();
	}

	public static void disableBlend() {
		net.minecraft.client.renderer.GlStateManager.disableBlend();
	}

	public static void blendFunc(GlStateManager.SourceFactor source, GlStateManager.DestFactor dest) {
		net.minecraft.client.renderer.GlStateManager.blendFunc(source.value, dest.value);
	}

	public static void blendFunc(int source, int dest) {
		net.minecraft.client.renderer.GlStateManager.blendFunc(source, dest);
	}

	public static void blendFuncSeparate(GlStateManager.SourceFactor source, GlStateManager.DestFactor dest, GlStateManager.SourceFactor sourceAlpha, GlStateManager.DestFactor destAlpha) {
		net.minecraft.client.renderer.GlStateManager.tryBlendFuncSeparate(source.value, dest.value, sourceAlpha.value, destAlpha.value);
	}

	public static void blendFuncSeparate(int source, int dest, int sourceAlpha, int destAlpha) {
		net.minecraft.client.renderer.GlStateManager.tryBlendFuncSeparate(source, dest, sourceAlpha, destAlpha);
	}

	public static void defaultBlendFunc() {
		blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
	}

	public static void enableFog() {
		net.minecraft.client.renderer.GlStateManager.enableFog();
	}

	public static void disableFog() {
		net.minecraft.client.renderer.GlStateManager.disableFog();
	}

	public static void enableCull() {
		net.minecraft.client.renderer.GlStateManager.enableCull();
	}

	public static void disableCull() {
		net.minecraft.client.renderer.GlStateManager.disableCull();
	}

	public static void enablePolygonOffset() {
		net.minecraft.client.renderer.GlStateManager.enablePolygonOffset();
	}

	public static void disablePolygonOffset() {
		net.minecraft.client.renderer.GlStateManager.disablePolygonOffset();
	}

	public static void polygonOffset(float factor, float units) {
		net.minecraft.client.renderer.GlStateManager.doPolygonOffset(factor, units);
	}

	public static void activeTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.setActiveTexture(texture);
	}

	public static void enableTexture() {
		net.minecraft.client.renderer.GlStateManager.enableTexture2D();
	}

	public static void disableTexture() {
		net.minecraft.client.renderer.GlStateManager.disableTexture2D();
	}

	public static void texParameter(int target, int name, int value) {
		net.minecraft.client.renderer.GlStateManager.glTexParameteri(target, name, value);
	}

	public static void deleteTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.deleteTexture(texture);
	}

	public static void bindTexture(int texture) {
		net.minecraft.client.renderer.GlStateManager.bindTexture(texture);
	}

	public static void shadeModel(int mode) {
		net.minecraft.client.renderer.GlStateManager.shadeModel(mode);
	}

	public static void enableRescaleNormal() {
		net.minecraft.client.renderer.GlStateManager.enableRescaleNormal();
	}

	public static void disableRescaleNormal() {
		net.minecraft.client.renderer.GlStateManager.disableRescaleNormal();
	}

	public static void viewport(int x, int y, int width, int height) {
		net.minecraft.client.renderer.GlStateManager.viewport(x, y, width, height);
	}

	public static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		net.minecraft.client.renderer.GlStateManager.colorMask(red, green, blue, alpha);
	}

	public static void clearDepth(double depth) {
		net.minecraft.client.renderer.GlStateManager.clearDepth(depth);
	}

	public static void clearColor(float red, float green, float blue, float alpha) {
		net.minecraft.client.renderer.GlStateManager.clearColor(red, green, blue, alpha);
	}

	public static void clear(int mask, boolean checkError) {
		net.minecraft.client.renderer.GlStateManager.clear(mask);
	}

	public static void matrixMode(int mode) {
		net.minecraft.client.renderer.GlStateManager.matrixMode(mode);
	}

	public static void loadIdentity() {
		net.minecraft.client.renderer.GlStateManager.loadIdentity();
	}

	public static void pushMatrix() {
		net.minecraft.client.renderer.GlStateManager.pushMatrix();
	}

	public static void popMatrix() {
		net.minecraft.client.renderer.GlStateManager.popMatrix();
	}

	public static void ortho(double left, double right, double bottom, double top, double zNear, double zFar) {
		net.minecraft.client.renderer.GlStateManager.ortho(left, right, bottom, top, zNear, zFar);
	}

	public static void rotatef(float angle, float x, float y, float z) {
		net.minecraft.client.renderer.GlStateManager.rotate(angle, x, y, z);
	}

	public static void scalef(float x, float y, float z) {
		net.minecraft.client.renderer.GlStateManager.scale(x, y, z);
	}

	public static void scaled(double x, double y, double z) {
		net.minecraft.client.renderer.GlStateManager.scale(x, y, z);
	}

	public static void translatef(float x, float y, float z) {
		net.minecraft.client.renderer.GlStateManager.translate(x, y, z);
	}

	public static void translated(double x, double y, double z) {
		net.minecraft.client.renderer.GlStateManager.translate(x, y, z);
	}

	public static void multMatrix(Matrix4f matrix) {
		MATRIX_BUFFER.clear();
		matrix.store(MATRIX_BUFFER);
		MATRIX_BUFFER.rewind();
		net.minecraft.client.renderer.GlStateManager.multMatrix(MATRIX_BUFFER);
	}

	public static void color4f(float red, float green, float blue, float alpha) {
		net.minecraft.client.renderer.GlStateManager.color(red, green, blue, alpha);
	}

	public static void color3f(float red, float green, float blue) {
		net.minecraft.client.renderer.GlStateManager.color(red, green, blue);
	}

	public static void clearCurrentColor() {
		net.minecraft.client.renderer.GlStateManager.resetColor();
	}

	public static void drawArrays(int mode, int first, int count) {
		net.minecraft.client.renderer.GlStateManager.glDrawArrays(mode, first, count);
	}

	public static void lineWidth(float width) {
		net.minecraft.client.renderer.GlStateManager.glLineWidth(width);
	}

	public static void pixelStore(int name, int value) {
		net.minecraft.client.renderer.GlStateManager.glPixelStorei(name, value);
	}

	public static int maxSupportedTextureSize() {
		return Minecraft.getGLMaximumTextureSize();
	}

	public static void setupLevelDiffuseLighting(Vector3f light0, Vector3f light1, Matrix4f matrix) {
		net.minecraft.client.renderer.GlStateManager.pushMatrix();
		net.minecraft.client.renderer.GlStateManager.loadIdentity();
		net.minecraft.client.renderer.GlStateManager.enableLight(0);
		net.minecraft.client.renderer.GlStateManager.enableLight(1);
		Vector4f direction0 = new Vector4f(light0);
		direction0.transform(matrix);
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT0, GL11.GL_POSITION, lightBuffer(direction0.x(), direction0.y(), direction0.z(), 0.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT0, GL11.GL_DIFFUSE, lightBuffer(0.6F, 0.6F, 0.6F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT0, GL11.GL_AMBIENT, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT0, GL11.GL_SPECULAR, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		Vector4f direction1 = new Vector4f(light1);
		direction1.transform(matrix);
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT1, GL11.GL_POSITION, lightBuffer(direction1.x(), direction1.y(), direction1.z(), 0.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT1, GL11.GL_DIFFUSE, lightBuffer(0.6F, 0.6F, 0.6F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT1, GL11.GL_AMBIENT, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.glLight(GL11.GL_LIGHT1, GL11.GL_SPECULAR, lightBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.shadeModel(GL11.GL_FLAT);
		net.minecraft.client.renderer.GlStateManager.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, lightBuffer(0.4F, 0.4F, 0.4F, 1.0F));
		net.minecraft.client.renderer.GlStateManager.popMatrix();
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
