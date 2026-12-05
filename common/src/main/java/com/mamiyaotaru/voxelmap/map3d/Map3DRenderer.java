package com.mamiyaotaru.voxelmap.map3d;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import com.mamiyaotaru.voxelmap.rendering.CachedProjectionMatrixBuffer;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import com.mamiyaotaru.voxelmap.rendering.ProjectionType;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapPipelines;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTarget;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import com.mamiyaotaru.voxelmap.legacy.LightTexture;
import com.mamiyaotaru.voxelmap.legacy.OverlayTexture;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormat;
import com.mamiyaotaru.voxelmap.legacy.VertexBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class Map3DRenderer implements AutoCloseable {
    private static final ResourceLocation WHITE = new ResourceLocation("voxelmap", "map3d/white");
    private static final ResourceLocation LIGHTMAP = new ResourceLocation("voxelmap", "map3d/lightmap");
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final CachedProjectionMatrixBuffer projection = CachedProjectionMatrixBuffer.orthographic("VoxelMap 3D Projection", 1.0F, 16384.0F, true);
    private final ConfiguredDynamicTexture white;
    private final ConfiguredDynamicTexture lightmap;
    private VoxelMapRenderTarget target;

    public Map3DRenderer() {
        NativeImage image = new NativeImage(16, 16, false);
        image.fillRect(0, 0, 16, 16, 0xFFFFFFFF);
        this.white = new ConfiguredDynamicTexture(() -> "VoxelMap 3D White", image);
        this.minecraft.getTextureManager().loadTexture(WHITE, this.white);
        this.lightmap = new ConfiguredDynamicTexture(() -> "VoxelMap 3D Lightmap", new NativeImage(16, 16, false));
        this.minecraft.getTextureManager().loadTexture(LIGHTMAP, this.lightmap);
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
        int clear = 0xFF000000 | background & 0x00FFFFFF;
        ITextureObject light = this.white;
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
                ResourceLocation texture = textured ? TextureMap.locationBlocksTexture : WHITE;
                ITextureObject atlas = this.minecraft.getTextureManager().getTexture(texture);
                int[] atlasParameters = GpuSampler.save(atlas.getGlTextureId());
                boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
                try {
                    new GpuSampler(false, false, false, textured).apply(atlas.getGlTextureId());
                    RenderUtils.getSampler(true, false).apply(light.getGlTextureId());
                    RenderSystem.disableFog();
                    VoxelMapPipelines.MAP_3D.setup(texture);
                    com.mamiyaotaru.voxelmap.legacy.Matrix4f viewMatrix = JomlMath.toMojang(view);
                    OverlayTexture.setupOverlayColor();
                    LightTexture.turnOnLightLayer();
                    RenderSystem.activeTexture(OpenGlHelper.lightmapTexUnit);
                    RenderSystem.bindTexture(light.getGlTextureId());
                    RenderSystem.activeTexture(OpenGlHelper.defaultTexUnit);
                    RenderSystem.pushMatrix();
                    RenderSystem.loadIdentity();
                    RenderSystem.multMatrix(viewMatrix);
                    for (Map3DTileCache.Tile tile : tiles) {
                        if (tile.buffer() != null && tile.solidIndexCount() > 0) {
                            drawRange(tile, 0, tile.solidIndexCount());
                        }
                    }
                    for (Map3DTileCache.Tile tile : tiles) {
                        if (tile.buffer() != null && tile.indexCount() > tile.solidIndexCount()) {
                            drawRange(tile, tile.solidIndexCount(), tile.indexCount() - tile.solidIndexCount());
                        }
                    }
                    RenderSystem.popMatrix();
                    DefaultVertexFormat.NEW_ENTITY.clearBufferState();
                    VertexBuffer.unbind();
                    LightTexture.turnOffLightLayer();
                    OverlayTexture.teardownOverlayColor();
                    VoxelMapPipelines.MAP_3D.clear();
                } finally {
                    GpuSampler.restore(atlas.getGlTextureId(), atlasParameters);
                    if (fog) {
                        RenderSystem.enableFog();
                    }
                }
            }
        } finally {
            this.target.end();
        }
        RenderUtils.flushCmds();
        RenderUtils.restoreProjectionMatrix();
        return this.target;
    }

    private static void drawRange(Map3DTileCache.Tile tile, int firstIndex, int indexCount) {
        tile.buffer().bind();
        DefaultVertexFormat.NEW_ENTITY.setupBufferState(0L);
        RenderSystem.drawArrays(GL11.GL_QUADS, firstIndex / 6 * 4, indexCount / 6 * 4);
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
        Legacy.deleteTexture(this.minecraft.getTextureManager(), WHITE);
        Legacy.deleteTexture(this.minecraft.getTextureManager(), LIGHTMAP);
    }
}
