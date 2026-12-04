package com.mamiyaotaru.voxelmap.legacy;

public final class Tessellator {
    private static final Tessellator INSTANCE = new Tessellator();

    private Tessellator() {
    }

    public static Tessellator getInstance() {
        return INSTANCE;
    }

    public WorldRenderer getWorldRenderer() {
        return WorldRenderer.INSTANCE;
    }

    public void draw() {
        net.minecraft.client.renderer.Tessellator.instance.draw();
    }
}
