package com.mamiyaotaru.voxelmap.rendering;


import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.legacy.RenderTarget;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.Window;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.IntBuffer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4fc;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class RenderUtils {
    private static final Matrix4fStack MATRIX_STACK = new Matrix4fStack(16);
    private static final VoxelMapRenderTarget FULLSCREEN_TARGET = new VoxelMapRenderTarget("VoxelMap Fullscreen Target", true);

    // Mod Compatibility
    private static boolean hasIrisShaders;
    private static Field iris_isRenderingLevel;

    private static boolean hasVulkanMod;
    private static Method vk_getRenderer;
    private static Method vk_flushCmds;

    public static void init() {
        FULLSCREEN_TARGET.createBuffers(getFramebufferWidth(), getFramebufferHeight());

        hasIrisShaders = false;
        for (String immediateStateClass : new String[]{"net.irisshaders.iris.vertices.ImmediateState", "net.coderbot.iris.vertices.ImmediateState"}) {
            try {
                Class<?> immediateState = Class.forName(immediateStateClass);
                iris_isRenderingLevel = immediateState.getField("isRenderingLevel");
                hasIrisShaders = true;
                break;
            } catch (Exception ignored) {
            }
        }

        try {
            Class<?> renderer = Class.forName("net.vulkanmod.vulkan.Renderer");
            vk_getRenderer = renderer.getMethod("getInstance");
            vk_flushCmds = renderer.getMethod("flushCmds");
            hasVulkanMod = true;
        } catch (Exception ignored) {
            hasVulkanMod = false;
        }
    }
    public static void glGetIntegerv(int name, int[] values) {
        IntBuffer buffer = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(name, buffer);
        buffer.get(values);
    }

    public static int getFramebufferWidth() {
        return Math.max(1, Window.get().getWidth());
    }

    public static int getFramebufferHeight() {
        return Math.max(1, Window.get().getHeight());
    }

    public static int getScreenWidth() {
        return Math.max(1, Window.get().getScreenWidth());
    }

    public static int getScreenHeight() {
        return Math.max(1, Window.get().getScreenHeight());
    }

    public static float getGuiWidth() {
        return (float) (getFramebufferWidth() / Window.get().getGuiScale());
    }

    public static float getGuiHeight() {
        return (float) (getFramebufferHeight() / Window.get().getGuiScale());
    }

    public static float getRetinaScaleX() {
        return (float) getFramebufferWidth() / getScreenWidth();
    }

    public static float getRetinaScaleY() {
        return (float) getFramebufferHeight() / getScreenHeight();
    }

    public static Matrix4fStack getMatrixStack() {
        return MATRIX_STACK;
    }

    public static int toArgb(Vector4fc color) {
        return ARGB.colorFromFloat(color.w(), color.x(), color.y(), color.z());
    }

    public static boolean hasFlippedV() {
        return !hasVulkanMod; // Returns true if the renderer uses flipped textures
    }

    public static void blitToScreen(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, int color) {
        float v0 = RenderUtils.hasFlippedV() ? 1.0F : 0.0F;
        float v1 = RenderUtils.hasFlippedV() ? 0.0F : 1.0F;
        VoxelMapGuiGraphics.blitFloat(graphics, RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, texture, x, y, width, height, 0.0F, 1.0F, v0, v1, color);
    }

    public static ITextureObject getTexture(ResourceLocation location) {
        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        ITextureObject texture = textureManager.getTexture(location);
        if (texture == null) {
            texture = new SimpleTexture(location);
            textureManager.loadTexture(location, texture);
        }
        return textureManager.getTexture(location);
    }

    public static GpuSampler getSampler(boolean linear, boolean repeat) {
        return getSampler(linear, repeat, false);
    }

    public static GpuSampler getSampler(boolean linear, boolean repeat, boolean mipmaps) {
        return new GpuSampler(repeat, linear, linear, mipmaps);
    }


    public static int[] beginTarget(RenderTarget target, Integer clearColor, double clearDepth) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        int[] previous = new int[10];
        previous[0] = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        previous[5] = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST) ? 1 : 0;
        int[] scissor = new int[4];
        RenderUtils.glGetIntegerv(GL11.GL_SCISSOR_BOX, scissor);
        System.arraycopy(scissor, 0, previous, 6, 4);
        RenderSystem.disableScissor();
        int[] viewport = new int[4];
        RenderUtils.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        System.arraycopy(viewport, 0, previous, 1, 4);
        target.bindWrite(true);
        if (clearColor != null) {
            int color = clearColor;
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.clearColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
            int mask = GL11.GL_COLOR_BUFFER_BIT;
            if (target.useDepth) {
                RenderSystem.clearDepth(clearDepth);
                mask |= GL11.GL_DEPTH_BUFFER_BIT;
            }
            RenderSystem.clear(mask, Minecraft.IS_RUNNING_ON_MAC);
        }
        return previous;
    }

    public static void endTarget(int[] previous) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous[0]);
        RenderSystem.viewport(previous[1], previous[2], previous[3], previous[4]);
        GlStateManager._scissorBox(previous[6], previous[7], previous[8], previous[9]);
        if (previous[5] != 0) {
            GlStateManager._enableScissorTest();
        } else {
            GlStateManager._disableScissorTest();
        }
    }

    public static SubmitPass createSubmitPass(String name, VoxelMapRenderTarget target, Vector4fc colorClear, double depthClear) {
        return new SubmitPass(name, target, colorClear, depthClear);
    }

    public static void flushCmds() {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        if (hasVulkanMod) {
            try {
                vk_flushCmds.invoke(vk_getRenderer.invoke(null));
            } catch (Exception e) {
                VoxelConstants.getLogger().warn("Failed to flush VulkanMod commands!", e);
            }
        }
    }

    public static boolean setShaderRendering(boolean flag) {
        if (hasIrisShaders) {
            try {
                boolean previous = iris_isRenderingLevel.getBoolean(null);
                iris_isRenderingLevel.setBoolean(null, flag);
                return previous;
            } catch (Exception e) {
                VoxelConstants.getLogger().warn("Failed to set Iris rendering level!", e);
                return false;
            }
        }
        // Todo: Check OptiFine compatibility
        return false;
    }

    public static VoxelMapRenderTarget getFullscreenTarget() {
        int width = getFramebufferWidth();
        int height = getFramebufferHeight();
        if (FULLSCREEN_TARGET.width != width || FULLSCREEN_TARGET.height != height) {
            FULLSCREEN_TARGET.resize(width, height);
        }
        return FULLSCREEN_TARGET;
    }

    public static void setupProjectionMatrix(Matrix4f matrix, ProjectionType type) {
        setupProjectionMatrix(matrix, type, 0.0F);
    }

    public static void setupProjectionMatrix(Matrix4f matrix, ProjectionType type, float initialDepth) {
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.translatef(0.0F, 0.0F, initialDepth);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(JomlMath.toMojang(matrix));
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
    }

    public static void restoreProjectionMatrix() {
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    public static void readTextureContentsToBufferedImage(VoxelMapRenderTarget target, Consumer<BufferedImage> resultConsumer) {
        readTextureContentsToBufferedImage(target.getColorTextureId(), resultConsumer);
    }

    public static void readTextureContentsToBufferedImage(int textureId, Consumer<BufferedImage> resultConsumer) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        GlStateManager._bindTexture(textureId);
        int width = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_4BYTE_ABGR);
        try (NativeImage nativeImage = new NativeImage(width, height, false)) {
            GlStateManager._bindTexture(textureId);
            nativeImage.downloadTexture(0, false);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setRGB(x, y, ARGB.fromABGR(nativeImage.getPixelRGBA(x, y)));
                }
            }
        }
        resultConsumer.accept(image);
    }
}
