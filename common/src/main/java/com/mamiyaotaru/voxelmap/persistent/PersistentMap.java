package com.mamiyaotaru.voxelmap.persistent;

import net.minecraft.core.BlockPos;

import net.minecraft.world.level.EmptyBlockGetter;

import com.mamiyaotaru.voxelmap.ColorManager;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.SettingsAndLightingChangeNotifier;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.interfaces.AbstractMapData;
import com.mamiyaotaru.voxelmap.interfaces.IChangeObserver;
import com.mamiyaotaru.voxelmap.map3d.ObliqueMapView;
import com.mamiyaotaru.voxelmap.util.BiomeRepository;
import com.mamiyaotaru.voxelmap.util.BlockRepository;
import com.mamiyaotaru.voxelmap.util.ColorUtils;
import com.mamiyaotaru.voxelmap.util.GameVariableAccessShim;
import com.mamiyaotaru.voxelmap.util.MapChunkCache;
import com.mamiyaotaru.voxelmap.util.MapUtils;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.mamiyaotaru.voxelmap.util.MutableBlockPosCache;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PersistentMap implements IChangeObserver {
    final MutableBlockPos blockPos = new MutableBlockPos(0, 0, 0);
    final ColorManager colorManager;
    final MapSettingsManager mapOptions;
    PersistentMapSettingsManager options;
    WorldMatcher worldMatcher;
    final int[] lightmapColors;
    private final int[] rawLightmapColors = new int[256];
    private boolean lastMoonlight;
    ClientLevel world;
    String subworldName = "";
    protected final List<CachedRegion> cachedRegionsPool = Collections.synchronizedList(new ArrayList<>());
    protected final ConcurrentHashMap<String, CachedRegion> cachedRegions = new ConcurrentHashMap<>(150, 0.9F, 2);
    int lastLeft;
    int lastRight;
    int lastTop;
    int lastBottom;
    CachedRegion[] lastRegionsArray = new CachedRegion[0];
    private final Object lastRegionsLock = new Object();
    final Comparator<CachedRegion> ageThenDistanceSorter = (region1, region2) -> {
        long mostRecentAccess1 = region1.getMostRecentView();
        long mostRecentAccess2 = region2.getMostRecentView();
        if (mostRecentAccess1 < mostRecentAccess2) {
            return 1;
        } else if (mostRecentAccess1 > mostRecentAccess2) {
            return -1;
        } else {
            double distance1sq = (region1.getX() * 256 + region1.getWidth() / 2f - PersistentMap.this.options.mapX) * (region1.getX() * 256 + region1.getWidth() / 2f - PersistentMap.this.options.mapX) + (region1.getZ() * 256 + region1.getWidth() / 2f - PersistentMap.this.options.mapZ) * (region1.getZ() * 256 + region1.getWidth() / 2f - PersistentMap.this.options.mapZ);
            double distance2sq = (region2.getX() * 256 + region2.getWidth() / 2f - PersistentMap.this.options.mapX) * (region2.getX() * 256 + region2.getWidth() / 2f - PersistentMap.this.options.mapX) + (region2.getZ() * 256 + region2.getWidth() / 2f - PersistentMap.this.options.mapZ) * (region2.getZ() * 256 + region2.getWidth() / 2f - PersistentMap.this.options.mapZ);
            return Double.compare(distance1sq, distance2sq);
        }
    };
    final Comparator<RegionCoordinates> distanceSorter = (coordinates1, coordinates2) -> {
        double distance1sq = (coordinates1.x * 256 + 128 - PersistentMap.this.options.mapX) * (coordinates1.x * 256 + 128 - PersistentMap.this.options.mapX) + (coordinates1.z * 256 + 128 - PersistentMap.this.options.mapZ) * (coordinates1.z * 256 + 128 - PersistentMap.this.options.mapZ);
        double distance2sq = (coordinates2.x * 256 + 128 - PersistentMap.this.options.mapX) * (coordinates2.x * 256 + 128 - PersistentMap.this.options.mapX) + (coordinates2.z * 256 + 128 - PersistentMap.this.options.mapZ) * (coordinates2.z * 256 + 128 - PersistentMap.this.options.mapZ);
        return Double.compare(distance1sq, distance2sq);
    };
    private volatile boolean queuedChangedChunks;
    private static final int MAX_PENDING_REQUESTS = 32;
    private static final long PENDING_REQUEST_TIMEOUT = 30000L;
    private final Map<CachedRegion, Long> pendingRequests = new ConcurrentHashMap<>();
    private volatile int regionGeneration;
    static final long SUBWORLD_WAIT = 5000L;
    private volatile long subworldPendingUntil;
    private MapChunkCache chunkCache;
    private int lastRenderDistance;
    private final ConcurrentLinkedQueue<ChunkWithAge> chunkUpdateQueue = new ConcurrentLinkedQueue<>();
    private final Set<LevelChunk> queuedChunks = ConcurrentHashMap.newKeySet();

    private final ColumnStore columnStore = new ColumnStore();
    private final ConcurrentHashMap<Long, Long> chunkChanges = new ConcurrentHashMap<>();

    public ColumnStore getColumnStore() {
        return this.columnStore;
    }

    public PersistentMap() {
        this.colorManager = VoxelConstants.getVoxelMapInstance().getColorManager();
        mapOptions = VoxelConstants.getVoxelMapInstance().getMapOptions();
        this.options = VoxelConstants.getVoxelMapInstance().getPersistentMapOptions();
        this.lightmapColors = new int[256];
        Arrays.fill(this.lightmapColors, -16777216);
    }

    public void newWorld(ClientLevel world) {
        this.subworldName = "";
        this.subworldPendingUntil = world != null && !VoxelConstants.getVoxelMapInstance().getWaypointManager().getKnownSubworldNames().isEmpty() ? System.currentTimeMillis() + SUBWORLD_WAIT : 0L;
        this.world = world;
        this.purgeCachedRegions();
        this.queuedChangedChunks = false;
        this.chunkUpdateQueue.clear();
        this.queuedChunks.clear();
        this.columnStore.newWorld(world);
        if (this.worldMatcher != null) {
            this.worldMatcher.cancel();
        }

        if (world != null) {
            this.newWorldStuff();
        } else {
            Thread pauseForSubworldNamesThread = new Thread(null, null, "VoxelMap Pause for Subworld Name Thread") {
                @Override
                public void run() {
                    try {
                        Thread.sleep(2000L);
                    } catch (InterruptedException var2) {
                        VoxelConstants.getLogger().error(var2);
                    }

                    if (PersistentMap.this.world != null) {
                        PersistentMap.this.newWorldStuff();
                    }

                }
            };
            pauseForSubworldNamesThread.start();
        }

    }

    private void newWorldStuff() {
        String worldName = TextUtils.scrubNameFile(VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentWorldName());
        File oldCacheDir = new File(VoxelConstants.getMinecraft().gameDirectory, "/mods/mamiyaotaru/voxelmap/cache/" + worldName + "/");
        if (oldCacheDir.exists() && oldCacheDir.isDirectory()) {
            File newCacheDir = VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir();
            newCacheDir.getParentFile().mkdirs();
            boolean success = oldCacheDir.renameTo(newCacheDir);
            if (!success) {
                VoxelConstants.getLogger().warn("Failed moving Voxelmap cache files.  Please move " + oldCacheDir.getPath() + " to " + newCacheDir.getPath());
            } else {
                VoxelConstants.getLogger().warn("Moved Voxelmap cache files from " + oldCacheDir.getPath() + " to " + newCacheDir.getPath());
            }
        }

        if (VoxelConstants.getVoxelMapInstance().getWaypointManager().isMultiworld() && !VoxelConstants.isSinglePlayer() && !VoxelConstants.getVoxelMapInstance().getWaypointManager().receivedAutoSubworldName()) {
            this.worldMatcher = new WorldMatcher(this, this.world);
            this.worldMatcher.findMatch();
        }

        this.createChunkCache(VoxelConstants.getMinecraft().options.renderDistance().get());
    }

    public void createChunkCache(int renderDistance) {
        int totalChunks = renderDistance * 2 + 1;
        this.chunkCache = new MapChunkCache(totalChunks, totalChunks, this);
    }

    public void onTick() {
        if (VoxelConstants.getMinecraft().getCameraEntity() == null) {
            return;
        }
        if (VoxelConstants.getMinecraft().screen == null) {
            this.options.mapX = GameVariableAccessShim.xCoord();
            this.options.mapZ = GameVariableAccessShim.zCoord();
        }

        if (!VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false).equals(this.subworldName)) {
            this.subworldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
            if (this.worldMatcher != null && !this.subworldName.isEmpty()) {
                this.worldMatcher.cancel();
            }

            this.purgeCachedRegions();
        }

        if (this.queuedChangedChunks) {
            this.queuedChangedChunks = false;
            this.prunePool();
        }

        this.columnStore.tick();

        if (this.world != null) {
            int renderDistance = VoxelConstants.getMinecraft().options.renderDistance().get();
            if (renderDistance != this.lastRenderDistance) {
                this.lastRenderDistance = renderDistance;
                this.createChunkCache(renderDistance);
            }

            this.chunkCache.centerChunks(this.blockPos.withXYZ(GameVariableAccessShim.xCoord(), 0, GameVariableAccessShim.zCoord()));
            this.chunkCache.checkIfChunksBecameSurroundedByLoaded();

            while (!this.chunkUpdateQueue.isEmpty() && !this.subworldPending() && Math.abs(VoxelConstants.getElapsedTicks() - this.chunkUpdateQueue.peek().tick) >= 20) {
                LevelChunk chunk = this.chunkUpdateQueue.remove().chunk;
                this.queuedChunks.remove(chunk);
                this.doProcessChunk(chunk);
            }
        }

    }

    public PersistentMapSettingsManager getOptions() {
        return this.options;
    }

    public void purgeCachedRegions() {
        ObliqueMapView.clearCache();
        this.chunkChanges.clear();
        synchronized (this.cachedRegionsPool) {
            this.regionGeneration++;
            this.pendingRequests.clear();
            for (CachedRegion cachedRegion : this.cachedRegionsPool) {
                cachedRegion.cleanup();
            }

            this.cachedRegions.clear();
            this.columnStore.newWorld(this.world);
            this.cachedRegionsPool.clear();
            this.getRegions(0, -1, 0, -1);
        }
    }

    public void renameSubworld(String oldName, String newName) {
        synchronized (this.cachedRegionsPool) {
            for (CachedRegion cachedRegion : this.cachedRegionsPool) {
                cachedRegion.renameSubworld(oldName, newName);
            }

        }
    }

    public SettingsAndLightingChangeNotifier getSettingsAndLightingChangeNotifier() {
        return VoxelConstants.getVoxelMapInstance().getSettingsAndLightingChangeNotifier();
    }

    public void setLightMapArray(int[] lights) {
        boolean moonlight = !this.options.realisticNight;
        boolean changed = moonlight != this.lastMoonlight || IntStream.range(0, 16).anyMatch(t -> lights[t * 16] != this.rawLightmapColors[t * 16]);
        System.arraycopy(lights, 0, this.rawLightmapColors, 0, 256);
        this.lastMoonlight = moonlight;
        for (int i = 0; i < 256; i++) {
            this.lightmapColors[i] = moonlight ? moonlight(lights[i], i >> 4) : lights[i];
        }
        if (changed) {
            this.getSettingsAndLightingChangeNotifier().notifyOfChanges();
        }

    }

    static int moonlight(int abgr, int skyLight) {
        float sky = skyLight / 15.0F;
        float floor = 0.7F * sky / (4.0F - 3.0F * sky);
        int red = Math.max(abgr & 0xFF, Math.round(floor * 255.0F));
        int green = Math.max(abgr >> 8 & 0xFF, Math.round(floor * 255.0F));
        int blue = Math.max(abgr >> 16 & 0xFF, Math.min(255, Math.round(floor * 255.0F + floor / 0.7F * 0x1A)));
        return abgr & 0xFF000000 | blue << 16 | green << 8 | red;
    }

    public void getAndStoreData(AbstractMapData mapData, Level world, LevelChunk chunk, MutableBlockPos pos, boolean underground, int startX, int startZ, int imageX, int imageY) {
        int bottomY = world.getMinBuildHeight();
        int surfaceHeight;
        int seafloorHeight = bottomY;
        int transparentHeight = bottomY;
        int foliageHeight = bottomY;
        BlockState surfaceBlockState;
        BlockState transparentBlockState = BlockRepository.air.defaultBlockState();
        BlockState foliageBlockState = BlockRepository.air.defaultBlockState();
        BlockState seafloorBlockState = BlockRepository.air.defaultBlockState();
        pos = pos.withXYZ(startX + imageX, 64, startZ + imageY);
        Biome biome;
        if (!chunk.isEmpty()) {
            biome = world.getBiome(pos).value();
        } else {
            biome = null;
        }

        mapData.setBiome(imageX, imageY, biome);
        if (biome != null) {
            boolean solid = false;
            if (underground) {
                surfaceHeight = this.getNetherHeight(chunk, pos, startX + imageX, startZ + imageY);
                surfaceBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, surfaceHeight - 1, startZ + imageY));
                if (surfaceHeight != Short.MIN_VALUE) {
                    foliageHeight = surfaceHeight + 1;
                    pos.setXYZ(startX + imageX, foliageHeight - 1, startZ + imageY);
                    foliageBlockState = chunk.getBlockState(pos);
                    Block material = foliageBlockState.getBlock();
                    if (material == Blocks.SNOW || material instanceof AirBlock || material == Blocks.LAVA || material == Blocks.WATER) {
                        foliageHeight = 0;
                    }
                }
            } else {
                transparentHeight = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX() & 15, pos.getZ() & 15) + 1;
                transparentBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, transparentHeight - 1, startZ + imageY));
                FluidState fluidState = transparentBlockState.getFluidState();
                if (fluidState != Fluids.EMPTY.defaultFluidState()) {
                    transparentBlockState = fluidState.createLegacyBlock();
                }

                surfaceHeight = transparentHeight;
                surfaceBlockState = transparentBlockState;
                VoxelShape voxelShape;
                boolean hasOpacity = transparentBlockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 0;
                if (!hasOpacity && transparentBlockState.canOcclude() && transparentBlockState.useShapeForLightOcclusion()) {
                    voxelShape = transparentBlockState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN);
                    hasOpacity = Shapes.faceShapeOccludes(voxelShape, Shapes.empty());
                    voxelShape = transparentBlockState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
                    hasOpacity = hasOpacity || Shapes.faceShapeOccludes(Shapes.empty(), voxelShape);
                }

                while (!hasOpacity && surfaceHeight > bottomY) {
                    foliageBlockState = surfaceBlockState;
                    --surfaceHeight;
                    surfaceBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, surfaceHeight - 1, startZ + imageY));
                    fluidState = surfaceBlockState.getFluidState();
                    if (fluidState != Fluids.EMPTY.defaultFluidState()) {
                        surfaceBlockState = fluidState.createLegacyBlock();
                    }

                    hasOpacity = surfaceBlockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 0;
                    if (!hasOpacity && surfaceBlockState.canOcclude() && surfaceBlockState.useShapeForLightOcclusion()) {
                        voxelShape = surfaceBlockState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN);
                        hasOpacity = Shapes.faceShapeOccludes(voxelShape, Shapes.empty());
                        voxelShape = surfaceBlockState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
                        hasOpacity = hasOpacity || Shapes.faceShapeOccludes(Shapes.empty(), voxelShape);
                    }
                }

                if (surfaceHeight == transparentHeight) {
                    transparentHeight = bottomY;
                    transparentBlockState = BlockRepository.air.defaultBlockState();
                    foliageBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, surfaceHeight, startZ + imageY));
                }

                if (foliageBlockState.getBlock() == Blocks.SNOW) {
                    surfaceBlockState = foliageBlockState;
                    foliageBlockState = BlockRepository.air.defaultBlockState();
                }

                if (foliageBlockState == transparentBlockState) {
                    foliageBlockState = BlockRepository.air.defaultBlockState();
                }

                if (foliageBlockState != null && !(foliageBlockState.getBlock() instanceof AirBlock)) {
                    foliageHeight = surfaceHeight + 1;
                } else {
                    foliageBlockState = BlockRepository.air.defaultBlockState();
                }

                Block material = surfaceBlockState.getBlock();
                if (material == Blocks.WATER || material == Blocks.ICE) {
                    seafloorHeight = surfaceHeight;

                    for (seafloorBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, surfaceHeight - 1, startZ + imageY)); seafloorBlockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 5 && !(seafloorBlockState.getBlock() instanceof LeavesBlock) && seafloorHeight > bottomY + 1; seafloorBlockState = chunk.getBlockState(pos.withXYZ(startX + imageX, seafloorHeight - 1, startZ + imageY))) {
                        material = seafloorBlockState.getBlock();
                        if (transparentHeight == bottomY && material != Blocks.ICE && material != Blocks.WATER && seafloorBlockState.getMaterial().isSolid()) {
                            transparentHeight = seafloorHeight;
                            transparentBlockState = seafloorBlockState;
                        }

                        if (foliageHeight == bottomY && seafloorHeight != transparentHeight && transparentBlockState != seafloorBlockState && material != Blocks.ICE && material != Blocks.WATER && !(material instanceof AirBlock) && material != Blocks.BUBBLE_COLUMN) {
                            foliageHeight = seafloorHeight;
                            foliageBlockState = seafloorBlockState;
                        }

                        --seafloorHeight;
                    }

                    if (seafloorBlockState.getBlock() == Blocks.WATER) {
                        seafloorBlockState = BlockRepository.air.defaultBlockState();
                    }
                }
            }

            mapData.setHeight(imageX, imageY, surfaceHeight);
            mapData.setBlockstate(imageX, imageY, surfaceBlockState);
            mapData.setTransparentHeight(imageX, imageY, transparentHeight);
            mapData.setTransparentBlockstate(imageX, imageY, transparentBlockState);
            mapData.setFoliageHeight(imageX, imageY, foliageHeight);
            mapData.setFoliageBlockstate(imageX, imageY, foliageBlockState);
            mapData.setOceanFloorHeight(imageX, imageY, seafloorHeight);
            mapData.setOceanFloorBlockstate(imageX, imageY, seafloorBlockState);
            if (surfaceHeight < bottomY) {
                surfaceHeight = 80;
                solid = true;
            }

            if (surfaceBlockState.getBlock() == Blocks.LAVA) {
                solid = false;
            }

            int light = solid ? 0 : 255;
            if (!solid) {
                light = this.getLight(surfaceBlockState, world, pos, startX + imageX, startZ + imageY, surfaceHeight, solid);
            }

            mapData.setLight(imageX, imageY, light);
            int seafloorLight = 0;
            if (seafloorBlockState != null && seafloorBlockState != BlockRepository.air.defaultBlockState()) {
                seafloorLight = this.getLight(seafloorBlockState, world, pos, startX + imageX, startZ + imageY, seafloorHeight, solid);
            }

            mapData.setOceanFloorLight(imageX, imageY, seafloorLight);
            int transparentLight = 0;
            if (transparentBlockState != null && transparentBlockState != BlockRepository.air.defaultBlockState()) {
                transparentLight = this.getLight(transparentBlockState, world, pos, startX + imageX, startZ + imageY, transparentHeight, solid);
            }

            mapData.setTransparentLight(imageX, imageY, transparentLight);
            int foliageLight = 0;
            if (foliageBlockState != null && foliageBlockState != BlockRepository.air.defaultBlockState()) {
                foliageLight = this.getLight(foliageBlockState, world, pos, startX + imageX, startZ + imageY, foliageHeight, solid);
            }

            mapData.setFoliageLight(imageX, imageY, foliageLight);
        }
    }

    private int getNetherHeight(LevelChunk chunk, MutableBlockPos blockPos, int x, int z) {
        int bottomY = chunk.getMinBuildHeight();
        int y = 80;
        blockPos.setXYZ(x, y, z);
        BlockState blockState = chunk.getBlockState(blockPos);
        if (blockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == 0 && blockState.getBlock() != Blocks.LAVA) {
            while (y > bottomY) {
                --y;
                blockPos.setXYZ(x, y, z);
                blockState = chunk.getBlockState(blockPos);
                if (blockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 0 || blockState.getBlock() == Blocks.LAVA) {
                    return y + 1;
                }
            }

            return y;
        } else {
            while (y <= 90) {
                ++y;
                blockPos.setXYZ(x, y, z);
                blockState = chunk.getBlockState(blockPos);
                if (blockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == 0 && blockState.getBlock() != Blocks.LAVA) {
                    return y;
                }
            }

            return Short.MIN_VALUE;
        }
    }

    private int getLight(BlockState blockState, Level world, MutableBlockPos blockPos, int x, int z, int height, boolean solid) {
        int lightCombined = 255;
        if (solid) {
            lightCombined = 0;
        } else if (blockState != null && !(blockState.getBlock() instanceof AirBlock)) {
            blockPos.setXYZ(x, Math.max(Math.min(height, (world.getMaxBuildHeight() - 1)), world.getMinBuildHeight()), z);
            int blockLight = world.getBrightness(LightLayer.BLOCK, blockPos) & 15;
            int skyLight = world.getBrightness(LightLayer.SKY, blockPos);
            if (blockState.getBlock() == Blocks.LAVA || blockState.getBlock() == Blocks.MAGMA_BLOCK) {
                blockLight = 14;
            }

            lightCombined = blockLight + skyLight * 16;
        }

        return lightCombined;
    }

    public int getPixelColor(AbstractMapData mapData, ClientLevel world, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, boolean underground, int multi, int startX, int startZ, int imageX, int imageY) {
        return this.getPixelColor(mapData, world, blockPos, loopBlockPos, underground, multi, startX, startZ, imageX, imageY, false, this.lightmapColors, 80);
    }

    int getLodPixelColor(AbstractMapData mapData, ClientLevel world, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, boolean underground, int startX, int startZ, int imageX, int imageY, boolean lightable) {
        return this.getPixelColor(mapData, world, blockPos, loopBlockPos, underground, 8, startX, startZ, imageX, imageY, false, lightable ? this.lightmapColors : null, 80);
    }

    private int getPixelColor(AbstractMapData mapData, ClientLevel world, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, boolean underground, int multi, int startX, int startZ, int imageX, int imageY, boolean flat, int[] lights, int baseY) {
        boolean lit = lights != null && mapOptions.dynamicLighting && !flat;
        int bottomY = world.getMinBuildHeight();
        int mcX = startX + imageX;
        int mcZ = startZ + imageY;
        BlockState surfaceBlockState;
        BlockState transparentBlockState;
        BlockState foliageBlockState;
        BlockState seafloorBlockState;
        int surfaceHeight;
        int seafloorHeight = bottomY;
        int transparentHeight = bottomY;
        int foliageHeight = bottomY;
        int surfaceColor;
        int seafloorColor = 0;
        int transparentColor = 0;
        int foliageColor = 0;
        blockPos = blockPos.withXYZ(mcX, 0, mcZ);
        int color24;
        Biome biome = mapData.getBiome(imageX, imageY);
        surfaceBlockState = mapData.getBlockstate(imageX, imageY);
        if (surfaceBlockState != null && (surfaceBlockState.getBlock() != BlockRepository.air || mapData.getLight(imageX, imageY) != 0 || mapData.getHeight(imageX, imageY) != Short.MIN_VALUE || world.dimensionType().hasCeiling()) && biome != null) {
            if (mapOptions.biomeOverlay == 1) {
                color24 = ARGB.toABGR(BiomeRepository.getBiomeColor(biome) | 0xFF000000);
            } else {
                boolean solid = false;
                int blockStateID;
                surfaceHeight = mapData.getHeight(imageX, imageY);
                blockStateID = BlockRepository.getStateId(surfaceBlockState);
                if (surfaceHeight < bottomY || surfaceHeight == (world.getMaxBuildHeight() - 1)) {
                    surfaceHeight = 80;
                    solid = true;
                }

                blockPos.setXYZ(mcX, surfaceHeight - 1, mcZ);
                if (surfaceBlockState.getBlock() == Blocks.LAVA) {
                    solid = false;
                }

                if (mapOptions.biomes) {
                    surfaceColor = this.colorManager.getBlockColor(blockPos, blockStateID, biome);
                    int tint;
                    tint = this.colorManager.getBiomeTint(mapData, world, surfaceBlockState, blockStateID, blockPos, loopBlockPos, startX, startZ);
                    if (tint != -1) {
                        surfaceColor = ColorUtils.colorMultiplier(surfaceColor, tint);
                    }
                } else {
                    surfaceColor = this.colorManager.getBlockColorWithDefaultTint(blockPos, blockStateID);
                }

                surfaceColor = this.applyHeight(mapData, surfaceColor, underground, multi, imageX, imageY, surfaceHeight, solid, 1, flat, baseY);
                int light = mapData.getLight(imageX, imageY);
                if (solid) {
                    surfaceColor = world.dimensionType().hasCeiling() ? 0xFF1A1C33 : 0;
                } else if (lit) {
                    int lightValue = lights[light];
                    surfaceColor = ColorUtils.colorMultiplier(surfaceColor, lightValue);
                }

                if (mapOptions.waterTransparency && !solid) {
                    seafloorHeight = mapData.getOceanFloorHeight(imageX, imageY);
                    if (seafloorHeight > bottomY) {
                        blockPos.setXYZ(mcX, seafloorHeight - 1, mcZ);
                        seafloorBlockState = mapData.getOceanFloorBlockstate(imageX, imageY);
                        if (seafloorBlockState != null && seafloorBlockState != BlockRepository.air.defaultBlockState()) {
                            blockStateID = BlockRepository.getStateId(seafloorBlockState);
                            if (mapOptions.biomes) {
                                seafloorColor = this.colorManager.getBlockColor(blockPos, blockStateID, biome);
                                int tint;
                                tint = this.colorManager.getBiomeTint(mapData, world, seafloorBlockState, blockStateID, blockPos, loopBlockPos, startX, startZ);
                                if (tint != -1) {
                                    seafloorColor = ColorUtils.colorMultiplier(seafloorColor, tint);
                                }
                            } else {
                                seafloorColor = this.colorManager.getBlockColorWithDefaultTint(blockPos, blockStateID);
                            }

                            seafloorColor = this.applyHeight(mapData, seafloorColor, underground, multi, imageX, imageY, seafloorHeight, solid, 0, flat, baseY);
                            int seafloorLight;
                            seafloorLight = mapData.getOceanFloorLight(imageX, imageY);
                            if (lit) {
                                int lightValue = lights[seafloorLight];
                                seafloorColor = ColorUtils.colorMultiplier(seafloorColor, lightValue);
                            }
                        }
                    }
                }

                if (mapOptions.blockTransparency && !solid) {
                    transparentHeight = mapData.getTransparentHeight(imageX, imageY);
                    if (transparentHeight > bottomY) {
                        blockPos.setXYZ(mcX, transparentHeight - 1, mcZ);
                        transparentBlockState = mapData.getTransparentBlockstate(imageX, imageY);
                        if (transparentBlockState != null && transparentBlockState != BlockRepository.air.defaultBlockState()) {
                            blockStateID = BlockRepository.getStateId(transparentBlockState);
                            if (mapOptions.biomes) {
                                transparentColor = this.colorManager.getBlockColor(blockPos, blockStateID, biome);
                                int tint;
                                tint = this.colorManager.getBiomeTint(mapData, world, transparentBlockState, blockStateID, blockPos, loopBlockPos, startX, startZ);
                                if (tint != -1) {
                                    transparentColor = ColorUtils.colorMultiplier(transparentColor, tint);
                                }
                            } else {
                                transparentColor = this.colorManager.getBlockColorWithDefaultTint(blockPos, blockStateID);
                            }

                            transparentColor = this.applyHeight(mapData, transparentColor, underground, multi, imageX, imageY, transparentHeight, solid, 3, flat, baseY);
                            int transparentLight;
                            transparentLight = mapData.getTransparentLight(imageX, imageY);
                            if (lit) {
                                int lightValue = lights[transparentLight];
                                transparentColor = ColorUtils.colorMultiplier(transparentColor, lightValue);
                            }
                        }
                    }

                    foliageHeight = mapData.getFoliageHeight(imageX, imageY);
                    if (foliageHeight > bottomY) {
                        blockPos.setXYZ(mcX, foliageHeight - 1, mcZ);
                        foliageBlockState = mapData.getFoliageBlockstate(imageX, imageY);
                        if (foliageBlockState != null && foliageBlockState != BlockRepository.air.defaultBlockState()) {
                            blockStateID = BlockRepository.getStateId(foliageBlockState);
                            if (mapOptions.biomes) {
                                foliageColor = this.colorManager.getBlockColor(blockPos, blockStateID, biome);
                                int tint;
                                tint = this.colorManager.getBiomeTint(mapData, world, foliageBlockState, blockStateID, blockPos, loopBlockPos, startX, startZ);
                                if (tint != -1) {
                                    foliageColor = ColorUtils.colorMultiplier(foliageColor, tint);
                                }
                            } else {
                                foliageColor = this.colorManager.getBlockColorWithDefaultTint(blockPos, blockStateID);
                            }

                            foliageColor = this.applyHeight(mapData, foliageColor, underground, multi, imageX, imageY, foliageHeight, solid, 2, flat, baseY);
                            int foliageLight;
                            foliageLight = mapData.getFoliageLight(imageX, imageY);
                            if (lit) {
                                int lightValue = lights[foliageLight];
                                foliageColor = ColorUtils.colorMultiplier(foliageColor, lightValue);
                            }
                        }
                    }
                }

                if (mapOptions.waterTransparency && seafloorHeight > bottomY) {
                    color24 = seafloorColor;
                    if (foliageColor != 0 && foliageHeight <= surfaceHeight) {
                        color24 = ColorUtils.colorAdder(foliageColor, seafloorColor);
                    }

                    if (transparentColor != 0 && transparentHeight <= surfaceHeight) {
                        color24 = ColorUtils.colorAdder(transparentColor, color24);
                    }

                    color24 = ColorUtils.colorAdder(surfaceColor, color24);
                } else {
                    color24 = surfaceColor;
                }

                if (foliageColor != 0 && foliageHeight > surfaceHeight) {
                    color24 = ColorUtils.colorAdder(foliageColor, color24);
                }

                if (transparentColor != 0 && transparentHeight > surfaceHeight) {
                    color24 = ColorUtils.colorAdder(transparentColor, color24);
                }

                if (mapOptions.biomeOverlay == 2) {
                    int bc = 0;
                    if (biome != null) {
                        bc = ARGB.toABGR(BiomeRepository.getBiomeColor(biome));
                    }

                    bc = 0x7F000000 | bc;
                    color24 = ColorUtils.colorAdder(bc, color24);
                }

            }
            return flat ? ARGB.toABGR(color24) : MapUtils.doSlimeAndGrid(ARGB.toABGR(color24), world, mcX, mcZ);
        } else {
            return 0;
        }
    }

    private int applyHeight(AbstractMapData mapData, int color24, boolean underground, int multi, int imageX, int imageY, int height, boolean solid, int layer, boolean flat, int baseY) {
        if (!flat && color24 != this.colorManager.getAirColor() && color24 != 0) {
            int heightComp = Short.MIN_VALUE;
            if ((mapOptions.heightmap || mapOptions.slopemap) && !solid) {
                int diff;
                double sc = 0.0;
                boolean invert = false;
                if (!mapOptions.slopemap) {
                    diff = height - baseY;
                    sc = Math.log10(Math.abs(diff) / 8.0 + 1.0) / 1.8;
                    if (diff < 0) {
                        sc = 0.0 - sc;
                    }
                } else {
                    if (imageX > 0 && imageY < 32 * multi - 1) {
                        if (layer == 0) {
                            heightComp = mapData.getOceanFloorHeight(imageX - 1, imageY + 1);
                        }

                        if (layer == 1) {
                            heightComp = mapData.getHeight(imageX - 1, imageY + 1);
                        }

                        if (layer == 2) {
                            heightComp = height;
                        }

                        if (layer == 3) {
                            heightComp = mapData.getTransparentHeight(imageX - 1, imageY + 1);
                            if (heightComp == Short.MIN_VALUE) {
                                BlockState transparentBlockState = mapData.getTransparentBlockstate(imageX, imageY);
                                if (transparentBlockState != null && transparentBlockState != BlockRepository.air.defaultBlockState()) {
                                    Block block = transparentBlockState.getBlock();
                                    if (block == Blocks.GLASS || block instanceof StainedGlassBlock) {
                                        heightComp = mapData.getHeight(imageX - 1, imageY + 1);
                                    }
                                }
                            }
                        }
                    } else if (imageX < 32 * multi - 1 && imageY > 0) {
                        if (layer == 0) {
                            heightComp = mapData.getOceanFloorHeight(imageX + 1, imageY - 1);
                        }

                        if (layer == 1) {
                            heightComp = mapData.getHeight(imageX + 1, imageY - 1);
                        }

                        if (layer == 2) {
                            heightComp = height;
                        }

                        if (layer == 3) {
                            heightComp = mapData.getTransparentHeight(imageX + 1, imageY - 1);
                            if (heightComp == Short.MIN_VALUE) {
                                BlockState transparentBlockState = mapData.getTransparentBlockstate(imageX, imageY);
                                if (transparentBlockState != null && transparentBlockState != BlockRepository.air.defaultBlockState()) {
                                    Block block = transparentBlockState.getBlock();
                                    if (block == Blocks.GLASS || block instanceof StainedGlassBlock) {
                                        heightComp = mapData.getHeight(imageX + 1, imageY - 1);
                                    }
                                }
                            }
                        }

                        invert = true;
                    } else {
                        heightComp = height;
                    }

                    if (heightComp == Short.MIN_VALUE) {
                        heightComp = height;
                    }

                    if (!invert) {
                        diff = heightComp - height;
                    } else {
                        diff = height - heightComp;
                    }

                    if (diff != 0) {
                        sc = diff > 0 ? 1.0 : -1.0;
                        sc /= 8.0;
                    }

                    if (mapOptions.heightmap) {
                        diff = height - baseY;
                        double heightsc = Math.log10(Math.abs(diff) / 8.0 + 1.0) / 3.0;
                        sc = diff > 0 ? sc + heightsc : sc - heightsc;
                    }
                }

                int alpha = color24 >> 24 & 0xFF;
                int r = color24 >> 16 & 0xFF;
                int g = color24 >> 8 & 0xFF;
                int b = color24 & 0xFF;
                if (sc > 0.0) {
                    r += (int) (sc * (255 - r));
                    g += (int) (sc * (255 - g));
                    b += (int) (sc * (255 - b));
                } else if (sc < 0.0) {
                    sc = Math.abs(sc);
                    r -= (int) (sc * r);
                    g -= (int) (sc * g);
                    b -= (int) (sc * b);
                }

                color24 = alpha * 16777216 + r * 65536 + g * 256 + b;
            }
        }

        return color24;
    }

    public CachedRegion[] getRegions(int left, int right, int top, int bottom) {
        if (left == this.lastLeft && right == this.lastRight && top == this.lastTop && bottom == this.lastBottom) {
            return this.lastRegionsArray;
        } else if (right >= left && bottom >= top && this.subworldPending()) {
            CachedRegion[] waiting = new CachedRegion[(right - left + 1) * (bottom - top + 1)];
            Arrays.fill(waiting, CachedRegion.EMPTY_REGION);
            return waiting;
        } else {
            ThreadManager.emptyQueue();
            CachedRegion[] visibleCachedRegionsArray = new CachedRegion[(right - left + 1) * (bottom - top + 1)];
            String worldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentWorldName();
            String subWorldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
            List<RegionCoordinates> regionsToDisplay = new ArrayList<>();

            for (int t = left; t <= right; ++t) {
                for (int s = top; s <= bottom; ++s) {
                    RegionCoordinates regionCoordinates = new RegionCoordinates(t, s);
                    regionsToDisplay.add(regionCoordinates);
                }
            }

            regionsToDisplay.sort(this.distanceSorter);

            for (RegionCoordinates regionCoordinates : regionsToDisplay) {
                int x = regionCoordinates.x;
                int z = regionCoordinates.z;
                String key = x + "," + z;
                CachedRegion cachedRegion;
                synchronized (this.cachedRegions) {
                    cachedRegion = this.cachedRegions.get(key);
                    if (cachedRegion == null) {
                        cachedRegion = new CachedRegion(this, key, this.world, worldName, subWorldName, x, z);
                        this.cachedRegions.put(key, cachedRegion);
                        synchronized (this.cachedRegionsPool) {
                            this.cachedRegionsPool.add(cachedRegion);
                        }
                    }
                }

                cachedRegion.refresh(true);
                visibleCachedRegionsArray[(z - top) * (right - left + 1) + (x - left)] = cachedRegion;
            }

            this.prunePool();
            synchronized (this.lastRegionsLock) {
                this.lastLeft = left;
                this.lastRight = right;
                this.lastTop = top;
                this.lastBottom = bottom;
                this.lastRegionsArray = visibleCachedRegionsArray;
                return visibleCachedRegionsArray;
            }
        }
    }

    List<CachedRegion> unsavedRegions(int left, int right, int top, int bottom) {
        List<CachedRegion> result = new ArrayList<>();
        synchronized (this.cachedRegionsPool) {
            for (CachedRegion region : this.cachedRegionsPool) {
                if (region.getX() >= left && region.getX() <= right && region.getZ() >= top && region.getZ() <= bottom && region.hasUnsavedChanges()) {
                    result.add(region);
                }
            }
        }
        return result;
    }

    private void prunePool() {
        synchronized (this.cachedRegionsPool) {
            Iterator<CachedRegion> iterator = this.cachedRegionsPool.iterator();

            while (iterator.hasNext()) {
                CachedRegion region = iterator.next();
                if (region.isLoaded() && region.isEmpty()) {
                    this.cachedRegions.put(region.getKey(), CachedRegion.EMPTY_REGION);
                    region.cleanup();
                    iterator.remove();
                }
            }

            if (this.cachedRegionsPool.size() > this.options.cacheSize) {
                this.cachedRegionsPool.sort(this.ageThenDistanceSorter);
                List<CachedRegion> toRemove = this.cachedRegionsPool.subList(this.options.cacheSize, this.cachedRegionsPool.size());

                for (CachedRegion cachedRegion : toRemove) {
                    this.cachedRegions.remove(cachedRegion.getKey());
                    cachedRegion.cleanup();
                }

                toRemove.clear();
            }

            this.compress();
        }
    }

    public void compress() {
        synchronized (this.cachedRegionsPool) {
            for (CachedRegion cachedRegion : this.cachedRegionsPool) {
                if (System.currentTimeMillis() - cachedRegion.getMostRecentChange() > 5000L) {
                    cachedRegion.compress();
                }
            }

        }
    }

    @Override
    public void handleChangeInWorld(int chunkX, int chunkZ) {
        if (this.world != null) {
            LevelChunk chunk = this.world.getChunk(chunkX, chunkZ);
            if (chunk != null && !chunk.isEmpty()) {
                if (this.isChunkReady(this.world, chunk)) {
                    this.processChunk(chunk);
                }

            }
        }
    }

    @Override
    public void processChunk(LevelChunk chunk) {
        if (mapOptions.worldmapAllowed && this.queuedChunks.add(chunk)) {
            this.chunkUpdateQueue.add(new ChunkWithAge(chunk, VoxelConstants.getElapsedTicks()));
        }
    }

    private void doProcessChunk(LevelChunk chunk) {
        this.queuedChangedChunks = true;

        try {
            if (this.world == null) {
                return;
            }

            if (chunk == null || chunk.isEmpty()) {
                return;
            }

            int chunkX = chunk.getPos().x;
            int chunkZ = chunk.getPos().z;
            this.columnStore.capture(chunk, mapOptions);
            int regionX = (int) Math.floor(chunkX / 16.0);
            int regionZ = (int) Math.floor(chunkZ / 16.0);
            String key = regionX + "," + regionZ;
            CachedRegion cachedRegion;
            synchronized (this.cachedRegions) {
                cachedRegion = this.cachedRegions.get(key);
                if (cachedRegion == null || cachedRegion == CachedRegion.EMPTY_REGION) {
                    String worldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentWorldName();
                    String subWorldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
                    cachedRegion = new CachedRegion(this, key, this.world, worldName, subWorldName, regionX, regionZ);
                    this.cachedRegions.put(key, cachedRegion);
                    synchronized (this.cachedRegionsPool) {
                        this.cachedRegionsPool.add(cachedRegion);
                    }

                    synchronized (this.lastRegionsLock) {
                        if (regionX >= this.lastLeft && regionX <= this.lastRight && regionZ >= this.lastTop && regionZ <= this.lastBottom) {
                            this.lastRegionsArray[(regionZ - this.lastTop) * (this.lastRight - this.lastLeft + 1) + (regionX - this.lastLeft)] = cachedRegion;
                        }
                    }
                }
            }

            if (VoxelConstants.getMinecraft().screen != null && VoxelConstants.getMinecraft().screen instanceof GuiPersistentMap) {
                cachedRegion.registerChangeAt(chunkX, chunkZ);
                cachedRegion.refresh(false);
            } else {
                cachedRegion.handleChangedChunk(chunk);
            }
        } catch (Exception var19) {
            VoxelConstants.getLogger().error(var19.getMessage(), var19);
        }

    }

    private boolean isChunkReady(ClientLevel world, LevelChunk chunk) {
        return this.chunkCache.isChunkSurroundedByLoaded(chunk.getPos().x, chunk.getPos().z);
    }

    private volatile long cacheMissTime;

    public int getCachedColor(ClientLevel world, int blockX, int blockZ, int baseY) {
        return this.getCachedColor(world, blockX, blockZ, false, baseY, this.rawLightmapColors);
    }

    public int[] getLightmapColors() {
        return this.lightmapColors;
    }

    public BlockState getSurfaceStateAt(int blockX, int blockZ) {
        CachedRegion region = this.loadedRegion(blockX, blockZ);
        return region == null ? null : region.getMapData().getBlockstate(blockX - region.getX() * 256, blockZ - region.getZ() * 256);
    }

    public Biome getSurfaceBiomeAt(int blockX, int blockZ) {
        CachedRegion region = this.loadedRegion(blockX, blockZ);
        return region == null ? null : region.getMapData().getBiome(blockX - region.getX() * 256, blockZ - region.getZ() * 256);
    }

    public int getSurfaceLightAt(int blockX, int blockZ) {
        CachedRegion region = this.loadedRegion(blockX, blockZ);
        return region == null ? 0xF0 : region.getMapData().getLight(blockX - region.getX() * 256, blockZ - region.getZ() * 256);
    }

    public int getBiomeTintAt(ClientLevel world, BlockState state, int blockX, int blockY, int blockZ) {
        return this.getBiomeTintAt(this.loadedRegion(blockX, blockZ), world, state, blockX, blockY, blockZ);
    }

    public int getBiomeTintAt(CachedRegion region, ClientLevel world, BlockState state, int blockX, int blockY, int blockZ) {
        if (region == null || world == null) {
            return -1;
        }
        MutableBlockPos blockPos = MutableBlockPosCache.get();
        MutableBlockPos loopBlockPos = MutableBlockPosCache.get();
        try {
            blockPos.setXYZ(blockX, blockY, blockZ);
            return ARGB.fromABGR(this.colorManager.getBiomeTint(region.getMapData(), world, state, BlockRepository.getStateId(state), blockPos, loopBlockPos, region.getX() * 256, region.getZ() * 256));
        } finally {
            MutableBlockPosCache.release(blockPos);
            MutableBlockPosCache.release(loopBlockPos);
        }
    }

    private CachedRegion loadedRegion(int blockX, int blockZ) {
        return this.getLoadedRegion(Math.floorDiv(blockX, 256), Math.floorDiv(blockZ, 256));
    }

    public CachedRegion getLoadedRegion(int regionX, int regionZ) {
        CachedRegion region = this.cachedRegions.get(regionX + "," + regionZ);
        return region == null || region == CachedRegion.EMPTY_REGION || !region.isLoaded() || region.isEmpty() || region.getMapData() == null ? null : region;
    }

    public int getCachedColor(ClientLevel world, int blockX, int blockZ, boolean flat) {
        return this.getCachedColor(world, blockX, blockZ, flat, 80, this.lightmapColors);
    }

    private int getCachedColor(ClientLevel world, int blockX, int blockZ, boolean flat, int baseY, int[] lights) {
        if (this.world == null || this.world != world) {
            return 0;
        }
        int regionX = Math.floorDiv(blockX, 256);
        int regionZ = Math.floorDiv(blockZ, 256);
        String key = regionX + "," + regionZ;
        CachedRegion region = this.cachedRegions.get(key);
        if (region == null) {
            this.requestRegion(world, key, regionX, regionZ);
            this.cacheMissTime = System.currentTimeMillis();
            return 0;
        }
        if (region == CachedRegion.EMPTY_REGION || !region.isLoaded() || region.isEmpty() || region.getMapData() == null) {
            if (region != CachedRegion.EMPTY_REGION && !region.isLoaded()) {
                this.cacheMissTime = System.currentTimeMillis();
                region.refresh(false);
            }
            return 0;
        }
        CompressibleMapData data = region.getMapData();
        int localX = blockX - regionX * 256;
        int localZ = blockZ - regionZ * 256;
        if (data.getHeight(localX, localZ) == Short.MIN_VALUE && data.getLight(localX, localZ) == 0 && !world.dimensionType().hasCeiling()) {
            return 0;
        }
        MutableBlockPos blockPos = MutableBlockPosCache.get();
        MutableBlockPos loopBlockPos = MutableBlockPosCache.get();
        try {
            return this.getPixelColor(data, world, blockPos, loopBlockPos, region.isUnderground(), 8, regionX * 256, regionZ * 256, localX, localZ, flat, lights, baseY);
        } finally {
            MutableBlockPosCache.release(blockPos);
            MutableBlockPosCache.release(loopBlockPos);
        }
    }

    public boolean takeCacheMiss() {
        long missTime = this.cacheMissTime;
        if (missTime == 0L || System.currentTimeMillis() - missTime < 1000L) {
            return false;
        }
        this.cacheMissTime = 0L;
        return true;
    }

    public void requestRegion(int regionX, int regionZ) {
        if (this.world == null) {
            return;
        }
        String key = regionX + "," + regionZ;
        CachedRegion region = this.cachedRegions.get(key);
        if (region == null) {
            this.requestRegion(this.world, key, regionX, regionZ);
        } else if (region != CachedRegion.EMPTY_REGION && !region.isLoaded()) {
            region.refresh(false);
        }
    }

    private void requestRegion(ClientLevel requestWorld, String key, int regionX, int regionZ) {
        int generation = this.regionGeneration;
        synchronized (this.cachedRegions) {
            if (requestWorld == null || requestWorld != this.world || this.cachedRegions.containsKey(key) || this.subworldPending()) {
                return;
            }
            long now = System.currentTimeMillis();
            this.pendingRequests.entrySet().removeIf(entry -> entry.getKey().isLoaded() || now - entry.getValue() > PENDING_REQUEST_TIMEOUT || this.cachedRegions.get(entry.getKey().getKey()) != entry.getKey());
            if (this.pendingRequests.size() >= MAX_PENDING_REQUESTS) {
                return;
            }
            String worldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentWorldName();
            String subWorldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
            synchronized (this.cachedRegionsPool) {
                if (generation != this.regionGeneration) {
                    return;
                }
                CachedRegion cachedRegion = new CachedRegion(this, key, requestWorld, worldName, subWorldName, regionX, regionZ);
                this.cachedRegions.put(key, cachedRegion);
                this.cachedRegionsPool.add(cachedRegion);
                this.pendingRequests.put(cachedRegion, now);
                cachedRegion.refresh(false);
            }
        }
        this.queuedChangedChunks = true;
    }

    public boolean subworldPending() {
        return subworldPending(VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false), this.subworldPendingUntil, System.currentTimeMillis());
    }

    static boolean subworldPending(String subworld, long pendingUntil, long now) {
        return subworld.isEmpty() && now < pendingUntil;
    }

    public long getChunkChangedAt(int chunkX, int chunkZ) {
        return Math.max(this.chunkChanges.getOrDefault((long) chunkX << 32 | (chunkZ & 0xFFFFFFFFL), 0L), this.columnStore.changedAt(chunkX, chunkZ));
    }

    void markChunkChanged(int chunkX, int chunkZ) {
        this.chunkChanges.put((long) chunkX << 32 | (chunkZ & 0xFFFFFFFFL), Util.getMillis());
    }

    public boolean isRegionLoaded(int blockX, int blockZ) {
        int x = (int) Math.floor(blockX / 256.0F);
        int z = (int) Math.floor(blockZ / 256.0F);
        CachedRegion cachedRegion = this.cachedRegions.get(x + "," + z);
        return cachedRegion != null && cachedRegion.isLoaded();
    }

    public int getHeightAt(int blockX, int blockZ) {
        int x = (int) Math.floor(blockX / 256.0F);
        int z = (int) Math.floor(blockZ / 256.0F);
        CachedRegion cachedRegion = this.cachedRegions.get(x + "," + z);
        return cachedRegion == null ? Short.MIN_VALUE : cachedRegion.getHeightAt(blockX, blockZ);
    }

    public void debugLog(int blockX, int blockZ) {
        int x = (int) Math.floor(blockX / 256.0F);
        int z = (int) Math.floor(blockZ / 256.0F);
        CachedRegion cachedRegion = this.cachedRegions.get(x + "," + z);
        if (cachedRegion == null) {
            VoxelConstants.getLogger().info("No Region " + x + "," + z + " at " + blockX + "," + blockZ);
        } else {
            VoxelConstants.getLogger().info("Info for region " + x + "," + z + " block " + blockX + "," + blockZ);
            int localx = blockX - x * 256;
            int localz = blockZ - z * 256;
            CompressibleMapData data = cachedRegion.getMapData();
            if (data == null) {
                VoxelConstants.getLogger().info("  No map data!");
            } else {
                VoxelConstants.getLogger().info("  Base: " + data.getHeight(localx, localz) + " Block: " + data.getBlockstate(localx, localz) + " Light: " + Integer.toHexString(data.getLight(localx, localz)));
                VoxelConstants.getLogger().info("  Foilage: " + data.getFoliageHeight(localx, localz) + " Block: " + data.getFoliageBlockstate(localx, localz) + " Light: " + Integer.toHexString(data.getFoliageLight(localx, localz)));
                VoxelConstants.getLogger().info("  Ocean Floor: " + data.getOceanFloorHeight(localx, localz) + " Block: " + data.getOceanFloorBlockstate(localx, localz) + " Light: " + Integer.toHexString(data.getOceanFloorLight(localx, localz)));
                VoxelConstants.getLogger().info("  Transparent: " + data.getTransparentHeight(localx, localz) + " Block: " + data.getTransparentBlockstate(localx, localz) + " Light: " + Integer.toHexString(data.getTransparentLight(localx, localz)));
                VoxelConstants.getLogger().info("  Biome: " + world.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getKey(data.getBiome(localx, localz)) + " (" + data.getBiomeId(localx, localz) + ")");
            }
        }
    }

    private record ChunkWithAge(LevelChunk chunk, int tick) {}
    private record RegionCoordinates(int x, int z) {}
}
