package com.mamiyaotaru.voxelmap.map3d;

import com.mamiyaotaru.voxelmap.rendering.CachedProjectionMatrixBuffer;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapPipelines;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTarget;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.textures.VoxelMapDynamicTexture;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class Map3DRenderer implements AutoCloseable {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("voxelmap", "map3d/white");
    private static final Identifier LIGHTMAP = Identifier.fromNamespaceAndPath("voxelmap", "map3d/lightmap");
    private final Minecraft minecraft = Minecraft.getInstance();
    private final GpuBuffer lightingBuffer;
    private final CachedProjectionMatrixBuffer projection = CachedProjectionMatrixBuffer.orthographic("VoxelMap 3D Projection", 1.0F, 16384.0F, true);
    private final ConfiguredDynamicTexture white;
    private final VoxelMapDynamicTexture lightmap;
    private VoxelMapRenderTarget target;

    public Map3DRenderer() {
        Vector3f light0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize();
        Vector3f light1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();
        this.lightingBuffer = RenderSystem.getDevice().createBuffer(() -> "VoxelMap 3D Lighting", GpuBuffer.USAGE_UNIFORM + GpuBuffer.USAGE_COPY_DST, Lighting.UBO_SIZE);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.onStack(stack, Lighting.UBO_SIZE).putVec3(light0).putVec3(light1).get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.lightingBuffer.slice(), data);
        }
        NativeImage image = new NativeImage(1, 1, false);
        image.setPixel(0, 0, 0xFFFFFFFF);
        this.white = new ConfiguredDynamicTexture(() -> "VoxelMap 3D White", image);
        this.white.register(WHITE);
        this.lightmap = new VoxelMapDynamicTexture(() -> "VoxelMap 3D Lightmap", new NativeImage(16, 16, false));
        this.lightmap.register(LIGHTMAP);
    }

    public VoxelMapRenderTarget render(int width, int height, Matrix4f view, boolean textured, int background, int[] lightmapColors, List<Map3DTileCache.Tile> tiles) {
        if (this.target == null || this.target.width != width || this.target.height != height) {
            if (this.target != null) {
                this.target.destroyBuffers();
            }
            this.target = new VoxelMapRenderTarget("VoxelMap 3D Target", GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            this.target.createBuffers(width, height);
        }
        RenderUtils.setupProjectionMatrix(this.projection.getBuffer(width, height), ProjectionType.ORTHOGRAPHIC);
        RenderSystem.setShaderLights(this.lightingBuffer.slice());
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(view, new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());
        Vector4f clear = new Vector4f(ARGB.redFloat(background), ARGB.greenFloat(background), ARGB.blueFloat(background), 1.0F);
        TextureHandle light = this.white;
        if (lightmapColors != null) {
            NativeImage pixels = this.lightmap.getPixels();
            for (int i = 0; i < 256; i++) {
                pixels.setPixel(i & 15, i >> 4, ARGB.fromABGR(lightmapColors[i]) | 0xFF000000);
            }
            this.lightmap.upload();
            light = this.lightmap;
        }
        try (RenderPass pass = RenderUtils.createRenderPass("VoxelMap 3D", this.target, clear, 0.0)) {
            int maxIndexCount = 0;
            for (Map3DTileCache.Tile tile : tiles) {
                maxIndexCount = Math.max(maxIndexCount, tile.indexCount());
            }
            if (maxIndexCount > 0) {
                RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                GpuBuffer indexBuffer = indices.getBuffer(maxIndexCount);
                pass.setPipeline(RenderSystem.getCompiledPipeline(VoxelMapPipelines.MAP_3D, pass.activeSubpass()));
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transforms);
                TextureHandle texture = textured ? this.minecraft.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS) : this.white;
                pass.setUniform("Sampler0", texture.textureView(), RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.NEAREST, textured));
                pass.setUniform("Sampler1", this.minecraft.gameRenderer.overlayTexture().getTextureView(), RenderUtils.getSampler(true, false));
                pass.setUniform("Sampler2", light.textureView(), RenderUtils.getSampler(true, false));
                pass.setIndexBuffer(indexBuffer, indices.type());
                for (Map3DTileCache.Tile tile : tiles) {
                    if (tile.buffer() != null && tile.solidIndexCount() > 0) {
                        pass.setVertexBuffer(0, tile.buffer().slice());
                        pass.drawIndexed(tile.solidIndexCount(), 1, 0, 0, 0);
                    }
                }
                for (Map3DTileCache.Tile tile : tiles) {
                    if (tile.buffer() != null && tile.indexCount() > tile.solidIndexCount()) {
                        pass.setVertexBuffer(0, tile.buffer().slice());
                        pass.drawIndexed(tile.indexCount() - tile.solidIndexCount(), 1, tile.solidIndexCount(), 0, 0);
                    }
                }
            }
        }
        RenderUtils.flushCmds();
        RenderUtils.restoreProjectionMatrix();
        return this.target;
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
        this.lightingBuffer.close();
        this.white.unregister();
        this.white.close();
        this.lightmap.unregister();
        this.lightmap.close();
    }
}
