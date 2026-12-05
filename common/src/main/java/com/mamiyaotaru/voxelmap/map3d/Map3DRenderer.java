package com.mamiyaotaru.voxelmap.map3d;

import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import com.mamiyaotaru.voxelmap.rendering.CachedProjectionMatrixBuffer;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import com.mamiyaotaru.voxelmap.rendering.ProjectionType;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapPipelines;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTarget;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

public final class Map3DRenderer implements AutoCloseable {
    private static final ResourceLocation WHITE = new ResourceLocation("voxelmap", "map3d/white");
    private static final ResourceLocation LIGHTMAP = new ResourceLocation("voxelmap", "map3d/lightmap");
    private final Minecraft minecraft = Minecraft.getInstance();
    private final Vector3f light0;
    private final Vector3f light1;
    private final CachedProjectionMatrixBuffer projection = CachedProjectionMatrixBuffer.orthographic("VoxelMap 3D Projection", 1.0F, 16384.0F, true);
    private final ConfiguredDynamicTexture white;
    private final ConfiguredDynamicTexture lightmap;
    private VoxelMapRenderTarget target;

    public Map3DRenderer() {
        this.light0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize();
        this.light1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();
        NativeImage image = new NativeImage(16, 16, false);
        image.fillRect(0, 0, 16, 16, 0xFFFFFFFF);
        this.white = new ConfiguredDynamicTexture(() -> "VoxelMap 3D White", image);
        this.minecraft.getTextureManager().register(WHITE, this.white);
        this.lightmap = new ConfiguredDynamicTexture(() -> "VoxelMap 3D Lightmap", new NativeImage(16, 16, false));
        this.minecraft.getTextureManager().register(LIGHTMAP, this.lightmap);
    }

    public VoxelMapRenderTarget render(int width, int height, Matrix4f view, boolean textured, int background, int[] lightmapColors, List<Map3DTileCache.Tile> tiles) {
        if (this.target == null || this.target.width != width || this.target.height != height) {
            if (this.target != null) {
                this.target.destroyBuffers();
            }
            this.target = new VoxelMapRenderTarget("VoxelMap 3D Target", true);
            this.target.createBuffers(width, height);
        }
        Matrix4f projectionMatrix = this.projection.getBuffer(width, height);
        RenderUtils.setupProjectionMatrix(projectionMatrix, ProjectionType.ORTHOGRAPHIC);
        RenderSystem.setShaderLights(JomlMath.toMojang(this.light0), JomlMath.toMojang(this.light1));
        int clear = 0xFF000000 | background & 0x00FFFFFF;
        AbstractTexture light = this.white;
        if (lightmapColors != null) {
            NativeImage pixels = this.lightmap.getPixels();
            for (int i = 0; i < 256; i++) {
                pixels.setPixelRGBA(i & 15, i >> 4, ARGB.toABGR(ARGB.fromABGR(lightmapColors[i]) | 0xFF000000));
            }
            this.lightmap.upload();
            light = this.lightmap;
        }
        int maxIndexCount = 0;
        for (Map3DTileCache.Tile tile : tiles) {
            maxIndexCount = Math.max(maxIndexCount, tile.indexCount());
        }
        this.target.begin(clear, 1.0, true);
        try {
            if (maxIndexCount > 0) {
                ResourceLocation texture = textured ? TextureAtlas.LOCATION_BLOCKS : WHITE;
                AbstractTexture atlas = this.minecraft.getTextureManager().getTexture(texture);
                int[] atlasParameters = GpuSampler.save(atlas.getId());
                float fogStart = RenderSystem.getShaderFogStart();
                try {
                    new GpuSampler(false, false, false, textured).apply(atlas.getId());
                    RenderUtils.getSampler(true, false).apply(light.getId());
                    RenderSystem.setShaderFogStart(Float.MAX_VALUE);
                    VoxelMapPipelines.MAP_3D.setup(texture);
                    this.minecraft.gameRenderer.overlayTexture().setupOverlayColor();
                    RenderSystem.setShaderTexture(2, light.getId());
                    ShaderInstance shader = RenderSystem.getShader();
                    setDefaultUniforms(shader, view, projectionMatrix);
                    shader.apply();
                    BufferUploader.reset();
                    RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS, maxIndexCount);
                    for (Map3DTileCache.Tile tile : tiles) {
                        if (tile.buffer() != null && tile.solidIndexCount() > 0) {
                            drawRange(tile, indices, 0, tile.solidIndexCount(), maxIndexCount);
                        }
                    }
                    for (Map3DTileCache.Tile tile : tiles) {
                        if (tile.buffer() != null && tile.indexCount() > tile.solidIndexCount()) {
                            drawRange(tile, indices, tile.solidIndexCount(), tile.indexCount() - tile.solidIndexCount(), maxIndexCount);
                        }
                    }
                    DefaultVertexFormat.NEW_ENTITY.clearBufferState();
                    VertexBuffer.unbind();
                    VertexBuffer.unbindVertexArray();
                    BufferUploader.reset();
                    shader.clear();
                    this.minecraft.gameRenderer.overlayTexture().teardownOverlayColor();
                    VoxelMapPipelines.MAP_3D.clear();
                } finally {
                    GpuSampler.restore(atlas.getId(), atlasParameters);
                    RenderSystem.setShaderFogStart(fogStart);
                }
            }
        } finally {
            this.target.end();
        }
        RenderUtils.flushCmds();
        RenderUtils.restoreProjectionMatrix();
        return this.target;
    }

    private static void drawRange(Map3DTileCache.Tile tile, RenderSystem.AutoStorageIndexBuffer indices, int firstIndex, int indexCount, int maxIndexCount) {
        tile.buffer().bindVertexArray();
        tile.buffer().bind();
        tile.buffer().getFormat().setupBufferState();
        GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices.name());
        VertexFormat.IndexType type = indices.type();
        GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, type.asGLType, (long) firstIndex * type.bytes);
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
        this.minecraft.getTextureManager().release(WHITE);
        this.minecraft.getTextureManager().release(LIGHTMAP);
    }

    private void setDefaultUniforms(ShaderInstance shader, Matrix4f view, Matrix4f projection) {
        for (int i = 0; i < 12; i++) {
            shader.setSampler("Sampler" + i, RenderSystem.getShaderTexture(i));
        }
        if (shader.MODEL_VIEW_MATRIX != null) {
            shader.MODEL_VIEW_MATRIX.set(JomlMath.toMojang(view));
        }
        if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(JomlMath.toMojang(projection));
        }
        if (shader.INVERSE_VIEW_ROTATION_MATRIX != null) {
            shader.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
        }
        if (shader.COLOR_MODULATOR != null) {
            shader.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
        }
        if (shader.FOG_START != null) {
            shader.FOG_START.set(RenderSystem.getShaderFogStart());
        }
        if (shader.FOG_END != null) {
            shader.FOG_END.set(RenderSystem.getShaderFogEnd());
        }
        if (shader.FOG_COLOR != null) {
            shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
        }
        if (shader.FOG_SHAPE != null) {
            shader.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
        }
        if (shader.TEXTURE_MATRIX != null) {
            shader.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
        }
        if (shader.GAME_TIME != null) {
            shader.GAME_TIME.set(RenderSystem.getShaderGameTime());
        }
        if (shader.SCREEN_SIZE != null) {
            shader.SCREEN_SIZE.set((float) this.minecraft.getWindow().getWidth(), (float) this.minecraft.getWindow().getHeight());
        }
        RenderSystem.setupShaderLights(shader);
    }
}
