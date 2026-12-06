package com.mamiyaotaru.voxelmap.map3d;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableMap;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.persistent.ColumnStore;
import com.mamiyaotaru.voxelmap.persistent.GuiPersistentMap;
import com.mamiyaotaru.voxelmap.persistent.PersistentMap;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnChunk;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRegion;
import com.mamiyaotaru.voxelmap.persistent.columns.ColumnRun;
import com.mamiyaotaru.voxelmap.rendering.ByteBufferBuilder;
import com.mamiyaotaru.voxelmap.rendering.MeshData;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTarget;
import com.mamiyaotaru.voxelmap.util.EasingUtils;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.VertexBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.legacy.Window;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;
import net.minecraft.client.multiplayer.WorldClient;
import com.mamiyaotaru.voxelmap.legacy.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fluids.IFluidBlock;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector2d;
import org.joml.Vector3d;

public final class ObliqueMapView implements AutoCloseable {
    public static final float MIN_ZOOM = 0.5F;
    public static final float MAX_ZOOM = 16.0F;
    public static final int BACKGROUND = 0xFF222222;
    private static final double PITCH = Math.toRadians(60.0);
    private static final double DEPTH = 8192.0;
    private static final int RELIEF = 32;
    private static final int TILE_CHUNKS = 4;
    private static final int TILE = TILE_CHUNKS * 16;
    private static final double BLOCK_PIXELS = 3.0;
    private static final int ANCHOR_STEP = 1024;
    private static final int REANCHOR = 16 * ANCHOR_STEP;
    private static final long MISSING_RETRY_MILLIS = 2000L;
    private static final long FAILURE_RETRY_MILLIS = 5000L;
    private static final long RECHECK_MILLIS = 2000L;
    private static final int RECHECKS_PER_FRAME = 256;
    private static final int WORKERS = MathHelper.clamp_int(Runtime.getRuntime().availableProcessors() / 2, 1, 4);
    private static final String[] COMPASS = {"N", "E", "S", "W"};
    private static final Map3DTileCache TILES = new Map3DTileCache(Map3DTileCache.MAX_BYTES, Map3DTileCache.MAX_ENTRIES);

    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final MapSettingsManager options = VoxelConstants.getVoxelMapInstance().getMapOptions();
    private final PersistentMap persistentMap = VoxelConstants.getVoxelMapInstance().getPersistentMap();
    private final ColumnStore store = this.persistentMap.getColumnStore();
    private final int ceilingCutY = ceilingCutY(this.minecraft.theWorld, this.minecraft.thePlayer == null ? Double.NaN : this.minecraft.thePlayer.boundingBox.minY);
    private Map3DRenderer renderer;
    private double centerX;
    private double centerZ;
    private double focusY;
    private float zoom = 4.0F;
    private float zoomStart = 4.0F;
    private float zoomGoal = 4.0F;
    private long zoomTime;
    private double zoomAnchorX;
    private double zoomAnchorY;
    private int quarter;
    private int x;
    private int y;
    private int width = 1;
    private int height = 1;
    private final List<Map3DTileCache.Tile> visible = new ArrayList<>();
    private final Map<Long, Long> checkedAt = new HashMap<>();
    private int rechecks;
    private int epoch = -1;
    private final Map<Long, InFlight> inFlight = new HashMap<>();
    private long submitted;
    private final Set<Long> coarseInFlight = new HashSet<>();
    private final Map<Long, Failure> failures = new HashMap<>();
    private volatile Map<Long, Spec> wanted = ImmutableMap.of();
    private volatile int generation;
    private ExecutorService executor;
    private final Map3DTileQueue queue = new Map3DTileQueue(TILE);
    private long refreshedAt;
    private int quads = -1;
    private long buildStarted = -1L;
    private long buildMillis;

    @Desugar
    record Spec(boolean blocks, int cell, int sides, boolean textured, int cutY, int edges) {
    }

    @Desugar
    private record Failure(Spec spec, long at) {
    }

    @Desugar
    record InFlight(Spec spec, long id) {
    }

    public ObliqueMapView(double centerX, double centerZ) {
        this.setCenter(centerX, centerZ);
    }

    private static int ceilingCutY(WorldClient level, double playerY) {
        if (level == null || !level.provider.isHellWorld) {
            return Integer.MAX_VALUE;
        }
        int y = Double.isNaN(playerY) ? level.provider.getActualHeight() / 2 : MathHelper.floor_double(playerY) + 1;
        return MathHelper.clamp_int(y, 0, (level.getHeight() - 1));
    }

    private boolean cave() {
        return GuiPersistentMap.isCaveView() || this.ceilingCutY != Integer.MAX_VALUE;
    }

    private int caveY() {
        return GuiPersistentMap.isCaveView() ? GuiPersistentMap.caveY() : this.ceilingCutY;
    }

    public void setCenter(double worldX, double worldZ) {
        this.centerX = worldX;
        this.centerZ = worldZ;
        this.focusY = this.surfaceY(MathHelper.floor_double(worldX), MathHelper.floor_double(worldZ));
    }

    public double getCenterX() {
        return this.centerX;
    }

    public double getCenterZ() {
        return this.centerZ;
    }

    public void setZoom(float zoom) {
        this.zoom = this.zoomStart = this.zoomGoal = MathHelper.clamp_float(zoom, MIN_ZOOM, MAX_ZOOM);
    }

    public float getZoom() {
        return this.zoomGoal;
    }

    public void zoomAt(double guiX, double guiY, double notches) {
        this.zoomStart = this.zoom;
        this.zoomGoal = MathHelper.clamp_float(this.zoomGoal * (float) Math.pow(1.26, notches), MIN_ZOOM, MAX_ZOOM);
        this.zoomTime = Minecraft.getSystemTime();
        this.zoomAnchorX = guiX;
        this.zoomAnchorY = guiY;
    }

    public void rotate(int quarterTurns) {
        this.quarter = Math.floorMod(this.quarter + quarterTurns, 4);
    }

    public int getQuarterTurns() {
        return this.quarter;
    }

    public void pan(double dxGui, double dyGui) {
        double cx = this.x + this.width / 2.0;
        double cy = this.y + this.height / 2.0;
        Vector2d moved = this.screenToWorld(cx + dxGui, cy + dyGui);
        this.centerX -= moved.x - this.centerX;
        this.centerZ -= moved.y - this.centerZ;
    }

    public Vector2d screenToWorld(double guiX, double guiY) {
        return this.unproject((guiX - this.x) * this.guiScale(), (guiY - this.y) * this.guiScale(), this.focusY);
    }

    public Vector2d worldToScreen(double worldX, double worldY, double worldZ) {
        Vector3d pixel = this.transform(0.0, 0.0).transformPosition(new Vector3d(worldX, worldY, worldZ));
        return new Vector2d(this.x + pixel.x / this.guiScale(), this.y + pixel.y / this.guiScale());
    }

    public void refresh() {
        this.refreshedAt = Minecraft.getSystemTime();
        if (this.cave()) {
            this.focusY = this.caveY();
        } else {
            this.setFocusY(this.surfaceY(MathHelper.floor_double(this.centerX), MathHelper.floor_double(this.centerZ)));
        }
    }

    public boolean isBuilding() {
        if (!this.coarseInFlight.isEmpty()) {
            return true;
        }
        for (Map.Entry<Long, InFlight> entry : this.inFlight.entrySet()) {
            Map3DTileCache.Tile piece = TILES.get(entry.getKey());
            if (piece == null || !piece.spec().equals(entry.getValue().spec())) {
                return true;
            }
        }
        return false;
    }

    public long[] autotestStats() {
        Map<Long, Spec> keys = this.wanted;
        long any = 0;
        long exact = 0;
        for (Map.Entry<Long, Spec> entry : keys.entrySet()) {
            Map3DTileCache.Tile tile = TILES.get(entry.getKey());
            if (tile != null) {
                any++;
                if (tile.spec().equals(entry.getValue())) {
                    exact++;
                }
            }
        }
        return new long[] {keys.size(), any, exact, this.inFlight.size(), this.coarseInFlight.size(), this.queue.size(), Math.max(0, this.quads)};
    }

    public int quads() {
        return this.quads;
    }

    public long buildMillis() {
        return this.buildMillis;
    }

    public void render(GuiGraphics graphics, int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        if (this.renderer == null) {
            this.renderer = new Map3DRenderer();
        }
        this.updateZoom();
        this.updateMesh();
        int pixelWidth = this.pixelWidth();
        int pixelHeight = this.pixelHeight();
        Matrix4f view = new Matrix4f().set(this.transform(TILES.anchorX(), TILES.anchorZ()));
        boolean lit = !this.cave() && this.options.dynamicLighting;
        VoxelMapRenderTarget target = this.renderer.render(pixelWidth, pixelHeight, view, this.options.map3dTextured, BACKGROUND, lit ? this.persistentMap.getLightmapColors() : null, this.visible);
        RenderUtils.blitToScreen(graphics, target.getTextureLocation(), x, y, this.width, this.height, 0xFFFFFFFF);
    }

    public Vector3d pick(double guiX, double guiY) {
        Matrix4d inverse = this.transform(0.0, 0.0).invertAffine();
        double pixelX = (guiX - this.x) * this.guiScale();
        double pixelY = (guiY - this.y) * this.guiScale();
        Vector3d near = inverse.transformPosition(new Vector3d(pixelX, pixelY, 0.0));
        Vector3d along = inverse.transformPosition(new Vector3d(pixelX, pixelY, 1.0)).sub(near);
        along.div(along.y);
        WorldClient level = this.minecraft.theWorld;
        double top = this.cave() ? this.caveY() + 1 : level != null ? (level.getHeight() - 1) + 1 : 320.0;
        double bottom = level != null ? 0 : -64.0;
        double above = top;
        for (double y = top; y >= bottom; y -= 0.5) {
            if (this.below(near, along, y)) {
                double below = y;
                for (int i = 0; i < 12; i++) {
                    double mid = (above + below) / 2.0;
                    if (this.below(near, along, mid)) {
                        below = mid;
                    } else {
                        above = mid;
                    }
                }
                return new Vector3d(along).mul(below - near.y).add(near);
            }
            above = y;
        }
        Vector2d flat = this.screenToWorld(guiX, guiY);
        return new Vector3d(flat.x, this.focusY, flat.y);
    }

    public double groundY(double worldX, double worldZ) {
        double y = this.knownGroundY(worldX, worldZ);
        return Double.isNaN(y) ? this.focusY : y;
    }

    public double knownGroundY(double worldX, double worldZ) {
        int x = MathHelper.floor_double(worldX);
        int z = MathHelper.floor_double(worldZ);
        ColumnChunk chunk = this.cave() ? null : this.store.chunk(x >> 4, z >> 4);
        ColumnRegion region = chunk == null ? null : this.store.region(x >> 8, z >> 8, false);
        if (region != null) {
            for (ColumnRun run : chunk.runs(x & 15, z & 15)) {
                IBlockState state = region.blockState(run.paletteIndex());
                if (state.getBlock().getMaterial() != Material.air && state.getBlock().getMaterial() != Material.leaves && !(state.getBlock() instanceof BlockLog) && (state.getBlock().getMaterial().isSolid() || state.getBlock() instanceof BlockLiquid || state.getBlock() instanceof IFluidBlock)) {
                    return run.topY() + 1;
                }
            }
        }
        return this.terrainTop(x, z);
    }

    public double guiPerBlock() {
        return this.pixelsPerBlock() / this.guiScale();
    }

    private boolean below(Vector3d near, Vector3d along, double y) {
        double t = y - near.y;
        double top = this.terrainTop(MathHelper.floor_double(near.x + along.x * t), MathHelper.floor_double(near.z + along.z * t));
        return y <= top;
    }

    private double terrainTop(int x, int z) {
        ColumnChunk chunk = this.store.chunk(x >> 4, z >> 4);
        if (this.cave()) {
            int solid = chunk == null ? ColumnChunk.NONE : chunk.firstSolidAtOrBelow(x & 15, this.caveY(), z & 15);
            return solid == ColumnChunk.NONE ? Double.NaN : solid + 1;
        }
        if (chunk != null) {
            int solid = chunk.topNonAir(x & 15, z & 15);
            if (solid != ColumnChunk.NONE) {
                return solid + 1;
            }
        }
        int height = this.persistentMap.getHeightAt(x, z);
        return height == Short.MIN_VALUE ? Double.NaN : height;
    }

    @Override
    public void close() {
        this.generation++;
        if (this.executor != null) {
            this.executor.shutdownNow();
            this.executor = null;
        }
        this.queue.clear();
        if (this.renderer != null) {
            this.renderer.close();
            this.renderer = null;
        }
        this.visible.clear();
        this.inFlight.clear();
        this.coarseInFlight.clear();
        this.failures.clear();
        TILES.trim(ImmutableSet.of());
    }

    public static void clearCache() {
        if (RenderSystem.isOnRenderThread()) {
            TILES.clear();
        } else {
            Legacy.addScheduledTask(TILES::clear);
        }
    }

    public void drawCompass(GuiGraphics graphics, int cx, int cy) {
        FontRenderer font = this.minecraft.fontRenderer;
        Vector2d origin = this.worldToScreen(this.centerX, this.focusY, this.centerZ);
        for (int i = 0; i < 4; i++) {
            double dx = i == 1 ? 1 : i == 3 ? -1 : 0;
            double dz = i == 0 ? -1 : i == 2 ? 1 : 0;
            Vector2d point = this.worldToScreen(this.centerX + dx, this.focusY, this.centerZ + dz).sub(origin).normalize(12.0);
            graphics.drawCenteredString(font, COMPASS[i], cx + (int) Math.round(point.x), cy + (int) Math.round(point.y) - 4, i == 0 ? 0xFFFF5050 : 0xFFFFFFFF);
        }
    }

    private void updateZoom() {
        if (this.zoom == this.zoomGoal) {
            return;
        }
        Vector2d before = this.screenToWorld(this.zoomAnchorX, this.zoomAnchorY);
        long elapsed = Minecraft.getSystemTime() - this.zoomTime;
        this.zoom = elapsed < 700L ? EasingUtils.easeOutExpo(this.zoomStart, this.zoomGoal, elapsed, 700.0F) : this.zoomGoal;
        Vector2d after = this.screenToWorld(this.zoomAnchorX, this.zoomAnchorY);
        this.centerX += before.x - after.x;
        this.centerZ += before.y - after.y;
    }

    private double guiScale() {
        return Window.get().getGuiScale();
    }

    private int pixelWidth() {
        return Math.max(1, (int) Math.round(this.width * this.guiScale()));
    }

    private int pixelHeight() {
        return Math.max(1, (int) Math.round(this.height * this.guiScale()));
    }

    private double pixelsPerBlock() {
        return this.zoom * Math.max(1.0, Window.get().getWidth() / 1600.0);
    }

    private double yaw() {
        return Math.toRadians(45.0 + 90.0 * this.quarter);
    }

    private Matrix4d transform(double originX, double originZ) {
        double scale = this.pixelsPerBlock();
        return new Matrix4d()
                .translate(this.pixelWidth() / 2.0, this.pixelHeight() / 2.0, -DEPTH)
                .scale(scale, -scale, 1.0)
                .rotateX(PITCH)
                .rotateY(this.yaw())
                .translate(originX - this.centerX, -this.focusY, originZ - this.centerZ);
    }

    private Vector2d unproject(double pixelX, double pixelY, double planeY) {
        Matrix4d inverse = this.transform(0.0, 0.0).invertAffine();
        Vector3d near = inverse.transformPosition(new Vector3d(pixelX, pixelY, 0.0));
        Vector3d far = inverse.transformPosition(new Vector3d(pixelX, pixelY, 1.0));
        double t = (planeY - near.y) / (far.y - near.y);
        return new Vector2d(near.x + (far.x - near.x) * t, near.z + (far.z - near.z) * t);
    }

    private void setFocusY(double focusY) {
        Vector2d center = this.unproject(this.pixelWidth() / 2.0, this.pixelHeight() / 2.0, focusY);
        this.centerX = center.x;
        this.centerZ = center.y;
        this.focusY = focusY;
    }

    private float surfaceY(int x, int z) {
        if (this.cave()) {
            return this.caveY();
        }
        double top = this.terrainTop(x, z);
        if (!Double.isNaN(top)) {
            return (float) top;
        }
        return this.minecraft.thePlayer != null ? (float) this.minecraft.thePlayer.boundingBox.minY : 64.0F;
    }

    static int cellFor(double pixelsPerBlock) {
        return Math.min(16, Integer.highestOneBit(Math.max(1, (int) (2.0 / pixelsPerBlock))));
    }

    static int visibleSides(int quarter) {
        Matrix4d rotation = new Matrix4d().rotateX(PITCH).rotateY(Math.toRadians(45.0 + 90.0 * quarter));
        int mask = 0;
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            if (rotation.transformDirection(new Vector3d(direction.getFrontOffsetX(), 0.0, direction.getFrontOffsetZ())).z > 0.0) {
                mask |= 1 << direction.ordinal();
            }
        }
        return mask;
    }

    private static long tileKey(int tileX, int tileZ) {
        return (long) tileX << 32 | (tileZ & 0xFFFFFFFFL);
    }

    private void updateMesh() {
        if (this.renderer == null) {
            return;
        }
        if (!TILES.anchored() || Math.abs(this.centerX - TILES.anchorX()) > REANCHOR || Math.abs(this.centerZ - TILES.anchorZ()) > REANCHOR) {
            TILES.clear();
            TILES.anchor(Math.round((float) (this.centerX / ANCHOR_STEP)) * ANCHOR_STEP, Math.round((float) (this.centerZ / ANCHOR_STEP)) * ANCHOR_STEP);
        }
        if (this.epoch != TILES.epoch()) {
            this.epoch = TILES.epoch();
            this.generation++;
            this.inFlight.clear();
            this.coarseInFlight.clear();
            this.failures.clear();
            this.checkedAt.clear();
        }
        long now = Minecraft.getSystemTime();
        double scale = this.pixelsPerBlock();
        boolean cave = this.cave();
        int cutY = cave ? this.caveY() : Integer.MAX_VALUE;
        int cell = cave ? 1 : cellFor(scale);
        int sides = visibleSides(this.quarter);
        boolean textured = this.options.map3dTextured;
        int centerChunkX = MathHelper.floor_double(this.centerX) >> 4;
        int centerChunkZ = MathHelper.floor_double(this.centerZ) >> 4;
        int radius = this.options.map3dRadius;
        int blockMinTileX = Math.floorDiv(centerChunkX - radius, TILE_CHUNKS);
        int blockMinTileZ = Math.floorDiv(centerChunkZ - radius, TILE_CHUNKS);
        int blockMaxTileX = Math.floorDiv(centerChunkX + radius, TILE_CHUNKS);
        int blockMaxTileZ = Math.floorDiv(centerChunkZ + radius, TILE_CHUNKS);
        boolean blocksVisible = cave || scale >= BLOCK_PIXELS;
        double pad = TILE * 0.71;
        double halfWidth = this.pixelWidth() / (2.0 * scale);
        double halfHeight = this.pixelHeight() / (2.0 * scale * Math.sin(PITCH)) + RELIEF;
        pad += 0.1 * Math.max(halfWidth, halfHeight);
        halfWidth += pad;
        halfHeight += pad;
        Matrix4d rotation = new Matrix4d().rotateY(this.yaw());
        int reach = (int) Math.ceil(Math.hypot(halfWidth, halfHeight) / TILE) + 1;
        int centerTileX = Math.floorDiv(MathHelper.floor_double(this.centerX), TILE);
        int centerTileZ = Math.floorDiv(MathHelper.floor_double(this.centerZ), TILE);
        List<long[]> order = new ArrayList<>();
        for (int tx = centerTileX - reach; tx <= centerTileX + reach; tx++) {
            for (int tz = centerTileZ - reach; tz <= centerTileZ + reach; tz++) {
                boolean inBlocks = tx >= blockMinTileX && tx <= blockMaxTileX && tz >= blockMinTileZ && tz <= blockMaxTileZ;
                if (cave && !inBlocks) {
                    continue;
                }
                double dx = tx * TILE + TILE / 2.0 - this.centerX;
                double dz = tz * TILE + TILE / 2.0 - this.centerZ;
                Vector3d rotated = rotation.transformDirection(new Vector3d(dx, 0.0, dz));
                if (Math.abs(rotated.x) <= halfWidth && Math.abs(rotated.z) <= halfHeight) {
                    order.add(new long[] {tileKey(tx, tz), (long) (dx * dx + dz * dz), inBlocks && blocksVisible ? 1 : 0});
                }
            }
        }
        order.sort(Comparator.comparingLong(entry -> entry[1]));
        Map<Long, Spec> keys = new LinkedHashMap<>();
        for (long[] entry : order) {
            boolean blocks = entry[2] == 1 || cave;
            int tileX = (int) (entry[0] >> 32);
            int tileZ = (int) entry[0];
            int edges = !blocks ? 0 : (tileX > blockMinTileX ? 1 : 0) | (tileX < blockMaxTileX ? 2 : 0) | (tileZ > blockMinTileZ ? 4 : 0) | (tileZ < blockMaxTileZ ? 8 : 0);
            keys.put(entry[0], new Spec(blocks, cell, blocks ? -1 : sides, blocks && textured, cutY, edges));
        }
        this.wanted = keys;
        TILES.trim(keys.keySet());
        this.queue.focus(this.centerX, this.centerZ);
        for (Map3DTileQueue.Job job : this.queue.dropCancelled()) {
            if (job.coarse()) {
                this.coarseInFlight.remove(job.key());
            } else {
                this.inFlight.remove(job.key());
            }
        }
        this.visible.clear();
        int visibleQuads = 0;
        for (long key : keys.keySet()) {
            Map3DTileCache.Tile tile = TILES.get(key);
            if (tile != null && tile.spec().cutY() == cutY && (!tile.spec().blocks() || tile.spec().textured() == textured)) {
                this.visible.add(tile);
                visibleQuads += tile.quads();
            }
        }
        this.quads = visibleQuads;
        this.failures.keySet().removeIf(key -> !keys.containsKey(key));
        this.checkedAt.keySet().retainAll(keys.keySet());
        this.rechecks = 0;
        if (this.executor == null) {
            this.executor = Executors.newFixedThreadPool(WORKERS, task -> {
                Thread thread = new Thread(task, "VoxelMap 3D Mesher");
                thread.setDaemon(true);
                return thread;
            });
        }
        int[] blockArea = {blockMinTileX * TILE_CHUNKS, blockMinTileZ * TILE_CHUNKS, (blockMaxTileX + 1) * TILE_CHUNKS - 1, (blockMaxTileZ + 1) * TILE_CHUNKS - 1};
        if (!blocksVisible) {
            blockArea = new int[] {1, 1, 0, 0};
        }
        if (!cave) {
            Spec coarse = new Spec(false, Math.min(16, cell * 2), sides, false, cutY, 0);
            for (long key : keys.keySet()) {
                if (TILES.get(key) == null && !this.coarseInFlight.contains(key) && !this.inFlight.containsKey(key) && !this.failed(key, coarse, now)) {
                    this.submit(key, coarse, blockArea, true);
                }
            }
        }
        for (Map.Entry<Long, Spec> entry : keys.entrySet()) {
            long key = entry.getKey();
            Spec spec = entry.getValue();
            InFlight running = this.inFlight.get(key);
            if (running != null && spec.equals(running.spec())) {
                continue;
            }
            Map3DTileCache.Tile piece = TILES.get(key);
            if (piece == null && TILES.full()) {
                continue;
            }
            boolean stale = piece == null || !piece.spec().equals(spec) || piece.builtAt() < this.refreshedAt || this.missingLoaded(piece, now) || this.changed(key, piece, now);
            if (stale && !this.failed(key, spec, now)) {
                this.submit(key, spec, blockArea, false);
            }
        }
        if (this.inFlight.isEmpty() && this.coarseInFlight.isEmpty() && this.buildStarted >= 0L) {
            this.buildMillis = now - this.buildStarted;
            this.buildStarted = -1L;
        }
    }

    private boolean cancelled(int build, long key, Spec spec, boolean coarse) {
        Spec want = this.wanted.get(key);
        return build != this.generation || want == null || !coarse && !want.equals(spec);
    }

    private boolean failed(long key, Spec spec, long now) {
        Failure failure = this.failures.get(key);
        return failure != null && failure.spec.equals(spec) && now - failure.at < FAILURE_RETRY_MILLIS;
    }

    private boolean changed(long key, Map3DTileCache.Tile piece, long now) {
        Long at = this.checkedAt.get(key);
        if (at != null && (now - at < RECHECK_MILLIS || this.rechecks++ >= RECHECKS_PER_FRAME)) {
            return false;
        }
        this.checkedAt.put(key, now);
        return this.changedSince(key, piece.startedAt());
    }

    private boolean changedSince(long key, long since) {
        int minChunkX = (int) (key >> 32) * TILE_CHUNKS - 1;
        int minChunkZ = (int) key * TILE_CHUNKS - 1;
        for (int chunkX = minChunkX; chunkX <= minChunkX + TILE_CHUNKS + 1; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= minChunkZ + TILE_CHUNKS + 1; chunkZ++) {
                if (this.persistentMap.getChunkChangedAt(chunkX, chunkZ) >= since) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean missingLoaded(Map3DTileCache.Tile piece, long now) {
        if (piece.missing().isEmpty() || now - piece.builtAt() < MISSING_RETRY_MILLIS) {
            return false;
        }
        for (long region : piece.missing()) {
            if (this.persistentMap.isRegionLoaded((int) (region >> 32) * 256, (int) region * 256)) {
                return true;
            }
            this.persistentMap.requestRegion((int) (region >> 32), (int) region);
        }
        return false;
    }

    private void submit(long key, Spec spec, int[] blockArea, boolean coarse) {
        if (this.buildStarted < 0L) {
            this.buildStarted = Minecraft.getSystemTime();
        }
        long id = ++this.submitted;
        if (coarse) {
            this.coarseInFlight.add(key);
        } else {
            this.inFlight.put(key, new InFlight(spec, id));
        }
        int build = this.generation;
        int epoch = this.epoch;
        long startedAt = Minecraft.getSystemTime();
        int tileX = (int) (key >> 32);
        int tileZ = (int) key;
        int originX = TILES.anchorX();
        int originZ = TILES.anchorZ();
        boolean cave = spec.cutY != Integer.MAX_VALUE;
        WorldClient level = this.minecraft.theWorld;
        int wallFloorY = cave ? spec.cutY - 48 : level != null ? 63 - 24 : 39;
        boolean added = this.queue.add(new Map3DTileQueue.Job(key, coarse, () -> this.cancelled(build, key, spec, coarse), () -> {
            ByteBufferBuilder bytes = null;
            MeshData mesh = null;
            Map3DMesher mesher = null;
            boolean error = false;
            boolean cancelled = this.cancelled(build, key, spec, coarse);
            try {
                if (cancelled) {
                    throw new CancellationException();
                }
                bytes = new ByteBufferBuilder(1 << 18);
                mesher = new Map3DMesher(this.store, level, originX, originZ, spec.textured, spec.cutY, wallFloorY, () -> this.cancelled(build, key, spec, coarse));
                mesher.setBlockArea(blockArea[0], blockArea[1], blockArea[2], blockArea[3]);
                mesh = mesher.buildTile(bytes, tileX, tileZ, TILE_CHUNKS, spec.blocks, spec.cell, spec.sides);
            } catch (CancellationException e) {
                cancelled = true;
            } catch (Throwable e) {
                error = true;
                VoxelConstants.getLogger().error("Building 3D map failed", e);
            }
            ByteBufferBuilder buffer = bytes;
            MeshData result = mesh;
            boolean failedBuild = error;
            boolean skipped = cancelled;
            int resultQuads = mesher == null ? 0 : mesher.quads();
            int solidQuads = mesher == null ? 0 : mesher.solidQuads();
            Set<Long> missing = mesher == null ? ImmutableSet.of() : ImmutableSet.copyOf(mesher.missingRegions());
            boolean handedOff = false;
            try {
                Legacy.addScheduledTask(() -> {
                    try {
                        this.finish(build, epoch, key, spec, id, coarse, result, failedBuild, skipped, resultQuads, solidQuads, missing, startedAt);
                    } finally {
                        if (buffer != null) {
                            buffer.close();
                        }
                    }
                });
                handedOff = true;
            } finally {
                if (!handedOff) {
                    if (result != null) {
                        result.close();
                    }
                    if (buffer != null) {
                        buffer.close();
                    }
                }
            }
        }));
        if (!added) {
            return;
        }
        this.executor.execute(() -> {
            Map3DTileQueue.Job job = this.queue.take();
            if (job != null) {
                job.work().run();
            }
        });
    }

    private void finish(int build, int epoch, long key, Spec spec, long id, boolean coarse, MeshData mesh, boolean error, boolean cancelled, int resultQuads, int solidQuads, Set<Long> missing, long startedAt) {
        if (build != this.generation || epoch != TILES.epoch() || this.renderer == null) {
            if (mesh != null) {
                mesh.close();
            }
            return;
        }
        if (coarse) {
            this.coarseInFlight.remove(key);
        } else {
            this.inFlight.remove(key, new InFlight(spec, id));
        }
        Map3DTileCache.Tile current = TILES.get(key);
        boolean outdated = current != null && (coarse || !spec.equals(this.wanted.get(key)) || current.startedAt() > startedAt);
        if (error || cancelled || outdated) {
            if (mesh != null) {
                mesh.close();
            }
            if (error) {
                this.failures.put(key, new Failure(spec, Minecraft.getSystemTime()));
            }
            return;
        }
        this.failures.remove(key);
        VertexBuffer buffer = null;
        int indexCount = 0;
        long bytes = 0L;
        if (mesh != null) {
            try (mesh) {
                bytes = mesh.vertexBuffer().remaining();
                indexCount = mesh.drawState().vertexCount() / 4 * 6;
                buffer = new VertexBuffer(mesh.drawState().format());
                buffer.bind();
                buffer.upload(mesh.buffer());
                VertexBuffer.unbind();
            }
        }
        TILES.put(key, new Map3DTileCache.Tile(spec, buffer, indexCount, Math.min(indexCount, solidQuads * 6), bytes, resultQuads, missing, Minecraft.getSystemTime(), startedAt), this.wanted.keySet());
        if (!this.cave() && key == tileKey(Math.floorDiv(MathHelper.floor_double(this.centerX), TILE), Math.floorDiv(MathHelper.floor_double(this.centerZ), TILE))) {
            this.setFocusY(this.surfaceY(MathHelper.floor_double(this.centerX), MathHelper.floor_double(this.centerZ)));
        }
    }
}
