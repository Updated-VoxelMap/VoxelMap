package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.util.MessageUtils;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;

final class WorldMapExport {
    static final int[] SCALES = { 4, 2, 1, -2, -4, -8 };
    static final int MAX_SIDE = 16384;
    static final long WARN_PIXELS = 64L * 1024 * 1024;
    static final int AREA_VISIBLE = 0;
    static final int AREA_EXPLORED = 1;
    static final int AREA_CUSTOM = 2;
    static final int AREA_SHAPE = 3;
    static final int[] UNEXPLORED_COLORS = { 0, CachedRegion.FOG_COLOR, 0xFF000000 };
    private static final AtomicBoolean running = new AtomicBoolean();
    private static volatile float progress;

    @Desugar
    record Mark(String name, int x, int z, int color) {
    }

    @Desugar
    record Job(WorldClient world, File cacheDir, boolean underground, int x1, int z1, int x2, int z2, int scale, int unexploredColor, boolean grid, List<Mark> waypoints, List<OverlayRegion> regions, List<OverlayMarker> markers, float[] shape, File output) {
    }

    private WorldMapExport() {
    }

    static long pixels(int min, int max, int scale) {
        long blocks = (long) max - min + 1;
        return scale > 0 ? blocks * scale : (blocks + -scale - 1) / -scale;
    }

    static int blockAt(int origin, int pixel, int scale) {
        return scale > 0 ? origin + Math.floorDiv(pixel, scale) : origin + pixel * -scale + -scale / 2;
    }

    static double pixelsPerBlock(int scale) {
        return scale > 0 ? scale : 1.0 / -scale;
    }

    static boolean fits(long width, long height) {
        return width > 0 && height > 0 && width <= MAX_SIDE && height <= MAX_SIDE;
    }

    static long estimatedBytes(long width, long height) {
        return width * height * 2;
    }

    static int[] exploredBounds(String[] names) {
        int[] bounds = null;
        for (String name : names) {
            if (!name.endsWith(".zip")) {
                continue;
            }
            String[] xz = name.substring(0, name.length() - 4).split(",");
            if (xz.length != 2) {
                continue;
            }
            int rx;
            int rz;
            try {
                rx = Integer.parseInt(xz[0]);
                rz = Integer.parseInt(xz[1]);
            } catch (NumberFormatException e) {
                continue;
            }
            if (bounds == null) {
                bounds = new int[] { rx, rz, rx, rz };
            } else {
                bounds[0] = Math.min(bounds[0], rx);
                bounds[1] = Math.min(bounds[1], rz);
                bounds[2] = Math.max(bounds[2], rx);
                bounds[3] = Math.max(bounds[3], rz);
            }
        }
        return bounds == null ? null : new int[] { bounds[0] * 256, bounds[1] * 256, bounds[2] * 256 + 255, bounds[3] * 256 + 255 };
    }

    static float[] simplify(float[] points, float minDistance) {
        float[] out = new float[points.length];
        int count = 0;
        double minSq = (double) minDistance * minDistance;
        for (int i = 0; i + 1 < points.length; i += 2) {
            if (count == 0 || distanceSq(points[i], points[i + 1], out[count - 2], out[count - 1]) >= minSq) {
                out[count++] = points[i];
                out[count++] = points[i + 1];
            }
        }
        while (count > 4 && distanceSq(out[count - 2], out[count - 1], out[0], out[1]) < minSq) {
            count -= 2;
        }
        double area = 0.0;
        for (int i = 0, j = count - 2; i < count; j = i, i += 2) {
            area += (double) out[j] * out[i + 1] - (double) out[i] * out[j + 1];
        }
        return count < 6 || Math.abs(area) / 2.0 < minSq ? null : Arrays.copyOf(out, count);
    }

    private static double distanceSq(float x1, float z1, float x2, float z2) {
        double dx = x1 - x2;
        double dz = z1 - z2;
        return dx * dx + dz * dz;
    }

    static int[] shapeBounds(float[] shape) {
        float minX = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i + 1 < shape.length; i += 2) {
            minX = Math.min(minX, shape[i]);
            maxX = Math.max(maxX, shape[i]);
            minZ = Math.min(minZ, shape[i + 1]);
            maxZ = Math.max(maxZ, shape[i + 1]);
        }
        int x1 = (int) Math.floor(minX);
        int z1 = (int) Math.floor(minZ);
        return new int[] { x1, z1, Math.max(x1, (int) Math.ceil(maxX) - 1), Math.max(z1, (int) Math.ceil(maxZ) - 1) };
    }

    static int crossings(float[] shape, double z, double[] out) {
        int count = 0;
        int n = shape.length / 2;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double zi = shape[i * 2 + 1];
            double zj = shape[j * 2 + 1];
            if ((zi <= z) != (zj <= z)) {
                out[count++] = shape[i * 2] + (z - zi) / (zj - zi) * (shape[j * 2] - shape[i * 2]);
            }
        }
        Arrays.sort(out, 0, count);
        return count;
    }

    static void maskRow(float[] shape, double z, int[] blockX, double[] scratch, int[] buffer, int offset) {
        int count = crossings(shape, z, scratch);
        int next = 0;
        for (int column = 0; column < blockX.length; column++) {
            double x = blockX[column] + 0.5;
            while (next < count && scratch[next] <= x) {
                next++;
            }
            if ((next & 1) == 0) {
                buffer[offset + column] = 0;
            }
        }
    }

    static boolean isRunning() {
        return running.get();
    }

    static float progress() {
        return progress;
    }

    static boolean start(PersistentMap map, Job job) {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        progress = 0.0F;
        Thread thread = new Thread(() -> {
            try {
                Files.createDirectories(job.output().getParentFile().toPath());
                render(map, job);
                Legacy.addScheduledTask(() -> MessageUtils.chatInfo(I18n.format("worldmap.export.done", job.output().getPath())));
            } catch (Exception | OutOfMemoryError e) {
                VoxelConstants.getLogger().error("Map export failed", e);
                job.output().delete();
                Legacy.addScheduledTask(() -> MessageUtils.chatInfo(I18n.format("worldmap.export.failed", String.valueOf(e.getMessage()))));
            } finally {
                running.set(false);
            }
        }, "VoxelMap Map Export");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
        return true;
    }

    private static void render(PersistentMap map, Job job) throws IOException {
        int scale = job.scale();
        int width = (int) pixels(job.x1(), job.x2(), scale);
        int height = (int) pixels(job.z1(), job.z2(), scale);
        int maxRows = scale > 0 ? 256 * scale : 256 / -scale + 1;
        BufferedImage strip = new BufferedImage(width, Math.min(maxRows, height), BufferedImage.TYPE_INT_ARGB);
        int[] buffer = ((DataBufferInt) strip.getRaster().getDataBuffer()).getData();
        int[] blockX = new int[width];
        for (int px = 0; px < width; px++) {
            blockX[px] = Math.min(blockAt(job.x1(), px, scale), job.x2());
        }
        Overlay overlay = new Overlay(job);
        double[] crossings = job.shape() == null ? null : new double[job.shape().length / 2];
        MutableBlockPos blockPos = new MutableBlockPos(0, 0, 0);
        MutableBlockPos loopBlockPos = new MutableBlockPos(0, 0, 0);
        try (OutputStream file = new BufferedOutputStream(new FileOutputStream(job.output()), 1 << 16); PngWriter png = new PngWriter(file, width, height)) {
            int py = 0;
            while (py < height) {
                if (Minecraft.getMinecraft().theWorld != job.world()) {
                    throw new IOException("world changed during export");
                }
                int rz = Math.floorDiv(Math.min(blockAt(job.z1(), py, scale), job.z2()), 256);
                int end = py;
                while (end < height && Math.floorDiv(Math.min(blockAt(job.z1(), end, scale), job.z2()), 256) == rz) {
                    end++;
                }
                int rows = end - py;
                int px = 0;
                while (px < width) {
                    int rx = Math.floorDiv(blockX[px], 256);
                    int columnsEnd = px;
                    while (columnsEnd < width && Math.floorDiv(blockX[columnsEnd], 256) == rx) {
                        columnsEnd++;
                    }
                    CompressibleMapData data = regionData(map, job, rx, rz);
                    for (int row = 0; row < rows; row++) {
                        int localZ = Math.min(blockAt(job.z1(), py + row, scale), job.z2()) - rz * 256;
                        for (int column = px; column < columnsEnd; column++) {
                            int color = data == null ? 0 : map.getPixelColor(data, job.world(), blockPos, loopBlockPos, job.underground(), 8, rx * 256, rz * 256, blockX[column] - rx * 256, localZ);
                            buffer[row * width + column] = color >>> 24 == 0 ? job.unexploredColor() : color;
                        }
                    }
                    px = columnsEnd;
                }
                overlay.draw(strip, py, rows);
                if (job.shape() != null) {
                    for (int row = 0; row < rows; row++) {
                        maskRow(job.shape(), Math.min(blockAt(job.z1(), py + row, scale), job.z2()) + 0.5, blockX, crossings, buffer, row * width);
                    }
                }
                png.rows(buffer, width, rows);
                py = end;
                progress = (float) py / height;
            }
        }
    }

    private static CompressibleMapData regionData(PersistentMap map, Job job, int rx, int rz) {
        CachedRegion loaded = map.getLoadedRegion(rx, rz);
        CompressibleMapData data = loaded == null ? null : loaded.getMapData();
        if (data != null) {
            return data;
        }
        File file = new File(job.cacheDir(), rx + "," + rz + ".zip");
        ThreadManager.awaitSave(file.toPath());
        if (!file.exists()) {
            return null;
        }
        data = new CompressibleMapData(job.world());
        try {
            return CachedRegion.readCachedData(file, job.world(), data) > 0 ? data : null;
        } catch (IOException | RuntimeException e) {
            VoxelConstants.getLogger().warn("Map export could not read " + file.getPath(), e);
            return null;
        }
    }

    private static final class Overlay {
        private final Job job;
        private final double ppb;
        private final Font font = new Font(Font.SANS_SERIF, Font.BOLD, 11);
        private final Path2D[] paths;

        Overlay(Job job) {
            this.job = job;
            this.ppb = pixelsPerBlock(job.scale());
            this.paths = new Path2D[job.regions().size()];
            for (int i = 0; i < this.paths.length; i++) {
                OverlayRegion region = job.regions().get(i);
                Path2D path = new Path2D.Double();
                float[] xs = region.xs();
                float[] zs = region.zs();
                for (int p = 0; p < xs.length; p++) {
                    if (p == 0) {
                        path.moveTo(this.x(xs[p]), this.z(zs[p]));
                    } else {
                        path.lineTo(this.x(xs[p]), this.z(zs[p]));
                    }
                }
                path.closePath();
                this.paths[i] = path;
            }
        }

        double x(double worldX) {
            return (worldX - this.job.x1()) * this.ppb;
        }

        double z(double worldZ) {
            return (worldZ - this.job.z1()) * this.ppb;
        }

        void draw(BufferedImage strip, int top, int rows) {
            if (!this.job.grid() && this.paths.length == 0 && this.job.markers().isEmpty() && this.job.waypoints().isEmpty()) {
                return;
            }
            Graphics2D g = strip.createGraphics();
            try {
                g.setClip(0, 0, strip.getWidth(), rows);
                g.translate(0, -top);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(this.font);
                if (this.job.grid()) {
                    this.grid(g, top, rows, 16, 0x30FFFFFF);
                    this.grid(g, top, rows, 512, 0x70FFFFFF);
                }
                g.setStroke(new BasicStroke(1.5F));
                for (int i = 0; i < this.paths.length; i++) {
                    OverlayRegion region = this.job.regions().get(i);
                    if (!this.paths[i].getBounds2D().intersects(-2, top - 2, strip.getWidth() + 4, rows + 4)) {
                        continue;
                    }
                    if (region.fillColor() >>> 24 != 0) {
                        g.setColor(new Color(region.fillColor(), true));
                        g.fill(this.paths[i]);
                    }
                    if (region.strokeColor() >>> 24 != 0) {
                        g.setColor(new Color(region.strokeColor(), true));
                        g.draw(this.paths[i]);
                    }
                }
                FontMetrics metrics = g.getFontMetrics();
                for (int i = 0; i < this.paths.length; i++) {
                    OverlayRegion region = this.job.regions().get(i);
                    int textWidth = metrics.stringWidth(region.label());
                    if (!region.label().isEmpty() && (region.maxX() - region.minX()) * this.ppb >= textWidth + 8 && (region.maxZ() - region.minZ()) * this.ppb >= 12) {
                        this.label(g, region.label(), (int) (this.x(region.labelX()) - textWidth / 2.0), (int) this.z(region.labelZ()) + 4, top, rows);
                    }
                }
                for (OverlayMarker marker : this.job.markers()) {
                    int mx = (int) this.x(marker.x() + 0.5);
                    int mz = (int) this.z(marker.z() + 0.5);
                    this.dot(g, mx, mz, 3, marker.color() | 0xFF000000, top, rows);
                    if (!marker.label().isEmpty()) {
                        this.label(g, marker.label(), mx - metrics.stringWidth(marker.label()) / 2, mz + 15, top, rows);
                    }
                }
                for (Mark waypoint : this.job.waypoints()) {
                    int wx = (int) this.x(waypoint.x() + 0.5);
                    int wz = (int) this.z(waypoint.z() + 0.5);
                    this.dot(g, wx, wz, 4, waypoint.color() | 0xFF000000, top, rows);
                    this.label(g, waypoint.name(), wx + 7, wz + 4, top, rows);
                }
            } finally {
                g.dispose();
            }
        }

        private void grid(Graphics2D g, int top, int rows, int step, int color) {
            if (step * this.ppb < 8.0) {
                return;
            }
            g.setColor(new Color(color, true));
            int width = (int) Math.ceil((this.job.x2() - this.job.x1() + 1) * this.ppb);
            for (long gx = Math.floorDiv(this.job.x1(), step) * (long) step; gx <= this.job.x2() + 1L; gx += step) {
                g.fillRect((int) Math.round(this.x(gx)), top, 1, rows);
            }
            int minZ = blockAt(this.job.z1(), top, this.job.scale()) - step;
            int maxZ = blockAt(this.job.z1(), top + rows, this.job.scale()) + step;
            for (long gz = Math.floorDiv(minZ, step) * (long) step; gz <= maxZ; gz += step) {
                g.fillRect(0, (int) Math.round(this.z(gz)), width, 1);
            }
        }

        private void dot(Graphics2D g, int x, int z, int radius, int color, int top, int rows) {
            if (z + radius + 2 < top || z - radius - 2 > top + rows) {
                return;
            }
            Ellipse2D circle = new Ellipse2D.Double(x - radius, z - radius, radius * 2.0, radius * 2.0);
            g.setColor(new Color(color, true));
            g.fill(circle);
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.0F));
            g.draw(circle);
        }

        private void label(Graphics2D g, String text, int x, int baseline, int top, int rows) {
            if (text.isEmpty() || baseline + 4 < top || baseline - 14 > top + rows) {
                return;
            }
            g.setColor(new Color(0xC0000000, true));
            g.drawString(text, x + 1, baseline + 1);
            g.setColor(Color.WHITE);
            g.drawString(text, x, baseline);
        }
    }

    static final class PngWriter implements AutoCloseable {
        private final DataOutputStream out;
        private final DeflaterOutputStream deflate;
        private final Deflater deflater = new Deflater(6);
        private byte[] line = new byte[0];

        PngWriter(OutputStream stream, int width, int height) throws IOException {
            this.out = new DataOutputStream(stream);
            this.out.write(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });
            ByteArrayOutputStream header = new ByteArrayOutputStream();
            DataOutputStream headerData = new DataOutputStream(header);
            headerData.writeInt(width);
            headerData.writeInt(height);
            headerData.write(new byte[] { 8, 6, 0, 0, 0 });
            this.chunk("IHDR", header.toByteArray(), header.size());
            this.deflate = new DeflaterOutputStream(new OutputStream() {
                private final byte[] pending = new byte[1 << 16];
                private int size;

                @Override
                public void write(int b) throws IOException {
                    this.write(new byte[] { (byte) b }, 0, 1);
                }

                @Override
                public void write(byte[] b, int off, int len) throws IOException {
                    while (len > 0) {
                        int n = Math.min(len, this.pending.length - this.size);
                        System.arraycopy(b, off, this.pending, this.size, n);
                        this.size += n;
                        off += n;
                        len -= n;
                        if (this.size == this.pending.length) {
                            this.flush();
                        }
                    }
                }

                @Override
                public void flush() throws IOException {
                    if (this.size > 0) {
                        PngWriter.this.chunk("IDAT", this.pending, this.size);
                        this.size = 0;
                    }
                }
            }, this.deflater, 1 << 16);
        }

        void rows(int[] argb, int width, int rows) throws IOException {
            int stride = width * 4 + 1;
            if (this.line.length != stride) {
                this.line = new byte[stride];
            }
            for (int row = 0; row < rows; row++) {
                this.line[0] = 1;
                int previous = 0;
                for (int x = 0; x < width; x++) {
                    int c = argb[row * width + x];
                    int rgba = c << 8 | c >>> 24;
                    int i = 1 + x * 4;
                    this.line[i] = (byte) ((rgba >>> 24) - (previous >>> 24));
                    this.line[i + 1] = (byte) ((rgba >>> 16) - (previous >>> 16));
                    this.line[i + 2] = (byte) ((rgba >>> 8) - (previous >>> 8));
                    this.line[i + 3] = (byte) (rgba - previous);
                    previous = rgba;
                }
                this.deflate.write(this.line, 0, stride);
            }
        }

        private void chunk(String type, byte[] data, int length) throws IOException {
            byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            CRC32 crc = new CRC32();
            crc.update(typeBytes);
            crc.update(data, 0, length);
            this.out.writeInt(length);
            this.out.write(typeBytes);
            this.out.write(data, 0, length);
            this.out.writeInt((int) crc.getValue());
        }

        @Override
        public void close() throws IOException {
            try {
                this.deflate.finish();
                this.deflate.flush();
            } finally {
                this.deflater.end();
            }
            this.chunk("IEND", new byte[0], 0);
            this.out.flush();
        }
    }
}
