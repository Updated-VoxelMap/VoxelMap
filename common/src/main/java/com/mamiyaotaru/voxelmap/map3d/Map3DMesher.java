package com.mamiyaotaru.voxelmap.map3d;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.legacy.BakedQuads;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.rendering.ByteBufferBuilder;
import com.mamiyaotaru.voxelmap.rendering.MeshData;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.tileentity.TileEntity;

import net.minecraft.world.IBlockAccess;

import com.mamiyaotaru.voxelmap.ColorManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.persistent.CachedRegion;
import com.mamiyaotaru.voxelmap.persistent.ColumnStore;
import com.mamiyaotaru.voxelmap.persistent.CompressibleMapData;
import com.mamiyaotaru.voxelmap.persistent.PersistentMap;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnChunk;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRegion;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRun;
import com.mamiyaotaru.voxelmap.util.BlockRepository;
import com.mamiyaotaru.voxelmap.util.BlockTintSource;
import com.mamiyaotaru.voxelmap.util.FluidModel;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormat;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import com.mamiyaotaru.voxelmap.legacy.LightTexture;
import com.mamiyaotaru.voxelmap.legacy.BlockModelShapes;
import com.mamiyaotaru.voxelmap.legacy.BakedQuad;
import com.mamiyaotaru.voxelmap.legacy.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.mamiyaotaru.voxelmap.legacy.IBakedModel;
import com.mamiyaotaru.voxelmap.legacy.BlockPos;
import com.mamiyaotaru.voxelmap.legacy.EnumFacing;
import net.minecraft.block.material.Material;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.BlockLiquid;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidBlock;

public final class Map3DMesher {
    private static final Vector3f LIGHT0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize();
    private static final Vector3f LIGHT1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();
    public static final int MAX_QUADS = 1_000_000;
    private static final EnumFacing[] DIRECTIONS = EnumFacing.values();
    private static final EnumFacing[] WEST_EAST = {EnumFacing.WEST, EnumFacing.EAST};
    private static final int OPEN_SKY = LightTexture.pack(0, 15);
    private static final int SHADE_SKY = 8;
    private static final ThreadLocal<ArrayDeque<Dense>> SPARE = ThreadLocal.withInitial(ArrayDeque::new);
    private static final IBlockState AIR = IBlockState.defaultState(BlockRepository.air);
    private static final IBlockState SOLID = IBlockState.defaultState(Blocks.stone);

    private static final Set<Block> failedBlocks = ConcurrentHashMap.newKeySet();
    private final ColumnStore store;
    private final WorldClient level;
    private final int originX;
    private final int originZ;
    private final boolean textured;
    private final int cutY;
    private final int wallFloorY;
    private int edgeFloorY;
    private final PersistentMap map = VoxelConstants.getVoxelMapInstance().getPersistentMap();
    private int blockMinX = 1;
    private int blockMinZ = 1;
    private int blockMaxX;
    private int blockMaxZ;
    private int sides = -1;
    private final boolean surfaceOnly;
    private final BooleanSupplier cancelled;
    private final Set<Long> missingRegions = new HashSet<>();
    private final Map<Long, Optional<Surface>> surfaces = new HashMap<>();
    private long lastSurfaceKey;
    private Optional<Surface> lastSurface;
    private Dense[] grid = new Dense[0];
    private boolean[] gridLoaded = new boolean[0];
    private int gridMinX;
    private int gridMinZ;
    private int gridSize;
    private final int[] faceLights = new int[DIRECTIONS.length];
    private int tintIndex;
    private int tintColor;
    private final Map<IBlockState, Integer> colorCache = new IdentityHashMap<>();
    private final Map<IBlockState, Integer> baseColorCache = new IdentityHashMap<>();
    private final Map<IBlockState, Map<BiomeGenBase, Integer>> biomeColorCache = new IdentityHashMap<>();
    private final BlockModelShapes models;
    private final FaceGetter faceGetter = new FaceGetter();
    private final MutableBlockPos pos = new MutableBlockPos(0, 0, 0);
    private final MutableBlockPos colorPos = new MutableBlockPos(0, 0, 0);
    private int quads;
    private int solidQuads = Integer.MAX_VALUE;
    private boolean full;
    private TextureAtlasSprite whiteSprite;

    public Map3DMesher(ColumnStore store, WorldClient level, int originX, int originZ, boolean textured, int cutY, int wallFloorY, BooleanSupplier cancelled) {
        this.store = store;
        this.level = level;
        this.originX = originX;
        this.originZ = originZ;
        this.textured = textured;
        this.cutY = cutY;
        this.wallFloorY = wallFloorY;
        this.edgeFloorY = wallFloorY;
        this.surfaceOnly = cutY == Integer.MAX_VALUE;
        this.cancelled = cancelled;
        Minecraft minecraft = Minecraft.getMinecraft();
        this.models = BlockModelShapes.INSTANCE;
    }

    public int quads() {
        return this.quads;
    }

    public int solidQuads() {
        return Math.min(this.solidQuads, this.quads);
    }

    public Set<Long> missingRegions() {
        return this.missingRegions;
    }

    public void setBlockArea(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        this.blockMinX = minChunkX;
        this.blockMinZ = minChunkZ;
        this.blockMaxX = maxChunkX;
        this.blockMaxZ = maxChunkZ;
    }

    public MeshData buildTile(ByteBufferBuilder bytes, int tileX, int tileZ, int tileChunks, boolean blocks, int cell, int sides) {
        this.sides = sides;
        BufferBuilder builder = bytes.begin(GL11.GL_QUADS, DefaultVertexFormat.NEW_ENTITY);
        int minX = tileX * tileChunks;
        int minZ = tileZ * tileChunks;
        this.gridMinX = minX - 1;
        this.gridMinZ = minZ - 1;
        this.gridSize = tileChunks + 2;
        this.grid = new Dense[this.gridSize * this.gridSize];
        this.gridLoaded = new boolean[this.grid.length];
        try {
            if (blocks && this.surfaceOnly) {
                this.exposeOverhangs();
            }
            return this.build(builder, minX, minZ, tileChunks, blocks, cell);
        } finally {
            ArrayDeque<Dense> spare = SPARE.get();
            for (Dense dense : this.grid) {
                if (dense != null && spare.size() < this.grid.length) {
                    spare.push(dense);
                }
            }
            this.grid = new Dense[0];
            this.gridLoaded = new boolean[0];
            this.surfaces.clear();
            this.lastSurface = null;
        }
    }

    private MeshData build(BufferBuilder builder, int minX, int minZ, int tileChunks, boolean blocks, int cell) {
        if (blocks) {
            for (int pass = 0; pass < 2; pass++) {
                for (int cx = minX; cx < minX + tileChunks && !this.full; cx++) {
                    for (int cz = minZ; cz < minZ + tileChunks && !this.full; cz++) {
                        this.checkCancelled();
                        Dense dense = this.blockDense(cx, cz);
                        if (dense != null) {
                            this.meshChunk(builder, dense, cx, cz, pass == 1);
                        } else if (this.surfaceOnly && pass == 0) {
                            this.meshHeightfield(builder, cx * 16, cz * 16, 16, cell);
                        }
                    }
                }
                if (pass == 0) {
                    this.solidQuads = this.quads;
                }
            }
        } else if (this.surfaceOnly) {
            this.meshHeightfield(builder, minX * 16, minZ * 16, tileChunks * 16, cell);
        }
        return MeshData.of(builder);
    }

    private boolean reserve() {
        if (this.quads >= MAX_QUADS) {
            this.full = true;
            return false;
        }
        this.quads++;
        return true;
    }

    private void checkCancelled() {
        if (this.cancelled.getAsBoolean()) {
            throw new CancellationException();
        }
    }

    private void meshChunk(BufferBuilder builder, Dense dense, int chunkX, int chunkZ, boolean fluids) {
        for (int localX = 0; localX < 16 && !this.full; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldX = chunkX * 16 + localX;
                int worldZ = chunkZ * 16 + localZ;
                int litFloor = this.surfaceOnly ? this.litFloor(dense, worldX, worldZ) : 0;
                boolean edgeColumn = litFloor == Integer.MIN_VALUE;
                this.edgeFloorY = edgeColumn ? dense.minY : this.wallFloorY;
                boolean roofed = false;
                for (int y = Math.min(dense.maxY, this.cutY), minY = this.surfaceOnly ? Math.max(dense.minY, litFloor) : Math.max(dense.minY, this.wallFloorY); y >= minY; y--) {
                    IBlockState state = dense.state(localX, y, localZ);
                    boolean enclosed = edgeColumn && roofed && (dense.light(localX, y, localZ) >> 4 & 15) == 0;
                    roofed |= state.getBlock().getMaterial() != Material.air && !isFluid(state);
                    if (enclosed && !fluids && (state.getBlock().getMaterial() == Material.air || isFluid(state) || !Legacy.isModel(state.getBlock()))) {
                        this.meshBlock(builder, SOLID, worldX, y, worldZ, true);
                    }
                    if (state.getBlock().getMaterial() == Material.air) {
                        continue;
                    }
                    if (fluids) {
                        if (isFluid(state)) {
                            this.meshFluid(builder, state, worldX, y, worldZ, enclosed);
                        }
                        continue;
                    }
                    if (isFluid(state) || !Legacy.isModel(state.getBlock())) {
                        continue;
                    }
                    try {
                        this.meshBlock(builder, state, worldX, y, worldZ, false);
                    } catch (CancellationException e) {
                        throw e;
                    } catch (RuntimeException | LinkageError e) {
                        if (failedBlocks.add(state.getBlock())) {
                            VoxelConstants.getLogger().warn("Skipping {} in the 3D map, its model failed", state.getBlock(), e);
                        }
                    }
                }
            }
        }
    }

    private void exposeOverhangs() {
        int size = this.gridSize * 16;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int gx = 0; gx < this.gridSize; gx++) {
            for (int gz = 0; gz < this.gridSize; gz++) {
                Dense dense = this.blockDense(this.gridMinX + gx, this.gridMinZ + gz);
                if (dense != null) {
                    minY = Math.min(minY, dense.minY);
                    maxY = Math.max(maxY, dense.maxY);
                }
            }
        }
        for (int y = minY; y <= maxY; y++) {
            this.checkCancelled();
            for (boolean alongX : new boolean[] {true, false}) {
                for (int line = 0; line < size; line++) {
                    for (int step = -1; step <= 1; step += 2) {
                        boolean open = false;
                        for (int t = step > 0 ? 0 : size - 1; t >= 0 && t < size; t += step) {
                            int x = this.gridMinX * 16 + (alongX ? t : line);
                            int z = this.gridMinZ * 16 + (alongX ? line : t);
                            Dense dense = this.blockDense(x >> 4, z >> 4);
                            if (dense == null || y < dense.minY || y > dense.maxY || !passable(dense.state(x & 15, y, z & 15))) {
                                open = false;
                            } else if (open || (dense.light(x & 15, y, z & 15) >> 4) != 0) {
                                open = true;
                                dense.raiseSky(x & 15, y, z & 15, SHADE_SKY);
                            }
                        }
                    }
                }
            }
        }
        for (int gx = 0; gx < this.gridSize; gx++) {
            for (int gz = 0; gz < this.gridSize; gz++) {
                Dense dense = this.blockDense(this.gridMinX + gx, this.gridMinZ + gz);
                if (dense == null) {
                    continue;
                }
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int depth = 0;
                        for (int y = dense.maxY - 1; y >= dense.minY; y--) {
                            IBlockState above = dense.state(x, y + 1, z);
                            depth = isFluid(above) ? depth + 1 : 0;
                            int sky = dense.light(x, y + 1, z) >> 4;
                            if (sky != 0 && passable(above) && !passable(dense.state(x, y, z))) {
                                dense.raiseSky(x, y, z, Math.max(1, sky * Math.max(0, 15 - depth) / 15));
                            }
                        }
                        dense.updateFirstLit(x, z);
                    }
                }
            }
        }
    }

    private static boolean passable(IBlockState state) {
        return state.getBlock().getMaterial() == Material.air || isFluid(state);
    }

    private int litFloor(Dense dense, int x, int z) {
        int floor = dense.firstLit[(z & 15) * 16 + (x & 15)] - 1;
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            int nx = x + direction.getFrontOffsetX();
            int nz = z + direction.getFrontOffsetZ();
            Dense neighbor = this.blockDense(nx >> 4, nz >> 4);
            if (neighbor == null || neighbor.minY > dense.minY) {
                return Integer.MIN_VALUE;
            }
            floor = Math.min(floor, neighbor.firstLit[(nz & 15) * 16 + (nx & 15)]);
        }
        return floor;
    }

    private void meshHeightfield(BufferBuilder builder, int areaX, int areaZ, int size, int cell) {
        PersistentMap map = this.map;
        TextureAtlasSprite white = this.whiteSprite();
        float u = (white.getMinU() + white.getMaxU()) / 2.0F;
        float v = (white.getMinV() + white.getMaxV()) / 2.0F;
        int n = size / cell;
        int stride = n + 2;
        int[] heights = new int[stride * stride];
        int[] colors = new int[n * n];
        int[] lights = new int[n * n];
        for (int i = -1; i <= n; i++) {
            for (int j = -1; j <= n; j++) {
                int x = areaX + i * cell;
                int z = areaZ + j * cell;
                boolean sampled = (i >= 0 && i < n) || (j >= 0 && j < n);
                int height = sampled ? this.heightAt(x, z) : Short.MIN_VALUE;
                if (cell > 1 && height != Short.MIN_VALUE && (i < 0 || i == n) != (j < 0 || j == n)) {
                    height = this.edgeHeight(height, x, z, cell);
                }
                heights[(i + 1) * stride + j + 1] = height;
                if (sampled && height == Short.MIN_VALUE && (i < 0 || i == n || j < 0 || j == n) && !map.isRegionLoaded(x, z)) {
                    this.missingRegions.add((long) Math.floorDiv(x, 256) << 32 | (Math.floorDiv(z, 256) & 0xFFFFFFFFL));
                }
            }
        }
        for (int i = 0; i < n; i++) {
            this.checkCancelled();
            for (int j = 0; j < n; j++) {
                int x = areaX + i * cell;
                int z = areaZ + j * cell;
                int height = heights[(i + 1) * stride + j + 1];
                int color = height == Short.MIN_VALUE ? map.getCachedColor(this.level, x, z, true) : this.surfaceColor(x, height, z, cell);
                if (color == 0 || height == Short.MIN_VALUE) {
                    if (!map.isRegionLoaded(x, z)) {
                        this.missingRegions.add((long) Math.floorDiv(x, 256) << 32 | (Math.floorDiv(z, 256) & 0xFFFFFFFFL));
                    }
                    continue;
                }
                Surface surface = this.surface(x, z);
                int packed = surface != null ? surface.data.light(x & 255, z & 255) : map.getSurfaceLightAt(x, z);
                colors[i * n + j] = color | 0xFF000000;
                lights[i * n + j] = LightTexture.pack(packed & 15, packed >> 4 & 15);
            }
        }
        for (int i = 0; i < n && !this.full; i++) {
            float x0 = areaX + i * cell - this.originX;
            for (int j = 0; j < n && !this.full; ) {
                int index = i * n + j;
                int color = colors[index];
                if (color == 0) {
                    j++;
                    continue;
                }
                int light = lights[index];
                int height = heights[(i + 1) * stride + j + 1];
                int k = j + 1;
                while (k < n && colors[i * n + k] == color && lights[i * n + k] == light && heights[(i + 1) * stride + k + 1] == height) {
                    k++;
                }
                float z0 = areaZ + j * cell - this.originZ;
                float length = (k - j) * cell;
                float top = height;
                if (!this.reserve()) {
                    return;
                }
                this.vertex(builder, x0, top, z0, u, v, color, light, 0, 1, 0);
                this.vertex(builder, x0, top, z0 + length, u, v, color, light, 0, 1, 0);
                this.vertex(builder, x0 + cell, top, z0 + length, u, v, color, light, 0, 1, 0);
                this.vertex(builder, x0 + cell, top, z0, u, v, color, light, 0, 1, 0);
                this.heightWall(builder, EnumFacing.NORTH, x0, z0, cell, length, top, heights[(i + 1) * stride + j], u, v, color, light);
                this.heightWall(builder, EnumFacing.SOUTH, x0, z0, cell, length, top, heights[(i + 1) * stride + k + 1], u, v, color, light);
                for (EnumFacing direction : WEST_EAST) {
                    int row = (i + 1 + direction.getFrontOffsetX()) * stride + 1;
                    for (int m = j; m < k; ) {
                        int neighbor = heights[row + m];
                        int e = m + 1;
                        while (e < k && heights[row + e] == neighbor) {
                            e++;
                        }
                        this.heightWall(builder, direction, x0, areaZ + m * cell - this.originZ, cell, (e - m) * cell, top, neighbor, u, v, color, light);
                        m = e;
                    }
                }
                j = k;
            }
        }
    }

    private int edgeHeight(int height, int x, int z, int cell) {
        for (int dx = 0; dx < cell; dx++) {
            for (int dz = 0; dz < cell; dz++) {
                int h = this.heightAt(x + dx, z + dz);
                if (h != Short.MIN_VALUE) {
                    height = Math.min(height, h);
                }
            }
        }
        return height;
    }

    private void heightWall(BufferBuilder builder, EnumFacing direction, float x0, float z0, float sizeX, float sizeZ, float top, int neighbor, float u, float v, int color, int light) {
        if ((this.sides & 1 << direction.ordinal()) == 0) {
            return;
        }
        float bottom = neighbor == Short.MIN_VALUE ? Math.min(top - sizeX, this.wallFloorY) : Math.min(top, neighbor);
        if (neighbor == Short.MIN_VALUE) {
            color = this.flatColor(SOLID) | 0xFF000000;
        }
        if (bottom < top) {
            this.wall(builder, direction, x0, z0, sizeX, sizeZ, top, bottom, u, v, color, light);
        }
    }

    private int surfaceColor(int x, int height, int z, int cell) {
        Surface surface = this.surface(x, z);
        IBlockState state = surface != null ? surface.data.state(x & 255, z & 255) : this.map.getSurfaceStateAt(x, z);
        if (state == null || state.getBlock().getMaterial() == Material.air) {
            return this.map.getCachedColor(this.level, x, z, true);
        }
        if (isFluid(state)) {
            return this.flatColor(state);
        }
        BiomeGenBase biome = cell > 1 && BlockTintSource.get(state, 0) != null ? surface != null ? surface.data.biome(x & 255, z & 255) : this.map.getSurfaceBiomeAt(x, z) : null;
        if (biome == null) {
            return this.tintedFlatColor(state, x, height - 1, z);
        }
        return this.biomeColorCache.computeIfAbsent(state, key -> new IdentityHashMap<>()).computeIfAbsent(biome, key -> this.tintedFlatColor(state, x, height - 1, z));
    }

    private void wall(BufferBuilder builder, EnumFacing direction, float x0, float z0, float sizeX, float sizeZ, float top, float bottom, float u, float v, int color, int light) {
        if (!this.reserve()) {
            return;
        }
        float ax = x0 + (direction.getFrontOffsetX() > 0 ? sizeX : 0);
        float az = z0 + (direction.getFrontOffsetZ() > 0 ? sizeZ : 0);
        float bx = direction.getFrontOffsetX() != 0 ? ax : ax + sizeX;
        float bz = direction.getFrontOffsetZ() != 0 ? az : az + sizeZ;
        if (direction.getFrontOffsetX() * (bz - az) - direction.getFrontOffsetZ() * (bx - ax) > 0) {
            float tx = ax;
            float tz = az;
            ax = bx;
            az = bz;
            bx = tx;
            bz = tz;
        }
        this.vertex(builder, ax, top, az, u, v, color, light, direction.getFrontOffsetX(), 0, direction.getFrontOffsetZ());
        this.vertex(builder, ax, bottom, az, u, v, color, light, direction.getFrontOffsetX(), 0, direction.getFrontOffsetZ());
        this.vertex(builder, bx, bottom, bz, u, v, color, light, direction.getFrontOffsetX(), 0, direction.getFrontOffsetZ());
        this.vertex(builder, bx, top, bz, u, v, color, light, direction.getFrontOffsetX(), 0, direction.getFrontOffsetZ());
    }

    private TextureAtlasSprite whiteSprite() {
        if (this.whiteSprite == null) {
            this.whiteSprite = this.models.getTexture(IBlockState.defaultState(Blocks.snow));
        }
        return this.whiteSprite;
    }

    private void meshBlock(BufferBuilder builder, IBlockState state, int x, int y, int z, boolean fill) {
        int up = y + 1 > this.cutY ? OPEN_SKY : this.lightAt(x, fill || this.stateAt(x, y + 1, z) == state ? y + 1 : y, z);
        int visible = 0;
        int edges = 0;
        for (EnumFacing direction : DIRECTIONS) {
            if (direction == EnumFacing.DOWN) {
                continue;
            }
            int neighborY = y + direction.getFrontOffsetY();
            boolean cut = neighborY > this.cutY;
            int light = direction == EnumFacing.UP ? up : cut ? OPEN_SKY : this.lightAt(x + direction.getFrontOffsetX(), neighborY, z + direction.getFrontOffsetZ());
            if (this.surfaceOnly && LightTexture.sky(light) == 0) {
                continue;
            }
            IBlockState neighbor = cut ? AIR : this.stateAt(x + direction.getFrontOffsetX(), neighborY, z + direction.getFrontOffsetZ());
            if (this.unexplored(x + direction.getFrontOffsetX(), neighborY, z + direction.getFrontOffsetZ())) {
                edges |= 1 << direction.ordinal();
                this.faceLights[direction.ordinal()] = light;
            }
            if (this.faceGetter.shouldRenderFace(state, neighbor, direction)) {
                visible |= 1 << direction.ordinal();
                this.faceLights[direction.ordinal()] = light;
            }
        }
        boolean unculled = !this.surfaceOnly || LightTexture.sky(up) != 0;
        if (fill || edges != 0 && (visible & ~edges) == 0) {
            state = SOLID;
            visible = edges;
        }
        if (visible == 0 && !unculled) {
            return;
        }
        this.pos.set(x, y, z);
        long seed = 0L;
        IBakedModel model = this.models.getModelForState(state);
        int color = this.textured ? -1 : this.tintedFlatColor(state, x, y, z);
        this.tintIndex = Integer.MIN_VALUE;
        for (EnumFacing direction : DIRECTIONS) {
            if ((visible & 1 << direction.ordinal()) == 0) {
                continue;
            }
            for (BakedQuad quad : BakedQuads.get(model, direction, seed)) {
                this.emit(builder, quad, state, x, y, z, this.faceLights[direction.ordinal()], color);
            }
        }
        if (!unculled) {
            return;
        }
        for (BakedQuad quad : BakedQuads.get(model, null, seed)) {
            this.emit(builder, quad, state, x, y, z, up, color);
        }
    }

    private void meshFluid(BufferBuilder builder, IBlockState state, int x, int y, int z, boolean enclosed) {
        FluidModel model = FluidModel.get(state);
        TextureAtlasSprite sprite = model.stillSprite();
        float x0 = x - this.originX;
        float z0 = z - this.originZ;
        boolean cut = y + 1 > this.cutY;
        IBlockState above = cut ? AIR : this.stateAt(x, y + 1, z);
        boolean surface = !isFluid(above);
        float top = surface ? y + 0.875F : y + 1;
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            int nx = x + direction.getFrontOffsetX();
            int nz = z + direction.getFrontOffsetZ();
            if (!enclosed && this.blockDense(nx >> 4, nz >> 4) == null && !this.solidOutside(nx, y, nz)) {
                this.wall(builder, direction, x0, z0, 1, 1, top, y, (sprite.getMinU() + sprite.getMaxU()) / 2.0F, (sprite.getMinV() + sprite.getMaxV()) / 2.0F, ARGB.scaleRGB(this.fluidColor(model, state, x, y, z), 0.8F) | 0xFF000000, LightTexture.pack(0, 15));
            }
        }
        if (!surface) {
            return;
        }
        int light = cut ? LightTexture.pack(0, 15) : this.lightAt(x, y + 1, z);
        if (this.surfaceOnly && LightTexture.sky(light) == 0 || !this.reserve()) {
            return;
        }
        int color = this.fluidColor(model, state, x, y, z);
        this.vertex(builder, x0, top, z0, sprite.getMinU(), sprite.getMinV(), color | 0xFF000000, light, 0, 1, 0);
        this.vertex(builder, x0, top, z0 + 1, sprite.getMinU(), sprite.getMaxV(), color | 0xFF000000, light, 0, 1, 0);
        this.vertex(builder, x0 + 1, top, z0 + 1, sprite.getMaxU(), sprite.getMaxV(), color | 0xFF000000, light, 0, 1, 0);
        this.vertex(builder, x0 + 1, top, z0, sprite.getMaxU(), sprite.getMinV(), color | 0xFF000000, light, 0, 1, 0);
    }

    private void emit(BufferBuilder builder, BakedQuad quad, IBlockState state, int x, int y, int z, int light, int flatColor) {
        if (!this.reserve()) {
            return;
        }
        int color = flatColor;
        if (this.textured) {
            color = -1;
            if (quad.hasTintIndex()) {
                int index = quad.getTintIndex();
                if (index != this.tintIndex) {
                    this.tintIndex = index;
                    this.tintColor = this.tint(state, x, y, z, index);
                }
                color = this.tintColor;
            }
        }
        EnumFacing direction = quad.getFace();
        float bx = x - this.originX;
        float bz = z - this.originZ;
        int[] vertices = quad.getVertexData();
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int offset = i * stride;
            this.vertex(builder, bx + Float.intBitsToFloat(vertices[offset]), y + Float.intBitsToFloat(vertices[offset + 1]), bz + Float.intBitsToFloat(vertices[offset + 2]), Float.intBitsToFloat(vertices[offset + 4]), Float.intBitsToFloat(vertices[offset + 5]), color | 0xFF000000, light, direction.getFrontOffsetX(), direction.getFrontOffsetY(), direction.getFrontOffsetZ());
        }
    }

    private void vertex(BufferBuilder builder, float x, float y, float z, float u, float v, int color, int light, float nx, float ny, float nz) {
        if (!this.surfaceOnly) {
            int level = Math.max(Math.max(LightTexture.block(light), LightTexture.sky(light)), 10);
            color = ARGB.scaleRGB(color, 0.25F + 0.75F * level / 15.0F) | (color & 0xFF000000);
            light = LightTexture.pack(15, 15);
        }
        color = ARGB.scaleRGB(color, Math.min(1.0F, (Math.max(0.0F, LIGHT0.dot(nx, ny, nz)) + Math.max(0.0F, LIGHT1.dot(nx, ny, nz))) * 0.6F + 0.4F)) | (color & 0xFF000000);
        builder.vertex(x, y, z).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
    }

    private int tint(IBlockState state, int x, int y, int z, int tintIndex) {
        BlockTintSource source = BlockTintSource.get(state, tintIndex);
        if (source == null) {
            return -1;
        }
        try {
            if (this.level != null && Legacy.loadedChunk(this.level, x >> 4, z >> 4) != null) {
                this.pos.set(x, y, z);
                return source.colorInWorld(state, this.level, this.pos);
            }
            Surface surface = this.surface(x, z);
            int stored = surface != null ? this.map.getBiomeTintAt(surface.region, this.level, state, x, y, z) : this.map.getBiomeTintAt(this.level, state, x, y, z);
            return stored != -1 ? stored : source.color(state);
        } catch (RuntimeException e) {
            return source.color(state);
        }
    }

    private int fluidColor(FluidModel model, IBlockState state, int x, int y, int z) {
        return this.textured ? this.fluidTint(model, state, x, y, z) : this.flatColor(state);
    }

    private int fluidTint(FluidModel model, IBlockState state, int x, int y, int z) {
        BlockTintSource source = model.tintSource();
        if (source == null) {
            return -1;
        }
        try {
            this.pos.set(x, y, z);
            return this.level != null ? source.colorInWorld(state, this.level, this.pos) : source.color(state);
        } catch (RuntimeException e) {
            return source.color(state);
        }
    }

    private int tintedFlatColor(IBlockState state, int x, int y, int z) {
        if (BlockTintSource.get(state, 0) == null) {
            return this.flatColor(state);
        }
        int tint = this.tint(state, x, y, z, 0);
        return ARGB.multiply(this.cachedColor(this.baseColorCache, state, false), tint | 0xFF000000);
    }

    private int flatColor(IBlockState state) {
        return this.cachedColor(this.colorCache, state, true);
    }

    private int cachedColor(Map<IBlockState, Integer> cache, IBlockState state, boolean defaultTint) {
        Integer cached = cache.get(state);
        if (cached != null) {
            return cached;
        }
        int color;
        try {
            this.colorPos.setXYZ(0, 64, 0);
            ColorManager colors = VoxelConstants.getVoxelMapInstance().getColorManager();
            int id = BlockRepository.getStateId(state);
            color = ARGB.fromABGR(defaultTint ? colors.getBlockColorWithDefaultTint(this.colorPos, id) : colors.getBlockColor(this.colorPos, id, null));
        } catch (RuntimeException e) {
            color = 0xFF808080;
        }
        cache.put(state, color);
        return color;
    }

    private IBlockState stateAt(int x, int y, int z) {
        Dense dense = this.blockDense(x >> 4, z >> 4);
        if (dense == null) {
            return this.solidOutside(x, y, z) ? SOLID : AIR;
        }
        if (y < dense.minY || y > dense.maxY) {
            return AIR;
        }
        return dense.state(x & 15, y, z & 15);
    }

    private boolean unexplored(int x, int y, int z) {
        return this.surfaceOnly && y >= this.edgeFloorY && this.blockDense(x >> 4, z >> 4) == null && this.heightAt(x, z) == Short.MIN_VALUE;
    }

    private boolean solidOutside(int x, int y, int z) {
        if (y < this.edgeFloorY) {
            return true;
        }
        if (!this.surfaceOnly) {
            return false;
        }
        int height = this.heightAt(x, z);
        return height != Short.MIN_VALUE && y < height;
    }

    private int heightAt(int x, int z) {
        Surface surface = this.surface(x, z);
        return surface != null ? surface.data.height(x & 255, z & 255) : this.map.getHeightAt(x, z);
    }

    private Surface surface(int x, int z) {
        long key = (long) (x >> 8) << 32 | (z >> 8 & 0xFFFFFFFFL);
        if (this.lastSurface == null || key != this.lastSurfaceKey) {
            this.lastSurfaceKey = key;
            this.lastSurface = this.surfaces.computeIfAbsent(key, k -> {
                CachedRegion region = this.map.getLoadedRegion(x >> 8, z >> 8);
                if (region == null && !this.map.isRegionLoaded(x, z)) {
                    this.missingRegions.add(k);
                }
                CompressibleMapData.Surface data = region == null || region.isUnderground() ? null : region.getMapData().surface();
                return Optional.ofNullable(data == null ? null : new Surface(region, data));
            });
        }
        return this.lastSurface.orElse(null);
    }

    private Dense blockDense(int chunkX, int chunkZ) {
        if (chunkX < this.blockMinX || chunkX > this.blockMaxX || chunkZ < this.blockMinZ || chunkZ > this.blockMaxZ) {
            return null;
        }
        return this.dense(chunkX, chunkZ);
    }

    private int lightAt(int x, int y, int z) {
        Dense dense = this.blockDense(x >> 4, z >> 4);
        if (dense == null || y < dense.minY || y > dense.maxY) {
            return LightTexture.pack(0, 15);
        }
        int light = dense.light(x & 15, y, z & 15);
        return LightTexture.pack(light & 15, light >> 4 & 15);
    }

    private Dense dense(int chunkX, int chunkZ) {
        int gx = chunkX - this.gridMinX;
        int gz = chunkZ - this.gridMinZ;
        if (gx < 0 || gz < 0 || gx >= this.gridSize || gz >= this.gridSize) {
            return this.load(chunkX, chunkZ);
        }
        int index = gx * this.gridSize + gz;
        if (!this.gridLoaded[index]) {
            this.gridLoaded[index] = true;
            this.grid[index] = this.load(chunkX, chunkZ);
        }
        return this.grid[index];
    }

    private Dense load(int chunkX, int chunkZ) {
        ColumnChunk chunk = this.store.chunk(chunkX, chunkZ);
        ColumnRegion region = chunk == null ? null : this.store.region(chunkX >> 4, chunkZ >> 4, false);
        if (chunk == null || region == null) {
            return null;
        }
        Dense dense = Dense.reuse(SPARE.get(), chunk.minY(), chunk.maxY());
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (ColumnRun run : chunk.runs(x, z)) {
                    IBlockState state = region.blockState(run.paletteIndex());
                    for (int y = run.topY(); y > run.topY() - run.length(); y--) {
                        dense.set(x, y, z, state, (byte) run.light());
                    }
                }
                dense.updateFirstLit(x, z);
            }
        }
        return dense;
    }

    @Desugar
    private record Surface(CachedRegion region, CompressibleMapData.Surface data) {
    }

    private static final class Dense {
        private int minY;
        private int maxY;
        private final int height;
        private final IBlockState[] states;
        private final byte[] light;
        private final int[] firstLit = new int[256];

        private Dense(int minY, int maxY) {
            this.minY = minY;
            this.maxY = maxY;
            this.height = maxY - minY + 1;
            this.states = new IBlockState[256 * this.height];
            this.light = new byte[256 * this.height];
        }

        private static Dense reuse(ArrayDeque<Dense> spare, int minY, int maxY) {
            for (Dense dense : spare) {
                if (dense.height == maxY - minY + 1) {
                    spare.remove(dense);
                    dense.minY = minY;
                    dense.maxY = maxY;
                    Arrays.fill(dense.states, null);
                    Arrays.fill(dense.light, (byte) 0);
                    return dense;
                }
            }
            return new Dense(minY, maxY);
        }

        private int index(int x, int y, int z) {
            return ((y - this.minY) * 16 + z) * 16 + x;
        }

        private void set(int x, int y, int z, IBlockState state, byte light) {
            if (y < this.minY || y > this.maxY) {
                return;
            }
            int index = this.index(x, y, z);
            this.states[index] = state;
            this.light[index] = light;
        }

        private void raiseSky(int x, int y, int z, int sky) {
            int index = this.index(x, y, z);
            if ((this.light[index] >> 4 & 15) < sky) {
                this.light[index] = (byte) (sky << 4 | this.light[index] & 15);
            }
        }

        private void updateFirstLit(int x, int z) {
            int y = this.minY;
            while (y <= this.maxY && (this.light(x, y, z) >> 4 & 15) == 0) {
                y++;
            }
            this.firstLit[z * 16 + x] = y;
        }

        private IBlockState state(int x, int y, int z) {
            IBlockState state = this.states[this.index(x, y, z)];
            return state == null ? AIR : state;
        }

        private int light(int x, int y, int z) {
            return this.light[this.index(x, y, z)] & 0xFF;
        }
    }

    private static boolean isFluid(IBlockState state) {
        return state.getBlock() instanceof BlockLiquid || state.getBlock() instanceof IFluidBlock;
    }

    private static final class FaceGetter implements IBlockAccess {
        private IBlockState state = IBlockState.defaultState(Blocks.air);
        private IBlockState neighbor = IBlockState.defaultState(Blocks.air);
        private EnumFacing direction = EnumFacing.UP;

        private boolean shouldRenderFace(IBlockState state, IBlockState neighbor, EnumFacing direction) {
            this.state = state;
            this.neighbor = neighbor;
            this.direction = direction;
            return state.getBlock().shouldSideBeRendered(this, direction.getFrontOffsetX(), direction.getFrontOffsetY(), direction.getFrontOffsetZ(), direction.getIndex());
        }

        private IBlockState at(int x, int y, int z) {
            if (x == 0 && y == 0 && z == 0) {
                return this.state;
            }
            return x == this.direction.getFrontOffsetX() && y == this.direction.getFrontOffsetY() && z == this.direction.getFrontOffsetZ() ? this.neighbor : IBlockState.defaultState(Blocks.air);
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return this.at(x, y, z).getBlock();
        }

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            return null;
        }

        @Override
        public int getLightBrightnessForSkyBlocks(int x, int y, int z, int lightValue) {
            return 15 << 20 | 15 << 4;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return this.at(x, y, z).getMeta();
        }

        @Override
        public int isBlockProvidingPowerTo(int x, int y, int z, int direction) {
            return 0;
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            return this.at(x, y, z).getBlock().getMaterial() == Material.air;
        }

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return BiomeGenBase.plains;
        }

        @Override
        public int getHeight() {
            return 256;
        }

        @Override
        public boolean extendedLevelsInChunkCache() {
            return false;
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean _default) {
            return this.at(x, y, z).getBlock().isSideSolid(this, x, y, z, side);
        }
    }
}
