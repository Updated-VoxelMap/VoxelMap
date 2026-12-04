package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.Minecraft;

public final class LightTexture {
	public static final int FULL_BRIGHT = 15728880;
	public static final int FULL_SKY = 15728640;
	public static final int FULL_BLOCK = 240;

	private LightTexture() {
	}

	public static void turnOnLightLayer() {
		Minecraft.getMinecraft().entityRenderer.enableLightmap(0.0);
	}

	public static void turnOffLightLayer() {
		Minecraft.getMinecraft().entityRenderer.disableLightmap(0.0);
	}

	public static int pack(int block, int sky) {
		return block << 4 | sky << 20;
	}

	public static int block(int packed) {
		return packed >> 4 & 65535;
	}

	public static int sky(int packed) {
		return packed >> 20 & 65535;
	}
}
