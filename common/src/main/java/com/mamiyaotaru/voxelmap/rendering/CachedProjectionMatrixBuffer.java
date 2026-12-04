package com.mamiyaotaru.voxelmap.rendering;

import org.joml.Matrix4f;

public class CachedProjectionMatrixBuffer {
    public static CachedProjectionMatrixBuffer perspective(String name, float zNear, float zFar, float fov) {
        return new CachedProjectionMatrixBuffer(false, zNear, zFar, false, fov);
    }

    public static CachedProjectionMatrixBuffer orthographic(String name, float zNear, float zFar, boolean invertY) {
        return new CachedProjectionMatrixBuffer(true, zNear, zFar, invertY, 0.0F);
    }

    private final boolean orthographic;
    private final float zNear;
    private final float zFar;
    private final boolean invertY;
    private final float fov;
    private final Matrix4f matrix = new Matrix4f();
    private float width = -1.0F;
    private float height = -1.0F;

    private CachedProjectionMatrixBuffer(boolean orthographic, float zNear, float zFar, boolean invertY, float fov) {
        this.orthographic = orthographic;
        this.zNear = zNear;
        this.zFar = zFar;
        this.invertY = invertY;
        this.fov = fov;
    }

    public Matrix4f getBuffer(float width, float height) {
        if (width != this.width || height != this.height) {
            this.width = width;
            this.height = height;
            if (orthographic) {
                matrix.setOrtho(0.0F, width, invertY ? height : 0.0F, invertY ? 0.0F : height, zNear, zFar);
            } else {
                matrix.setPerspective(fov * (float) (Math.PI / 180.0), (float) (int) width / (int) height, zNear, zFar);
            }
        }
        return new Matrix4f(matrix);
    }
}
