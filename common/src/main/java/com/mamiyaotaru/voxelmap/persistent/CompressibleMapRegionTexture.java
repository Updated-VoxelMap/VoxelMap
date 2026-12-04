package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.util.ARGB;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.util.ColorUtils;
import com.mamiyaotaru.voxelmap.util.CompressionUtils;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import com.mamiyaotaru.voxelmap.rendering.GpuSampler;
import com.mamiyaotaru.voxelmap.textures.MipmapGenerator;
import com.mamiyaotaru.voxelmap.textures.MipmapStrategy;
import com.mamiyaotaru.voxelmap.legacy.TextureUtil;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import java.util.UUID;
import java.util.zip.DataFormatException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;
import org.apache.logging.log4j.Level;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class CompressibleMapRegionTexture extends AbstractTexture {
    private final static int MIP_LEVELS = 7;

    private NativeImage pixels;
    private NativeImage[] pixelsMipmapped;

    private final boolean compressNotDelete;
    private final ResourceLocation location = new ResourceLocation(VoxelConstants.MOD_ID, "mapimage/" + UUID.randomUUID());

    private final GpuSampler samplerSmall;
    private final GpuSampler samplerLarge;
    private GpuSampler sampler;
    private GpuSampler appliedSampler;
    private boolean allocated;

    private byte[] bytes;

    private final ResourceLocation fogLocation = new ResourceLocation(VoxelConstants.MOD_ID, "mapfog/" + UUID.randomUUID());
    private NativeImage pendingFog;
    private boolean fogChanged;
    private ResourceLocation fogTexture;

    public CompressibleMapRegionTexture() {
        this.compressNotDelete = VoxelConstants.getVoxelMapInstance().getPersistentMapOptions().outputImages;

        this.pixels = new NativeImage(CachedRegion.REGION_WIDTH, CachedRegion.REGION_WIDTH, true);
        this.samplerSmall = new GpuSampler(false, true, true, true);
        this.samplerLarge = new GpuSampler(false, true, false, true);
        this.sampler = samplerLarge;
    }

    public NativeImage getData() {
        if (pixels == null) {
            this.decompress();
        }
        return pixels;
    }

    public ResourceLocation getTextureLocation(float zoom) {
        if (zoom < 2) {
            this.sampler = samplerSmall;
        } else {
            this.sampler = samplerLarge;
        }
        if (this.allocated && this.sampler != this.appliedSampler) {
            this.sampler.apply(getId());
            this.appliedSampler = this.sampler;
        }
        return this.allocated ? this.location : null;
    }

    public void deleteTexture() {
        if (!RenderSystem.isOnRenderThread()) {
            VoxelConstants.getLogger().log(Level.WARN, "Texture unload call from wrong thread", new Exception());
            return;
        }
        if (this.allocated) {
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), location);
            this.allocated = false;
        }
        Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), fogLocation);
        this.fogTexture = null;
        close();
    }

    public void uploadToTexture() {
        if (!RenderSystem.isOnRenderThread()) {
            VoxelConstants.getLogger().log(Level.WARN, "Texture upload call from wrong thread", new Exception());
            return;
        }

        if (pixels == null) {
            this.decompress();
        }

        if (!this.allocated) {
            TextureUtil.prepareImage(getId(), MIP_LEVELS, this.pixels.getWidth(), this.pixels.getHeight());
            this.allocated = true;

            Minecraft.getMinecraft().getTextureManager().loadTexture(location, this);
        }

        if (pixelsMipmapped == null) {
            this.generateMipmaps();
        }
        this.bind();
        for (int i = 0; i < pixelsMipmapped.length; i++) {
            this.pixelsMipmapped[i].upload(i, 0, 0, false);
        }
        this.sampler.apply(getId());
        this.appliedSampler = this.sampler;

        if (this.fogChanged) {
            this.fogChanged = false;
            this.fogTexture = FogMask.register(this.fogLocation, this.pendingFog);
            this.pendingFog = null;
        }

        this.compress();
    }

    public synchronized void setRGB(int x, int y, int color) {
        if (pixels == null) {
            this.decompress();
        }
        if (pixels != null) {
            pixels.setPixelRGBA(x, y, ARGB.toABGR(color >>> 24 == 0 ? 0 : ColorUtils.premultiplyWithAlpha(color)));
        }
    }

    public synchronized void setFog(NativeImage mask) {
        if (this.pendingFog != null) {
            this.pendingFog.close();
        }
        this.pendingFog = mask;
        this.fogChanged = true;
    }

    public ResourceLocation getFogLocation() {
        return this.allocated ? this.fogTexture : null;
    }

    private synchronized void compress() {
        if (pixels != null) {
            clearMipmaps();
            if (this.pixels != null) {
                if (this.compressNotDelete) {
                    byte[] is = new byte[this.pixels.getHeight() * this.pixels.getWidth() * 4];
                    ByteBuffer.wrap(is).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(this.pixels.getPixelsRGBA());
                    this.bytes = CompressionUtils.compress(is);
                }
                this.pixels.close();
                this.pixels = null;
            }
        }
    }

    public synchronized void generateMipmaps() {
        if (pixels == null) return;
        clearMipmaps();
        pixelsMipmapped = MipmapGenerator.generateMipLevels(location, new NativeImage[]{pixels}, MIP_LEVELS, MipmapStrategy.MEAN, 0.0F);
    }

    private synchronized void decompress() {
        if (pixels == null) {
            this.pixels = new NativeImage(CachedRegion.REGION_WIDTH, CachedRegion.REGION_WIDTH, true);
            if (this.compressNotDelete && this.bytes != null) {
                try {
                    byte[] is = CompressionUtils.decompress(this.bytes);
                    if (is.length != this.pixels.getHeight() * this.pixels.getWidth() * 4) {
                        throw new RuntimeException("Invalid image size, expected " + (this.pixels.getHeight() * this.pixels.getWidth() * 4) + ", got " + is.length);
                    }
                    this.bytes = null;
                    ByteBuffer.wrap(is).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(this.pixels.getPixelsRGBA());
                } catch (DataFormatException ignored) {
                }
            }
        }
    }

    private void clearMipmaps() {
        if (pixelsMipmapped != null) {
            for (int i = 1; i < pixelsMipmapped.length; i++) { // first is original
                pixelsMipmapped[i].close();
            }
            pixelsMipmapped = null;
        }
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) {
    }

    public int getId() {
        return this.getGlTextureId();
    }

    public void bind() {
        com.mamiyaotaru.voxelmap.legacy.GlStateManager.bindTexture(this.getId());
    }

    public synchronized void close() {
        clearMipmaps();
        if (this.pixels != null) {
            this.pixels.close();
            this.pixels = null;
        }
        if (this.pendingFog != null) {
            this.pendingFog.close();
            this.pendingFog = null;
        }
        this.deleteGlTexture();
    }
}
