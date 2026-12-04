package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.renderer.Tessellator;

public final class WorldRenderer {
    static final WorldRenderer INSTANCE = new WorldRenderer();
    private int format;
    private double x;
    private double y;
    private double z;
    private double u;
    private double v;
    private int color;

    private WorldRenderer() {
    }

    public void begin(int mode, int format) {
        this.format = format;
        Tessellator.instance.startDrawing(mode);
    }

    public WorldRenderer pos(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public WorldRenderer tex(double u, double v) {
        this.u = u;
        this.v = v;
        return this;
    }

    public WorldRenderer color(int red, int green, int blue, int alpha) {
        this.color = (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255;
        return this;
    }

    public WorldRenderer color(float red, float green, float blue, float alpha) {
        return this.color((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F), (int) (alpha * 255.0F));
    }

    public void endVertex() {
        Tessellator tessellator = Tessellator.instance;
        if ((this.format & DefaultVertexFormats.POSITION_COLOR) != 0) {
            tessellator.setColorRGBA(this.color >> 16 & 255, this.color >> 8 & 255, this.color & 255, this.color >>> 24);
        }
        if ((this.format & DefaultVertexFormats.POSITION_TEX) != 0) {
            tessellator.addVertexWithUV(this.x, this.y, this.z, this.u, this.v);
        } else {
            tessellator.addVertex(this.x, this.y, this.z);
        }
    }
}
