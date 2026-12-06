package com.mamiyaotaru.voxelmap.persistent;

import com.google.common.io.ByteStreams;
import net.minecraft.client.renderer.DimensionSpecialEffects;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mamiyaotaru.voxelmap.SettingsAndLightingChangeNotifier;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.util.BiomeParser;
import com.mamiyaotaru.voxelmap.util.BlockStateParser;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import com.mamiyaotaru.voxelmap.util.GameVariableAccessShim;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Properties;
import java.util.Scanner;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.locks.ReentrantLock;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEngine;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.apache.logging.log4j.Level;

public class CachedRegion {
    private final static int CHUNKS_WIDTH = 16;
    private final static int CHUNK_BLOCKS = 16;
    public final static int REGION_WIDTH = CHUNKS_WIDTH * CHUNK_BLOCKS;
    public static final int FOG_EDGE = 10;
    public static final int FOG_COLOR = 0xFF222222;
    public static final EmptyCachedRegion EMPTY_REGION = new EmptyCachedRegion();

    private long mostRecentView;
    private long mostRecentChange;
    private final PersistentMap persistentMap;
    private String key;
    private final ClientLevel world;
    private String subworldName;
    private String worldNamePathPart;
    private String subworldNamePathPart = "";
    private String dimensionNamePathPart;
    private boolean underground;
    private int x;
    private int z;
    private boolean empty = true;
    private volatile boolean liveChunksUpdated;
    private final boolean[] liveChunkUpdateQueued = new boolean[CHUNKS_WIDTH * CHUNKS_WIDTH];
    private final boolean[] chunkUpdateQueued = new boolean[CHUNKS_WIDTH * CHUNKS_WIDTH];
    private CompressibleMapRegionTexture image;
    private CompressibleMapData data;
    final MutableBlockPos blockPos = new MutableBlockPos(0, 0, 0);
    final MutableBlockPos loopBlockPos = new MutableBlockPos(0, 0, 0);
    Future<?> future;
    private final ReentrantLock threadLock = new ReentrantLock();
    boolean displayOptionsChanged;
    boolean imageChanged;
    boolean refreshQueued;
    boolean refreshingImage;
    boolean dataUpdated;
    boolean dataUpdateQueued;
    boolean loaded;
    volatile boolean closed;
    private boolean queuedToCompress;
    final boolean debug = false;

    public CachedRegion() {
        this.world = null;
        this.persistentMap = null;
    }

    public CachedRegion(PersistentMap persistentMap, String key, ClientLevel world, String worldName, String subworldName, int x, int z) {
        this.persistentMap = persistentMap;
        this.key = key;
        this.world = world;
        this.subworldName = subworldName;
        this.worldNamePathPart = TextUtils.scrubNameFile(worldName);
        if (!Objects.equals(subworldName, "")) {
            this.subworldNamePathPart = TextUtils.scrubNameFile(subworldName) + "/";
        }

        String dimensionName = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(world).getStorageName();
        this.dimensionNamePathPart = TextUtils.scrubNameFile(dimensionName);
        this.underground = isUnderground(world, dimensionName);
        persistentMap.getSettingsAndLightingChangeNotifier().addObserver(this);
        this.x = x;
        this.z = z;
        Arrays.fill(this.liveChunkUpdateQueued, false);
        Arrays.fill(this.chunkUpdateQueued, false);
    }

    static boolean isUnderground(ClientLevel world, String dimensionName) {
        return !DimensionSpecialEffects.forType(world.dimensionType()).constantAmbientLight() && !world.dimensionType().hasSkyLight() || world.dimensionType().hasCeiling() || dimensionName.toLowerCase().contains("erebus");
    }

    public void renameSubworld(String oldName, String newName) {
        if (oldName.equals(this.subworldName)) {
            this.closed = true;
            this.threadLock.lock();

            try {
                this.subworldName = newName;
                if (!Objects.equals(this.subworldName, "")) {
                    this.subworldNamePathPart = TextUtils.scrubNameFile(this.subworldName) + "/";
                }
            } catch (Exception ignored) {
            } finally {
                this.threadLock.unlock();
                this.closed = false;
            }
        }

    }

    public void registerChangeAt(int chunkX, int chunkZ) {
        chunkX -= this.x * CHUNKS_WIDTH;
        chunkZ -= this.z * CHUNKS_WIDTH;
        this.dataUpdateQueued = true;
        int index = chunkZ * CHUNKS_WIDTH + chunkX;
        this.liveChunkUpdateQueued[index] = true;
    }

    public void notifyOfActionableChange(SettingsAndLightingChangeNotifier notifier) {
        this.displayOptionsChanged = true;
    }

    public synchronized void refresh(boolean forceCompress) {
        if (this.closed) {
            return;
        }
        this.mostRecentView = System.currentTimeMillis();
        if (this.future != null && (this.future.isDone() || this.future.isCancelled())) {
            this.refreshQueued = false;
        }

        if (!this.refreshQueued) {
            this.refreshQueued = true;
            if (this.loaded && !this.dataUpdated && !this.dataUpdateQueued && !this.displayOptionsChanged) {
                this.refreshQueued = false;
            } else {
                RefreshRunnable regionProcessingRunnable = new RefreshRunnable(forceCompress);
                this.future = ThreadManager.executorService.submit(regionProcessingRunnable);
            }

        }
    }

    public void handleChangedChunk(LevelChunk chunk) {
        int chunkX = chunk.getPos().x - this.x * CHUNKS_WIDTH;
        int chunkZ = chunk.getPos().z - this.z * CHUNKS_WIDTH;
        int index = chunkZ * CHUNKS_WIDTH + chunkX;
        if (!this.chunkUpdateQueued[index]) {
            this.chunkUpdateQueued[index] = true;
            this.mostRecentView = System.currentTimeMillis();
            this.mostRecentChange = this.mostRecentView;
            FillChunkRunnable fillChunkRunnable = new FillChunkRunnable(chunk);
            ThreadManager.executorService.execute(fillChunkRunnable);
        }
    }

    private void load() {
        this.data = new CompressibleMapData(world);
        this.image = new CompressibleMapRegionTexture();
        this.loadCachedData();
        this.loadCurrentData(this.world);

        this.loaded = true;
    }

    private void loadCurrentData(ClientLevel world) {
        for (int chunkX = 0; chunkX < CHUNKS_WIDTH; ++chunkX) {
            for (int chunkZ = 0; chunkZ < CHUNKS_WIDTH; ++chunkZ) {
                LevelChunk chunk = world.getChunk(this.x * CHUNKS_WIDTH + chunkX, this.z * CHUNKS_WIDTH + chunkZ);
                if (chunk != null && !chunk.isEmpty() && world.hasChunk(this.x * CHUNKS_WIDTH + chunkX, this.z * CHUNKS_WIDTH + chunkZ) && this.isSurroundedByLoaded(chunk)) {
                    this.loadChunkData(chunk, chunkX, chunkZ);
                }
            }
        }

    }

    private void loadModifiedData() {
        for (int chunkX = 0; chunkX < CHUNKS_WIDTH; ++chunkX) {
            for (int chunkZ = 0; chunkZ < CHUNKS_WIDTH; ++chunkZ) {
                if (this.liveChunkUpdateQueued[chunkZ * CHUNKS_WIDTH + chunkX]) {
                    this.liveChunkUpdateQueued[chunkZ * CHUNKS_WIDTH + chunkX] = false;
                    LevelChunk chunk = this.world.getChunk(this.x * CHUNKS_WIDTH + chunkX, this.z * CHUNKS_WIDTH + chunkZ);
                    if (chunk != null && !chunk.isEmpty() && this.world.hasChunk(this.x * CHUNKS_WIDTH + chunkX, this.z * CHUNKS_WIDTH + chunkZ)) {
                        this.loadChunkData(chunk, chunkX, chunkZ);
                    }
                }
            }
        }

    }

    private void loadChunkData(LevelChunk chunk, int chunkX, int chunkZ) {
        boolean isEmpty = this.isChunkEmptyOrUnlit(chunk);
        boolean isSurroundedByLoaded = this.isSurroundedByLoaded(chunk);
        if (!this.closed && this.world == GameVariableAccessShim.getWorld() && !isEmpty && isSurroundedByLoaded) {
            this.doLoadChunkData(chunk, chunkX, chunkZ);
        }

    }

    private void doLoadChunkData(LevelChunk chunk, int chunkX, int chunkZ) {
        for (int t = 0; t < CHUNK_BLOCKS; ++t) {
            for (int s = 0; s < CHUNK_BLOCKS; ++s) {
                this.persistentMap.getAndStoreData(this.data, chunk.getLevel(), chunk, this.blockPos, this.underground, this.x * REGION_WIDTH, this.z * REGION_WIDTH, chunkX * CHUNK_BLOCKS + t, chunkZ * CHUNK_BLOCKS + s);
            }
        }
        if (this.data.takeChanged()) {
            this.persistentMap.markChunkChanged(this.x * CHUNKS_WIDTH + chunkX, this.z * CHUNKS_WIDTH + chunkZ);
        }

        this.empty = false;
        this.liveChunksUpdated = true;
        this.dataUpdated = true;
    }

    private boolean isChunkEmptyOrUnlit(LevelChunk chunk) {
        if (this.isChunkEmpty(chunk)) {
            return true;
        }
        return !isLightReady(chunk);
    }

    public static boolean isLightReady(LevelChunk chunk) {
        long section = SectionPos.asLong(chunk.getPos().x, chunk.getHighestSectionPosition() >> 4, chunk.getPos().z);
        LevelLightEngine lightEngine = chunk.getLevel().getChunkSource().getLightEngine();
        return isLightApplied(lightEngine.getLayerListener(LightLayer.BLOCK), section);
    }

    private static boolean isLightApplied(LayerLightEventListener listener, long section) {
        return !(listener instanceof LayerLightEngine) || ((LayerLightEngine<?, ?>) listener).storage.getDataLayer(section, false) != null;
    }

    private boolean isChunkEmpty(LevelChunk chunk) {
        return this.closed || chunk.isEmpty() || !chunk.getStatus().isOrAfter(ChunkStatus.FULL);
    }

    public boolean isSurroundedByLoaded(LevelChunk chunk) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        boolean neighborsLoaded = !chunk.isEmpty() && VoxelConstants.getPlayer().level.hasChunk(chunkX, chunkZ);

        for (int t = chunkX - 1; t <= chunkX + 1 && neighborsLoaded; ++t) {
            for (int s = chunkZ - 1; s <= chunkZ + 1 && neighborsLoaded; ++s) {
                LevelChunk neighborChunk = VoxelConstants.getPlayer().level.getChunk(t, s);
                neighborsLoaded = neighborChunk != null && !neighborChunk.isEmpty() && VoxelConstants.getPlayer().level.hasChunk(t, s);
            }
        }

        return neighborsLoaded;
    }

    static int readCachedData(File cachedRegionFile, ClientLevel world, CompressibleMapData data) throws IOException {
        try (ZipFile zFile = new ZipFile(cachedRegionFile)) {
            ZipEntry ze = zFile.getEntry("data");
            InputStream is = zFile.getInputStream(ze);
            byte[] decompressedByteData = ByteStreams.toByteArray(is);
            is.close();
            ze = zFile.getEntry("key");
            is = zFile.getInputStream(ze);
            BiMap<BlockState, Integer> blockstateMap = HashBiMap.create();
            Scanner sc = new Scanner(is);

            while (sc.hasNextLine()) {
                BlockStateParser.parseLine(sc.nextLine(), blockstateMap);
            }
            sc.close();
            is.close();

            BiMap<Biome, Integer> biomeMap = HashBiMap.create();
            ze = zFile.getEntry("biomes");
            if (ze != null) {
                is = zFile.getInputStream(ze);
                sc = new Scanner(is);

                while (sc.hasNextLine()) {
                    BiomeParser.parseLine(world, sc.nextLine(), biomeMap);
                }
            } else {
                BiomeParser.populateLegacyBiomeMap(world, biomeMap);
            }

            sc.close();
            is.close();
            int version = 1;
            ze = zFile.getEntry("control");
            if (ze != null) {
                is = zFile.getInputStream(ze);
                if (is != null) {
                    Properties properties = new Properties();
                    properties.load(is);
                    String versionString = properties.getProperty("version", "1");

                    try {
                        version = Integer.parseInt(versionString);
                    } catch (NumberFormatException ignored) {}

                    is.close();
                }
            }

            if (decompressedByteData.length == data.getExpectedDataLength(version)) {
                data.setData(decompressedByteData, blockstateMap, biomeMap, version);
                return version;
            }
            VoxelConstants.getLogger().warn("failed to load data from " + cachedRegionFile.getPath());
            return -version;
        }
    }

    private void loadCachedData() {
        try {
            File cachedRegionFileDir = VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir(this.subworldNamePathPart + this.dimensionNamePathPart);
            cachedRegionFileDir.mkdirs();
            File cachedRegionFile = new File(cachedRegionFileDir, "/" + this.key + ".zip");
            ThreadManager.awaitSave(cachedRegionFile.toPath());
            if (cachedRegionFile.exists()) {
                int version = readCachedData(cachedRegionFile, this.world, this.data);
                if (version > 0) {
                    this.empty = false;
                    this.dataUpdated = true;
                }
                if (Math.abs(version) < 2) {
                    this.liveChunksUpdated = true;
                }
            }
        } catch (Exception ex) {
            VoxelConstants.getLogger().error("Failed to load region file for " + this.x + "," + this.z + " in " + this.worldNamePathPart + "/" + this.subworldNamePathPart + this.dimensionNamePathPart, ex);
        }

    }

    private void saveData(boolean newThread) {
        if (this.liveChunksUpdated && !this.worldNamePathPart.isEmpty()) {
            this.liveChunksUpdated = false;
            File target = new File(VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir(this.subworldNamePathPart + this.dimensionNamePathPart), this.key + ".zip");
            if (newThread) {
                try {
                    ThreadManager.submitSave(target.toPath(), () -> {
                        if (VoxelConstants.DEBUG) {
                            VoxelConstants.getLogger().info("Saving region file for " + CachedRegion.this.x + "," + CachedRegion.this.z + " in " + CachedRegion.this.worldNamePathPart + "/" + CachedRegion.this.subworldNamePathPart + CachedRegion.this.dimensionNamePathPart);
                        }
                        CachedRegion.this.threadLock.lock();

                        try {
                            CachedRegion.this.doSave(target);
                        } catch (Exception ex) {
                            CachedRegion.this.liveChunksUpdated = true;
                            VoxelConstants.getLogger().error("Failed to save region file for " + CachedRegion.this.x + "," + CachedRegion.this.z + " in " + CachedRegion.this.worldNamePathPart + "/" + CachedRegion.this.subworldNamePathPart + CachedRegion.this.dimensionNamePathPart, ex);
                        } finally {
                            CachedRegion.this.threadLock.unlock();
                        }
                        if (VoxelConstants.DEBUG) {
                            VoxelConstants.getLogger().info("Finished saving region file for " + CachedRegion.this.x + "," + CachedRegion.this.z + " in " + CachedRegion.this.worldNamePathPart + "/" + CachedRegion.this.subworldNamePathPart + CachedRegion.this.dimensionNamePathPart + " ("
                                    + ThreadManager.saveExecutorService.getQueue().size() + ")");
                        }
                    });
                } catch (RejectedExecutionException ex) {
                    this.liveChunksUpdated = true;
                    VoxelConstants.getLogger().error("Could not queue region save for " + this.x + "," + this.z, ex);
                }
            } else {
                try {
                    this.doSave(target);
                } catch (Exception ex) {
                    this.liveChunksUpdated = true;
                    VoxelConstants.getLogger().error(ex);
                }
            }
        }

    }

    private void doSave(File cachedRegionFile) throws IOException {
        BiMap<BlockState, Integer> stateToInt = this.data.getStateToInt();
        BiMap<Biome, Integer> biomeToInt = this.data.getBiomeToInt();
        byte[] byteArray = this.data.getData();
        if (byteArray.length == this.data.getExpectedDataLength(CompressibleMapData.DATA_VERSION)) {
            cachedRegionFile.getParentFile().mkdirs();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(byteArray.length + 4096);
            try (ZipOutputStream zos = new ZipOutputStream(bytes)) {
                ZipEntry ze = new ZipEntry("data");
                ze.setSize(byteArray.length);
                zos.putNextEntry(ze);
                zos.write(byteArray);
                zos.closeEntry();
                if (stateToInt != null) {
                    StringBuilder stringBuffer = new StringBuilder();

                    for (Entry<BlockState, Integer> entry : stateToInt.entrySet()) {
                        String nextLine = entry.getValue() + " " + BlockStateParser.modernStateString(entry.getKey().toString()) + "\r\n";
                        stringBuffer.append(nextLine);
                    }

                    byte[] keyByteArray = String.valueOf(stringBuffer).getBytes();
                    ze = new ZipEntry("key");
                    ze.setSize(keyByteArray.length);
                    zos.putNextEntry(ze);
                    zos.write(keyByteArray);
                    zos.closeEntry();
                }
                if (biomeToInt != null) {
                    StringBuilder stringBuffer = new StringBuilder();

                    for (Entry<Biome, Integer> entry : biomeToInt.entrySet()) {
                        try {
                            String nextLine = entry.getValue() + " " + world.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getKey(entry.getKey()).toString() + "\r\n";
                            stringBuffer.append(nextLine);
                        } catch (NullPointerException ex) {
                            VoxelConstants.getLogger().warn("Nullpointer for Biome: " + entry.getValue() + " at " + this.x + "," + this.z + " in " + this.worldNamePathPart + "/" + this.subworldNamePathPart + this.dimensionNamePathPart);
                        }
                    }

                    byte[] keyByteArray = String.valueOf(stringBuffer).getBytes();
                    ze = new ZipEntry("biomes");
                    ze.setSize(keyByteArray.length);
                    zos.putNextEntry(ze);
                    zos.write(keyByteArray);
                    zos.closeEntry();
                }

                String nextLine = "version:" + CompressibleMapData.DATA_VERSION + "\r\n";
                byte[] keyByteArray = nextLine.getBytes();
                ze = new ZipEntry("control");
                ze.setSize(keyByteArray.length);
                zos.putNextEntry(ze);
                zos.write(keyByteArray);
                zos.closeEntry();
            }
            ThreadManager.writeAtomically(cachedRegionFile.toPath(), bytes.toByteArray());
        } else {
            VoxelConstants.getLogger().warn("Data array wrong size: " + byteArray.length + "for " + this.x + "," + this.z + " in " + this.worldNamePathPart + "/" + this.subworldNamePathPart + this.dimensionNamePathPart);
        }

    }

    private void fillImage() {
        int[] colors = new int[REGION_WIDTH * REGION_WIDTH];
        for (int t = 0; t < REGION_WIDTH; ++t) {
            for (int s = 0; s < REGION_WIDTH; ++s) {
                colors[s * REGION_WIDTH + t] = this.persistentMap.getPixelColor(this.data, this.world, this.blockPos, this.loopBlockPos, this.underground, 8, this.x * REGION_WIDTH, this.z * REGION_WIDTH, t, s);
            }
        }
        this.image.setFog(FogMask.build(colors, REGION_WIDTH));
        for (int t = 0; t < REGION_WIDTH; ++t) {
            for (int s = 0; s < REGION_WIDTH; ++s) {
                this.image.setRGB(t, s, colors[s * REGION_WIDTH + t]);
            }
        }
        this.image.generateMipmaps();
    }

    private void saveImage() {
        if (!this.empty && this.image != null) {

            File imageFileDir = VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir(this.subworldNamePathPart + this.dimensionNamePathPart + "/images/z1");
            imageFileDir.mkdirs();
            final File imageFile = new File(imageFileDir, this.key + ".png");
                       
            if (this.liveChunksUpdated || !imageFile.exists()) {
                NativeImage toSave = new NativeImage(REGION_WIDTH, REGION_WIDTH, false);
                toSave.copyFrom(this.image.getData());
                try {
                    ThreadManager.submitSave(imageFile.toPath(), () -> {
                        try {
                            toSave.writeToFile(imageFile);
                        } catch (IOException e) {
                            VoxelConstants.getLogger().error(e);
                        } finally {
                            toSave.close();
                        }
                    });
                } catch (RejectedExecutionException e) {
                    toSave.close();
                    VoxelConstants.getLogger().error("Could not queue region image save for " + this.x + "," + this.z, e);
                }
            }
        }

    }

    public long getMostRecentView() {
        return this.mostRecentView;
    }

    public long getMostRecentChange() {
        return this.mostRecentChange;
    }

    public String getKey() {
        return this.key;
    }

    public int getX() {
        return this.x;
    }

    public int getZ() {
        return this.z;
    }

    public int getWidth() {
        return REGION_WIDTH;
    }

    public ResourceLocation getTextureLocation(float zoom) {
        if (this.image != null && !this.closed) {
            if (!this.refreshingImage) {
                synchronized (this.image) {
                    if (this.imageChanged) {
                        this.imageChanged = false;
                        this.image.uploadToTexture();
                    }
                }
            }

            return this.image.getTextureLocation(zoom);
        } else {
            return null;
        }
    }

    public ResourceLocation getFogLocation() {
        return this.image != null && !this.closed ? this.image.getFogLocation() : null;
    }

    public CompressibleMapData getMapData() {
        return this.data;
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public boolean isEmpty() {
        return this.empty;
    }

    boolean hasUnsavedChanges() {
        return this.liveChunksUpdated && this.loaded && !this.closed;
    }

    public boolean isUnderground() {
        return this.underground;
    }

    public int getHeightAt(int blockX, int blockZ) {
        int x = blockX - this.x * REGION_WIDTH;
        int z = blockZ - this.z * REGION_WIDTH;
        int y = this.data == null ? Short.MIN_VALUE : this.data.getHeight(x, z);
        if (this.underground && y == 255) {
            y = CommandUtils.getSafeHeight(blockX, 64, blockZ, this.world);
        }

        return y;
    }

    public void compress() {
        if (this.data != null && !this.isCompressed() && !this.queuedToCompress) {
            this.queuedToCompress = true;
            ThreadManager.executorService.execute(() -> {
                if (this.threadLock.tryLock()) {
                    try {
                        this.compressData();
                    } catch (RuntimeException ignored) {
                    } finally {
                        this.threadLock.unlock();
                    }
                }

                this.queuedToCompress = false;
            });
        }

    }

    private void compressData() {
        this.data.compress();
    }

    private boolean isCompressed() {
        return this.data.isCompressed();
    }

    public void cleanup() {
        synchronized (this) {
            this.closed = true;
            if (this.future != null) {
                this.future.cancel(false);
            }
        }
        this.queuedToCompress = true;

        this.persistentMap.getSettingsAndLightingChangeNotifier().removeObserver(this);
        if (this.image != null) {
            this.threadLock.lock();
            try {
                if (this.persistentMap.getOptions().outputImages) {
                    this.saveImage();
                }
                this.image.deleteTexture();
            } finally {
                this.threadLock.unlock();
            }
        }

        this.saveData(true);
    }

    private final class FillChunkRunnable implements Runnable {
        private final LevelChunk chunk;
        private final int index;

        private FillChunkRunnable(LevelChunk chunk) {
            this.chunk = chunk;
            int chunkX = chunk.getPos().x - CachedRegion.this.x * CHUNKS_WIDTH;
            int chunkZ = chunk.getPos().z - CachedRegion.this.z * CHUNKS_WIDTH;
            this.index = chunkZ * CHUNKS_WIDTH + chunkX;
        }

        @Override
        public void run() {
            CachedRegion.this.threadLock.lock();

            try {
                if (!CachedRegion.this.loaded) {
                    CachedRegion.this.load();
                }

                int chunkX = this.chunk.getPos().x - CachedRegion.this.x * CHUNKS_WIDTH;
                int chunkZ = this.chunk.getPos().z - CachedRegion.this.z * CHUNKS_WIDTH;
                CachedRegion.this.loadChunkData(this.chunk, chunkX, chunkZ);
            } catch (Exception ex) {
                VoxelConstants.getLogger().log(Level.ERROR, "Error in FillChunkRunnable", ex);
            } finally {
                CachedRegion.this.threadLock.unlock();
                CachedRegion.this.chunkUpdateQueued[this.index] = false;
            }

        }
    }

    private final class RefreshRunnable implements Runnable {
        private final boolean forceCompress;

        private RefreshRunnable(boolean forceCompress) { this.forceCompress = forceCompress; }

        @Override
        public void run() {
            CachedRegion.this.mostRecentChange = System.currentTimeMillis();
            CachedRegion.this.threadLock.lock();

            try {
                if (!CachedRegion.this.loaded) {
                    CachedRegion.this.load();
                }

                if (CachedRegion.this.dataUpdateQueued) {
                    CachedRegion.this.loadModifiedData();
                    CachedRegion.this.dataUpdateQueued = false;
                }

                while (CachedRegion.this.dataUpdated || CachedRegion.this.displayOptionsChanged) {
                    CachedRegion.this.dataUpdated = false;
                    CachedRegion.this.displayOptionsChanged = false;
                    CachedRegion.this.refreshingImage = true;
                    synchronized (CachedRegion.this.image) {
                        CachedRegion.this.fillImage();
                        CachedRegion.this.imageChanged = true;
                    }
                    CachedRegion.this.refreshingImage = false;
                }

                if (this.forceCompress) {
                    CachedRegion.this.compressData();
                }
            } catch (Exception var8) {
                VoxelConstants.getLogger().error("Exception loading region: " + var8.getLocalizedMessage(), var8);
            } finally {
                CachedRegion.this.threadLock.unlock();
                CachedRegion.this.refreshQueued = false;
            }

        }
    }
}
