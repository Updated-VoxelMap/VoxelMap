package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.github.bsideup.jabel.Desugar;
import java.util.Arrays;
import net.minecraft.util.MathHelper;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnChunk;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRegion;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.util.BlockRepository;
import com.mamiyaotaru.voxelmap.util.BlockTintSource;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;

final class CaveSlice {
    private final Map<Long, Entry> textures = new HashMap<>();
    private final Set<Long> pending = new HashSet<>();
    private final Map<IBlockState, Integer> colors = new IdentityHashMap<>();
    private final MutableBlockPos colorPos = new MutableBlockPos(0, 64, 0);
    private final Map<Long, ResourceLocation> registered = new HashMap<>();
    private volatile boolean closed;

    @Desugar
    private record Entry(int y, ResourceLocation id, ResourceLocation fog, boolean empty) {
    }

    ResourceLocation texture(ColumnStore store, int regionX, int regionZ, int y) {
        this.closed = false;
        long key = (long) regionX << 32 | (regionZ & 0xFFFFFFFFL);
        Entry entry = this.textures.get(key);
        if ((entry == null || entry.y != y) && this.pending.add(key)) {
            ThreadManager.executorService.execute(() -> this.build(store, key, regionX, regionZ, y));
        }
        return entry == null || entry.empty ? null : entry.id;
    }

    ResourceLocation fog(int regionX, int regionZ) {
        Entry entry = this.textures.get((long) regionX << 32 | (regionZ & 0xFFFFFFFFL));
        return entry == null || entry.empty ? null : entry.fog;
    }

    private void build(ColumnStore store, long key, int regionX, int regionZ, int y) {
        NativeImage image = null;
        NativeImage mask = null;
        try {
            image = this.render(store, regionX, regionZ, y);
            mask = image == null ? null : FogMask.build(image.makePixelArray(), 256);
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().warn("Cave slice failed for region " + regionX + "," + regionZ, e);
        }
        NativeImage result = image;
        NativeImage fogMask = mask;
        Legacy.addScheduledTask(() -> {
            this.pending.remove(key);
            if (result == null) {
                this.textures.put(key, new Entry(y, null, null, true));
                return;
            }
            if (this.closed) {
                result.close();
                if (fogMask != null) {
                    fogMask.close();
                }
                return;
            }
            ResourceLocation id = new ResourceLocation(VoxelConstants.MOD_ID, "cave_slice/" + regionX + "_" + regionZ);
            ConfiguredDynamicTexture texture = new ConfiguredDynamicTexture(() -> "VoxelMap cave slice", result);
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), id);
            Minecraft.getMinecraft().getTextureManager().loadTexture(id, texture);
            this.registered.put(key, id);
            ResourceLocation fogId = new ResourceLocation(VoxelConstants.MOD_ID, "cave_slice_fog/" + regionX + "_" + regionZ);
            this.textures.put(key, new Entry(y, id, FogMask.register(fogId, fogMask), false));
        });
    }

    private NativeImage render(ColumnStore store, int regionX, int regionZ, int y) {
        NativeImage image = null;
        ColumnRegion region = store.region(regionX, regionZ, false);
        if (region != null) {
            image = new NativeImage(256, 256, true);
            boolean any;
            try {
                any = this.fill(image, region, regionX, regionZ, y);
            } catch (RuntimeException e) {
                image.close();
                throw e;
            }
            if (!any) {
                image.close();
                image = null;
            }
        }
        return image;
    }

    private boolean fill(NativeImage image, ColumnRegion region, int regionX, int regionZ, int y) {
        boolean any = false;
        for (int chunkX = 0; chunkX < 16; chunkX++) {
            for (int chunkZ = 0; chunkZ < 16; chunkZ++) {
                ColumnChunk chunk = region.getChunk(regionX * 16 + chunkX, regionZ * 16 + chunkZ);
                if (chunk == null) {
                    continue;
                }
                any = true;
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int solid = chunk.firstSolidAtOrBelow(x, Math.min(y, chunk.maxY()), z);
                        int color = 0xFF101010;
                        if (solid != ColumnChunk.NONE) {
                            IBlockState state = region.blockState(chunk.stateAt(x, solid, z));
                            float shade = MathHelper.clamp_float(1.0F - (y - solid) / 40.0F, 0.3F, 1.0F);
                            color = ARGB.scaleRGB(this.color(state), shade) | 0xFF000000;
                        }
                        image.setPixelRGBA(chunkX * 16 + x, chunkZ * 16 + z, ARGB.toABGR(color));
                    }
                }
            }
        }
        return any;
    }

    private synchronized int color(IBlockState state) {
        Integer cached = this.colors.get(state);
        if (cached != null) {
            return cached;
        }
        int color;
        try {
            color = ARGB.fromABGR(VoxelConstants.getVoxelMapInstance().getColorManager().getBlockColorWithDefaultTint(this.colorPos, BlockRepository.getStateId(state)));
            BlockTintSource tint = BlockTintSource.get(state, 0);
            if (tint != null) {
                color = ARGB.multiply(color, tint.color(state) | 0xFF000000);
            }
        } catch (RuntimeException e) {
            color = 0xFF808080;
        }
        this.colors.put(state, color);
        return color;
    }

    void close() {
        this.closed = true;
        for (Entry entry : this.textures.values()) {
            if (entry.fog != null) {
                Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), entry.fog);
            }
        }
        for (ResourceLocation id : this.registered.values()) {
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), id);
        }
        this.registered.clear();
        this.textures.clear();
    }
}
