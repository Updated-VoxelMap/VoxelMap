package com.mamiyaotaru.voxelmap.rendering;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

@Desugar
public record GpuSampler(boolean repeat, boolean linearMin, boolean linearMag, boolean mipmaps) {
    private static final int[] PARAMETERS = {GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_TEXTURE_WRAP_S, GL11.GL_TEXTURE_WRAP_T};

    public static int[] save(int textureId) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        GlStateManager._bindTexture(textureId);
        int[] values = new int[PARAMETERS.length];
        for (int i = 0; i < PARAMETERS.length; i++) {
            values[i] = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, PARAMETERS[i]);
        }
        return values;
    }

    public static void restore(int textureId, int[] values) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        GlStateManager._bindTexture(textureId);
        for (int i = 0; i < PARAMETERS.length; i++) {
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, PARAMETERS[i], values[i]);
        }
    }

    public void apply(int textureId) {
        if (textureId < 0) {
            return;
        }
        RenderSystem.assertThread(RenderSystem::isOnRenderThreadOrInit);
        GlStateManager._bindTexture(textureId);
        int minFilter = mipmaps
                ? (linearMin ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_NEAREST_MIPMAP_LINEAR)
                : (linearMin ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, minFilter);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, linearMag ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        int wrap = repeat ? GL11.GL_REPEAT : GL12.GL_CLAMP_TO_EDGE;
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
    }
}
