package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.textures.AllocatedTexture;
import com.mamiyaotaru.voxelmap.legacy.RenderTarget;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class VoxelMapRenderTarget extends RenderTarget {
    private static final GpuSampler DEFAULT_SAMPLER = new GpuSampler(true, true, true, false);
    public final ResourceLocation textureId;
    private AllocatedTexture texture;
    private int[] previousState;

    public VoxelMapRenderTarget(String name, boolean useDepth) {
        super(1, 1, useDepth, Minecraft.isRunningOnMac);
        textureId = new ResourceLocation(VoxelConstants.MOD_ID, "render_target/" + UUID.randomUUID());
    }

    public ResourceLocation getTextureLocation() {
        return textureId;
    }

    public AbstractTexture getTexture() {
        return texture;
    }

    public void createBuffers(int width, int height) {
        createBuffers(width, height, Minecraft.isRunningOnMac);
    }

    public void resize(int width, int height) {
        resize(width, height, Minecraft.isRunningOnMac);
    }

    @Override
    public void resize(int width, int height, boolean clearError) {
        if (textureId == null) {
            return;
        }
        int framebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        RenderUtils.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        super.resize(width, height, clearError);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
    }

    @Override
    public void createBuffers(int width, int height, boolean clearError) {
        if (textureId == null) {
            return;
        }
        int framebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        RenderUtils.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        super.createBuffers(width, height, clearError);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        texture = new AllocatedTexture(getColorTextureId());
        texture.setSampler(DEFAULT_SAMPLER);
        Minecraft.getMinecraft().getTextureManager().loadTexture(textureId, texture);
    }

    @Override
    public void destroyBuffers() {
        int framebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int ownFramebuffer = frameBufferId;
        super.destroyBuffers();
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer == ownFramebuffer ? 0 : framebuffer);
        if (texture != null) {
            texture = null;
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), textureId);
        }
    }

    public void begin(int clearColor, double clearDepth, boolean clear) {
        previousState = RenderUtils.beginTarget(this, clear ? clearColor : null, clearDepth);
    }

    public void end() {
        RenderUtils.endTarget(previousState);
        previousState = null;
    }
}
