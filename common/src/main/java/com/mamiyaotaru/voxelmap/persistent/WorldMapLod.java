package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;

import com.mamiyaotaru.voxelmap.util.ARGB;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import net.minecraft.client.multiplayer.WorldClient;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.util.ResourceLocation;

final class WorldMapLod {
    static final int TILE = 256;
    static final int LEVELS = 5;
    static final int REGION_TEXELS = 32;
    static final int L0_REGIONS = TILE / REGION_TEXELS;
    static final int MAX_TEXTURES = 512;
    static final int MAX_VISIBLE = 320;
    private static final int SAMPLES = REGION_TEXELS * 2;
    private static final String VERSION = "v3";
    private static final int UPLOADS_PER_FRAME = 8;
    private static final long RESCAN_MS = 15000L;
    private static final long FLUSH_MS = 3000L;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "VoxelMap World Map LOD");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    @Desugar
    record Key(int level, int x, int z) {
    }

    @Desugar
    private record Tile(Key key, ResourceLocation id, ConfiguredDynamicTexture texture) {
    }

    @Desugar
    private record Job(int x, int z, List<int[]> stale, List<int[]> all, boolean full) {
    }

    private final PersistentMap map;
    private final WorldClient world;
    final File cacheDir;
    final String style;
    private final File lodDir;
    final boolean underground;
    private final Lru<Key, Tile> textures = new Lru<>(MAX_TEXTURES, this::release);
    private final Set<Key> resident = ConcurrentHashMap.newKeySet();
    private final Set<Key> requested = ConcurrentHashMap.newKeySet();
    private final Set<Key> missing = ConcurrentHashMap.newKeySet();
    private final LinkedBlockingDeque<Key> loads = new LinkedBlockingDeque<>();
    private final ConcurrentHashMap<Key, int[]> uploads = new ConcurrentHashMap<>();
    private final Map<Key, int[]> ancestors = new HashMap<>();
    private final Set<Key> dirtyAncestors = new HashSet<>();
    private final Set<Key> provisional = new HashSet<>();
    private final MutableBlockPos blockPos = new MutableBlockPos(0, 0, 0);
    private final MutableBlockPos loopBlockPos = new MutableBlockPos(0, 0, 0);
    private volatile boolean closed;
    private volatile boolean scanning;
    private volatile boolean scanRequested = true;
    private volatile float viewX;
    private volatile float viewZ;
    private long lastScanRequest = System.currentTimeMillis();
    private long lastFlush;

    WorldMapLod(PersistentMap map, WorldClient world, File cacheDir, String style, boolean underground) {
        this.map = map;
        this.world = world;
        this.cacheDir = cacheDir;
        this.style = style;
        this.lodDir = new File(cacheDir, "lod/" + VERSION + "/" + style);
        this.underground = underground;
        WORKER.execute(this::run);
    }

    static int blocksPerTexel(int level) {
        return (CachedRegion.REGION_WIDTH / REGION_TEXELS) << level;
    }

    static int tileBlocks(int level) {
        return TILE * blocksPerTexel(level);
    }

    static int levelFor(float pixelsPerBlock) {
        for (int level = LEVELS - 1; level > 0; level--) {
            if (blocksPerTexel(level) * pixelsPerBlock <= 1.001F) {
                return level;
            }
        }
        return 0;
    }

    static int maxTiles(float width, float height, int level) {
        int span = tileBlocks(level);
        return ((int) Math.ceil(width / span) + 1) * ((int) Math.ceil(height / span) + 1);
    }

    static int[] downsample(int[] src, int width, int factor) {
        int out = width / factor;
        int[] dst = new int[out * (src.length / width / factor)];
        downsampleInto(src, width, factor, dst, out, 0, 0);
        return dst;
    }

    static void downsampleInto(int[] src, int width, int factor, int[] dst, int dstWidth, int offsetX, int offsetY) {
        int height = src.length / width;
        int count = factor * factor;
        for (int y = 0; y < height / factor; y++) {
            for (int x = 0; x < width / factor; x++) {
                long a = 0;
                long r = 0;
                long g = 0;
                long b = 0;
                for (int sy = y * factor; sy < (y + 1) * factor; sy++) {
                    for (int sx = x * factor; sx < (x + 1) * factor; sx++) {
                        int c = src[sy * width + sx];
                        int ca = c >>> 24;
                        a += ca;
                        r += (c >> 16 & 0xFF) * ca;
                        g += (c >> 8 & 0xFF) * ca;
                        b += (c & 0xFF) * ca;
                    }
                }
                dst[(offsetY + y) * dstWidth + offsetX + x] = a == 0 ? 0 : (int) (a / count) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
            }
        }
    }

    void draw(GuiGraphics graphics, float minX, float minZ, float maxX, float maxZ, float pixelsPerBlock, int tint) {
        this.processUploads();
        this.viewX = (minX + maxX) / 2.0F;
        this.viewZ = (minZ + maxZ) / 2.0F;
        long now = System.currentTimeMillis();
        if (now - this.lastScanRequest > RESCAN_MS) {
            this.lastScanRequest = now;
            this.scanRequested = true;
        }
        int level = levelFor(pixelsPerBlock);
        float viewWidth = Minecraft.getMinecraft().displayWidth / pixelsPerBlock;
        float viewHeight = Minecraft.getMinecraft().displayHeight / pixelsPerBlock;
        int span;
        int x0;
        int x1;
        int z0;
        int z1;
        while (true) {
            span = tileBlocks(level);
            x0 = Math.floorDiv((int) Math.floor(minX), span);
            x1 = Math.floorDiv((int) Math.ceil(maxX) - 1, span);
            z0 = Math.floorDiv((int) Math.floor(minZ), span);
            z1 = Math.floorDiv((int) Math.ceil(maxZ) - 1, span);
            if (level == LEVELS - 1 || maxTiles(viewWidth, viewHeight, level) <= MAX_VISIBLE) {
                break;
            }
            level++;
        }
        for (int tz = z0; tz <= z1; tz++) {
            for (int tx = x0; tx <= x1; tx++) {
                Key key = new Key(level, tx, tz);
                Tile tile = this.tile(key);
                if (tile != null) {
                    VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, tile.id(), tx * span, tz * span, 0.0F, 0.0F, span, span, TILE, TILE, TILE, TILE, tint);
                    continue;
                }
                if (this.missing.contains(key)) {
                    continue;
                }
                for (int up = level + 1; up < LEVELS; up++) {
                    int ratio = 1 << (up - level);
                    int ax = Math.floorDiv(tx, ratio);
                    int az = Math.floorDiv(tz, ratio);
                    Tile parent = this.tile(new Key(up, ax, az));
                    if (parent != null) {
                        int size = TILE / ratio;
                        VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, parent.id(), tx * span, tz * span, (tx - ax * ratio) * size, (tz - az * ratio) * size, span, span, size, size, TILE, TILE, tint);
                        break;
                    }
                }
            }
        }
    }

    private Tile tile(Key key) {
        Tile tile = this.textures.get(key);
        if (tile == null && !this.missing.contains(key) && this.requested.add(key)) {
            this.loads.add(key);
        }
        return tile;
    }

    private void processUploads() {
        int budget = UPLOADS_PER_FRAME;
        for (Key key : this.uploads.keySet()) {
            if (budget-- <= 0) {
                return;
            }
            int[] pixels = this.uploads.remove(key);
            if (pixels == null) {
                continue;
            }
            Tile tile = this.textures.get(key);
            if (tile != null) {
                fill(tile.texture().getPixels(), pixels);
                tile.texture().upload();
            } else {
                NativeImage image = new NativeImage(TILE, TILE, false);
                fill(image, pixels);
                ConfiguredDynamicTexture texture = new ConfiguredDynamicTexture(() -> "VoxelMap world map LOD", image);
                texture.setSampler(RenderUtils.getSampler(true, false));
                ResourceLocation id = new ResourceLocation(VoxelConstants.MOD_ID, "maplod/" + key.level + "/" + key.x() + "_" + key.z() + "_" + Integer.toHexString(System.identityHashCode(this)));
                Minecraft.getMinecraft().getTextureManager().loadTexture(id, texture);
                this.resident.add(key);
                this.textures.put(key, new Tile(key, id, texture));
            }
            this.requested.remove(key);
        }
    }

    private static void fill(NativeImage image, int[] pixels) {
        for (int i = 0; i < pixels.length; i++) {
            image.setPixelRGBA(i % TILE, i / TILE, ARGB.toABGR(pixels[i]));
        }
    }

    private void release(Tile tile) {
        this.resident.remove(tile.key());
        Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), tile.id());
    }

    void close() {
        this.closed = true;
        this.loads.clear();
        for (Tile tile : new ArrayList<>(this.textures.values())) {
            Legacy.deleteTexture(Minecraft.getMinecraft().getTextureManager(), tile.id());
        }
        this.textures.clear();
        this.resident.clear();
        this.uploads.clear();
    }

    long[] stats() {
        return new long[] { this.requested.size() + this.uploads.size(), this.textures.size(), this.scanning ? 1 : 0 };
    }

    static void deleteObsolete(File cacheDir) {
        File lod = new File(cacheDir, "lod");
        if (Files.isSymbolicLink(lod.toPath())) {
            return;
        }
        File[] dirs = lod.listFiles();
        if (dirs == null) {
            return;
        }
        for (File dir : dirs) {
            if (dir.getName().equals(VERSION)) {
                continue;
            }
            try (Stream<Path> paths = Files.walk(dir.toPath())) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (IOException | RuntimeException e) {
                VoxelConstants.getLogger().warn("Could not delete old world map LOD tiles " + dir.getPath(), e);
            }
        }
    }

    private void run() {
        try {
            deleteObsolete(this.cacheDir);
            while (!this.closed) {
                if (this.drainLoads()) {
                    continue;
                }
                if (this.scanRequested) {
                    this.scanRequested = false;
                    this.scanning = true;
                    try {
                        this.scan();
                    } finally {
                        this.scanning = false;
                    }
                    continue;
                }
                Key key = this.loads.poll(250, TimeUnit.MILLISECONDS);
                if (key != null) {
                    this.load(key);
                }
            }
        } catch (InterruptedException ignored) {
        } catch (RuntimeException | OutOfMemoryError e) {
            VoxelConstants.getLogger().error("World map LOD worker failed", e);
        } finally {
            this.flushAncestors(1L);
            this.uploads.clear();
        }
    }

    private boolean drainLoads() {
        boolean any = false;
        Key key;
        while (!this.closed && (key = this.loads.poll()) != null) {
            this.load(key);
            any = true;
        }
        return any;
    }

    private void load(Key key) {
        int[] pixels = this.readTile(key);
        if (pixels == null) {
            this.missing.add(key);
            this.requested.remove(key);
            return;
        }
        this.post(key, pixels);
    }

    private void post(Key key, int[] pixels) {
        if (!this.closed) {
            this.uploads.put(key, pixels.clone());
        }
    }

    private void publish(Key key, int[] pixels) {
        this.missing.remove(key);
        if (this.resident.contains(key) || this.requested.contains(key)) {
            this.post(key, pixels);
        }
    }

    private File tileFile(Key key) {
        return new File(this.lodDir, key.level + "/" + key.x() + "," + key.z() + ".png");
    }

    private int[] readTile(Key key) {
        File file = this.tileFile(key);
        if (!file.isFile()) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file.toPath()); NativeImage image = NativeImage.read(in)) {
            if (image.getWidth() != TILE || image.getHeight() != TILE) {
                throw new IOException("unexpected size");
            }
            int[] pixels = new int[TILE * TILE];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = ARGB.fromABGR(image.getPixelRGBA(i % TILE, i / TILE));
            }
            return pixels;
        } catch (IOException | RuntimeException e) {
            VoxelConstants.getLogger().warn("Could not read world map LOD tile " + file.getPath(), e);
            file.delete();
            return null;
        }
    }

    private void writeTile(Key key, int[] pixels, long modified) {
        File file = this.tileFile(key);
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (NativeImage image = new NativeImage(TILE, TILE, false)) {
            Files.createDirectories(file.getParentFile().toPath());
            fill(image, pixels);
            image.writeToFile(temp);
            temp.setLastModified(modified);
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException e) {
            temp.delete();
            file.delete();
            VoxelConstants.getLogger().warn("Could not write world map LOD tile " + file.getPath(), e);
        }
    }

    private void scan() {
        long start = System.currentTimeMillis();
        String[] names = this.cacheDir.list();
        if (names == null) {
            return;
        }
        Map<Key, List<int[]>> regionsByTile = new HashMap<>();
        Map<String, Long> modified = new HashMap<>();
        for (String name : names) {
            if (!name.endsWith(".zip")) {
                continue;
            }
            int comma = name.indexOf(',');
            try {
                int rx = Integer.parseInt(name.substring(0, comma));
                int rz = Integer.parseInt(name.substring(comma + 1, name.length() - 4));
                regionsByTile.computeIfAbsent(new Key(0, Math.floorDiv(rx, L0_REGIONS), Math.floorDiv(rz, L0_REGIONS)), k -> new ArrayList<>()).add(new int[] { rx, rz });
                modified.put(name, new File(this.cacheDir, name).lastModified());
            } catch (RuntimeException ignored) {
            }
        }
        List<Job> jobs = new ArrayList<>();
        for (Map.Entry<Key, List<int[]>> entry : regionsByTile.entrySet()) {
            Key key = entry.getKey();
            long tileTime = this.tileFile(key).lastModified();
            List<int[]> stale = new ArrayList<>();
            for (int[] region : entry.getValue()) {
                if (tileTime == 0L || modified.get(region[0] + "," + region[1] + ".zip") > tileTime) {
                    stale.add(region);
                }
            }
            if (!stale.isEmpty()) {
                jobs.add(new Job(key.x(), key.z(), stale, entry.getValue(), tileTime == 0L));
                continue;
            }
            for (int level = 1; level < LEVELS; level++) {
                int ratio = 1 << level;
                if (this.tileFile(new Key(level, Math.floorDiv(key.x(), ratio), Math.floorDiv(key.z(), ratio))).lastModified() < tileTime) {
                    jobs.add(new Job(key.x(), key.z(), stale, entry.getValue(), false));
                    break;
                }
            }
        }
        this.lastFlush = System.currentTimeMillis();
        while (!jobs.isEmpty() && !this.closed) {
            this.drainLoads();
            Job job = jobs.remove(this.nearest(jobs));
            this.process(job, start);
            if (System.currentTimeMillis() - this.lastFlush > FLUSH_MS) {
                this.flushAncestors(1L);
            }
        }
        if (this.closed) {
            this.flushAncestors(1L);
            return;
        }
        long now = System.currentTimeMillis();
        this.flushAncestors(now);
        for (Key key : this.provisional) {
            this.tileFile(key).setLastModified(now);
        }
        this.provisional.clear();
    }

    private int nearest(List<Job> jobs) {
        int span = tileBlocks(0);
        float cx = this.viewX / span - 0.5F;
        float cz = this.viewZ / span - 0.5F;
        int best = 0;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i < jobs.size(); i++) {
            float dx = jobs.get(i).x() - cx;
            float dz = jobs.get(i).z() - cz;
            float distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    private void process(Job job, long start) {
        Key key = new Key(0, job.x(), job.z());
        int[] pixels = job.full() ? null : this.readTile(key);
        List<int[]> stale = job.stale();
        if (pixels == null) {
            pixels = new int[TILE * TILE];
            stale = job.all();
        }
        long modified = start;
        for (int[] region : stale) {
            this.drainLoads();
            if (this.closed) {
                return;
            }
            int[] thumbnail;
            try {
                thumbnail = this.thumbnail(region[0], region[1]);
            } catch (IOException | RuntimeException e) {
                VoxelConstants.getLogger().warn("World map LOD could not read region " + region[0] + "," + region[1], e);
                modified = Math.min(modified, new File(this.cacheDir, region[0] + "," + region[1] + ".zip").lastModified() - 1L);
                continue;
            }
            int ox = (region[0] - job.x() * L0_REGIONS) * REGION_TEXELS;
            int oz = (region[1] - job.z() * L0_REGIONS) * REGION_TEXELS;
            for (int y = 0; y < REGION_TEXELS; y++) {
                for (int x = 0; x < REGION_TEXELS; x++) {
                    pixels[(oz + y) * TILE + ox + x] = thumbnail == null ? 0 : thumbnail[y * REGION_TEXELS + x];
                }
            }
        }
        if (!stale.isEmpty()) {
            this.writeTile(key, pixels, Math.max(2L, modified));
            this.publish(key, pixels);
        }
        for (int level = 1; level < LEVELS; level++) {
            int ratio = 1 << level;
            Key ancestor = new Key(level, Math.floorDiv(job.x(), ratio), Math.floorDiv(job.z(), ratio));
            int[] target = this.ancestors.computeIfAbsent(ancestor, k -> {
                int[] existing = this.readTile(k);
                return existing != null ? existing : new int[TILE * TILE];
            });
            int size = TILE / ratio;
            downsampleInto(pixels, TILE, ratio, target, TILE, (job.x() - ancestor.x() * ratio) * size, (job.z() - ancestor.z() * ratio) * size);
            this.dirtyAncestors.add(ancestor);
        }
    }

    private void flushAncestors(long modified) {
        for (Key key : this.dirtyAncestors) {
            if (modified == 1L) {
                this.provisional.add(key);
            }
            int[] pixels = this.ancestors.get(key);
            this.writeTile(key, pixels, modified);
            this.publish(key, pixels);
        }
        this.dirtyAncestors.clear();
        this.ancestors.clear();
        this.lastFlush = System.currentTimeMillis();
    }

    private int[] thumbnail(int rx, int rz) throws IOException {
        File file = new File(this.cacheDir, rx + "," + rz + ".zip");
        ThreadManager.awaitSave(file.toPath());
        if (!file.isFile()) {
            return null;
        }
        CompressibleMapData data = new CompressibleMapData(this.world);
        if (CachedRegion.readCachedData(file, this.world, data) <= 0) {
            throw new IOException("unreadable region " + file.getName());
        }
        int step = CachedRegion.REGION_WIDTH / SAMPLES;
        int[] samples = new int[SAMPLES * SAMPLES];
        for (int z = 0; z < SAMPLES; z++) {
            for (int x = 0; x < SAMPLES; x++) {
                samples[z * SAMPLES + x] = this.map.getLodPixelColor(data, this.world, this.blockPos, this.loopBlockPos, this.underground, rx * CachedRegion.REGION_WIDTH, rz * CachedRegion.REGION_WIDTH, x * step + step / 2, z * step + step / 2, this.underground);
            }
        }
        return downsample(samples, SAMPLES, SAMPLES / REGION_TEXELS);
    }

    static final class Lru<K, V> extends LinkedHashMap<K, V> {
        private final int capacity;
        private final Consumer<V> onEvict;

        Lru(int capacity, Consumer<V> onEvict) {
            super(16, 0.75F, true);
            this.capacity = capacity;
            this.onEvict = onEvict;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            if (this.size() > this.capacity) {
                this.onEvict.accept(eldest.getValue());
                return true;
            }
            return false;
        }
    }
}
