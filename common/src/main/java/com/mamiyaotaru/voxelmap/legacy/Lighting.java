package com.mamiyaotaru.voxelmap.legacy;

public final class Lighting {
	private static final Vector3f DIFFUSE_LIGHT_0 = normalized(new Vector3f(0.2F, 1.0F, -0.7F));
	private static final Vector3f DIFFUSE_LIGHT_1 = normalized(new Vector3f(-0.2F, 1.0F, 0.7F));
	private static final Vector3f NETHER_DIFFUSE_LIGHT_0 = normalized(new Vector3f(0.2F, 1.0F, -0.7F));
	private static final Vector3f NETHER_DIFFUSE_LIGHT_1 = normalized(new Vector3f(-0.2F, -1.0F, 0.7F));

	private Lighting() {
	}

	private static Vector3f normalized(Vector3f vector) {
		vector.normalize();
		return vector;
	}

	public static void turnBackOn() {
		RenderSystem.enableLighting();
		RenderSystem.enableColorMaterial();
		com.mamiyaotaru.voxelmap.legacy.GlStateManager.colorMaterial(1032, 5634);
	}

	public static void turnOff() {
		RenderSystem.disableLighting();
		RenderSystem.disableColorMaterial();
	}

	public static void setupNetherLevel(Matrix4f matrix4f) {
		RenderSystem.setupLevelDiffuseLighting(NETHER_DIFFUSE_LIGHT_0, NETHER_DIFFUSE_LIGHT_1, matrix4f);
	}

	public static void setupLevel(Matrix4f matrix4f) {
		RenderSystem.setupLevelDiffuseLighting(DIFFUSE_LIGHT_0, DIFFUSE_LIGHT_1, matrix4f);
	}

	public static void setupForFlatItems() {
		RenderSystem.setupGuiFlatDiffuseLighting(DIFFUSE_LIGHT_0, DIFFUSE_LIGHT_1);
	}

	public static void setupFor3DItems() {
		RenderSystem.setupGui3DDiffuseLighting(DIFFUSE_LIGHT_0, DIFFUSE_LIGHT_1);
	}
}
