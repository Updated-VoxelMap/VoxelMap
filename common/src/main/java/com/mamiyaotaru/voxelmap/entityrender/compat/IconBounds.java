package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.minecraft.util.Mth;

final class IconBounds {
    private static final float MIN_ICON_SIZE = 6.0F / 16.0F;
    private static final float MAX_ICON_SIZE = 12.0F / 16.0F;

    private IconBounds() {
    }

    static boolean renderScaled(PoseStack matrix, VertexConsumer buffer, BiConsumer<PoseStack, VertexConsumer> render) {
        BoundsConsumer bounds = new BoundsConsumer();
        render.accept(new PoseStack(), bounds);
        if (bounds.isEmpty()) {
            return false;
        }

        float size = Math.max(bounds.maxX - bounds.minX, bounds.maxY - bounds.minY);
        float scale = Mth.clamp(size, MIN_ICON_SIZE, MAX_ICON_SIZE) / size;

        matrix.pushPose();
        matrix.scale(scale, scale, scale);
        matrix.translate(-(bounds.minX + bounds.maxX) / 2.0F, -(bounds.minY + bounds.maxY) / 2.0F, -(bounds.minZ + bounds.maxZ) / 2.0F);
        render.accept(matrix, buffer);
        matrix.popPose();
        return true;
    }

    private static final class BoundsConsumer implements VertexConsumer {
        private float minX = Float.POSITIVE_INFINITY;
        private float minY = Float.POSITIVE_INFINITY;
        private float minZ = Float.POSITIVE_INFINITY;
        private float maxX = Float.NEGATIVE_INFINITY;
        private float maxY = Float.NEGATIVE_INFINITY;
        private float maxZ = Float.NEGATIVE_INFINITY;

        boolean isEmpty() {
            return minX > maxX || minY > maxY;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            minX = Math.min(minX, (float) x);
            minY = Math.min(minY, (float) y);
            minZ = Math.min(minZ, (float) z);
            maxX = Math.max(maxX, (float) x);
            maxY = Math.max(maxY, (float) y);
            maxZ = Math.max(maxZ, (float) z);
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
