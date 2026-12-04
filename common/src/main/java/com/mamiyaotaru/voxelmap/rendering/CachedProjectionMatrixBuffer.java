package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.CachedPerspectiveProjectionMatrixBuffer;

public class CachedProjectionMatrixBuffer {
    public static CachedProjectionMatrixBuffer perspective(String name, float zNear, float zFar, float fov) {
        return new CachedProjectionMatrixBuffer(null, new CachedPerspectiveProjectionMatrixBuffer(name, zNear, zFar), fov);
    }

    public static CachedProjectionMatrixBuffer orthographic(String name, float zNear, float zFar, boolean invertY) {
        return new CachedProjectionMatrixBuffer(new CachedOrthoProjectionMatrixBuffer(name, zNear, zFar, invertY), null, 0.0F);
    }

    private final CachedOrthoProjectionMatrixBuffer orthographic;
    private final CachedPerspectiveProjectionMatrixBuffer perspective;
    private final float fov;

    private CachedProjectionMatrixBuffer(CachedOrthoProjectionMatrixBuffer orthographic, CachedPerspectiveProjectionMatrixBuffer perspective, float fov) {
        this.orthographic = orthographic;
        this.perspective = perspective;
        this.fov = fov;
    }

    public GpuBufferSlice getBuffer(float width, float height) {
        if (orthographic != null) {
            return orthographic.getBuffer(width, height);
        }
        return perspective.getBuffer((int) width, (int) height, fov);
    }
}
