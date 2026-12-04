package com.mamiyaotaru.voxelmap.legacy;

public final class OverlayTexture {
	public static final int NO_WHITE_U = 0;
	public static final int RED_OVERLAY_V = 3;
	public static final int WHITE_OVERLAY_V = 10;
	public static final int NO_OVERLAY = pack(0, 10);

	private OverlayTexture() {
	}

	public static void setupOverlayColor() {
	}

	public static void teardownOverlayColor() {
	}

	public static int u(float f) {
		return (int) (f * 15.0F);
	}

	public static int v(boolean bl) {
		return bl ? 3 : 10;
	}

	public static int pack(int i, int j) {
		return i | j << 16;
	}

	public static int pack(float f, boolean bl) {
		return pack(u(f), v(bl));
	}
}
