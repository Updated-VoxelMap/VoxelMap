package com.mamiyaotaru.voxelmap.util;

import net.minecraft.util.MathHelper;

public final class ARGB {
    private ARGB() {
    }

    public static int alpha(int color) {
        return color >>> 24;
    }

    public static int red(int color) {
        return color >> 16 & 0xFF;
    }

    public static int green(int color) {
        return color >> 8 & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }

    public static float alphaFloat(int color) {
        return from8BitChannel(alpha(color));
    }

    public static float redFloat(int color) {
        return from8BitChannel(red(color));
    }

    public static float greenFloat(int color) {
        return from8BitChannel(green(color));
    }

    public static float blueFloat(int color) {
        return from8BitChannel(blue(color));
    }

    public static int color(int alpha, int red, int green, int blue) {
        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    public static int colorFromFloat(float alpha, float red, float green, float blue) {
        return color(as8BitChannel(alpha), as8BitChannel(red), as8BitChannel(green), as8BitChannel(blue));
    }

    public static int black(float alpha) {
        return as8BitChannel(alpha) << 24;
    }

    public static int multiply(int color1, int color2) {
        if (color1 == -1) {
            return color2;
        }
        return color2 == -1 ? color1 : color(alpha(color1) * alpha(color2) / 255, red(color1) * red(color2) / 255, green(color1) * green(color2) / 255, blue(color1) * blue(color2) / 255);
    }

    public static int scaleRGB(int color, float scale) {
        return color(alpha(color), MathHelper.clamp_int((int) (red(color) * scale), 0, 255), MathHelper.clamp_int((int) (green(color) * scale), 0, 255), MathHelper.clamp_int((int) (blue(color) * scale), 0, 255));
    }

    public static int toABGR(int color) {
        return color & 0xFF00FF00 | (color & 0xFF0000) >> 16 | (color & 0xFF) << 16;
    }

    public static int fromABGR(int color) {
        return toABGR(color);
    }

    private static final short[] SRGB_TO_LINEAR = new short[256];
    private static final byte[] LINEAR_TO_SRGB = new byte[1024];

    static {
        for (int i = 0; i < SRGB_TO_LINEAR.length; i++) {
            float value = i / 255.0F;
            SRGB_TO_LINEAR[i] = (short) Math.round((value >= 0.04045F ? (float) Math.pow((value + 0.055) / 1.055, 2.4) : value / 12.92F) * 1023.0F);
        }
        for (int i = 0; i < LINEAR_TO_SRGB.length; i++) {
            float value = i / 1023.0F;
            LINEAR_TO_SRGB[i] = (byte) Math.round((value >= 0.0031308F ? (float) (1.055 * Math.pow(value, 0.4166666666666667) - 0.055) : 12.92F * value) * 255.0F);
        }
    }

    public static int meanLinear(int color1, int color2, int color3, int color4) {
        return color((alpha(color1) + alpha(color2) + alpha(color3) + alpha(color4)) / 4,
                linearChannelMean(red(color1), red(color2), red(color3), red(color4)),
                linearChannelMean(green(color1), green(color2), green(color3), green(color4)),
                linearChannelMean(blue(color1), blue(color2), blue(color3), blue(color4)));
    }

    private static int linearChannelMean(int a, int b, int c, int d) {
        return LINEAR_TO_SRGB[(SRGB_TO_LINEAR[a] + SRGB_TO_LINEAR[b] + SRGB_TO_LINEAR[c] + SRGB_TO_LINEAR[d]) / 4] & 0xFF;
    }

    public static int as8BitChannel(float value) {
        return MathHelper.floor_float(value * 255.0F);
    }

    public static float from8BitChannel(int value) {
        return value / 255.0F;
    }
}
