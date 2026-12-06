package com.mamiyaotaru.voxelmap.overlay;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.util.MathHelper;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Properties;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;

public final class OverlayManager {
    public static final String UNCATEGORIZED = "";
    private static final int PROTOCOL_VERSION = 1;
    private static final int MAX_STRING = 32767;
    private static final int MAX_ID = 128;

    private static final Map<String, OverlayCategory> categories = new LinkedHashMap<>();
    private static final Map<String, OverlayRegion> regions = new LinkedHashMap<>();
    private static final Map<String, OverlayMarker> markers = new LinkedHashMap<>();
    private static final Map<String, Boolean> visibility = new HashMap<>();
    private static String visibilityWorld;

    private OverlayManager() {
    }

    public static void receive(byte[] data) {
        List<Consumer<Void>> ops;
        try {
            ops = decode(new PacketBuffer(Unpooled.wrappedBuffer(data)));
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().warn("Ignoring malformed VoxelMap overlay payload: " + e.getMessage());
            return;
        }
        Legacy.addScheduledTask(() -> {
            for (Consumer<Void> op : ops) {
                try {
                    op.accept(null);
                } catch (RuntimeException e) {
                    VoxelConstants.getLogger().warn("Ignoring bad VoxelMap overlay op: " + e.getMessage());
                }
            }
        });
    }

    static List<Consumer<Void>> decode(PacketBuffer buf) {
        int version = buf.readByte();
        if (version != PROTOCOL_VERSION) {
            throw new IllegalArgumentException("unsupported protocol version " + version);
        }
        int count = buf.readVarIntFromBuffer();
        if (count < 0 || count > 100000) {
            throw new IllegalArgumentException("bad op count " + count);
        }
        List<Consumer<Void>> ops = new ArrayList<>(Math.min(count, 1024));
        for (int i = 0; i < count; i++) {
            int code = buf.readVarIntFromBuffer();
            switch (code) {
                case 0 -> ops.add(ignored -> clear());
                case 1 -> {
                    OverlayCategory category = new OverlayCategory(id(buf), Legacy.readString(buf, MAX_STRING), buf.readInt(), buf.readBoolean(), buf.readVarIntFromBuffer());
                    ops.add(ignored -> categories.put(category.id(), category));
                }
                case 2 -> {
                    String id = id(buf);
                    ops.add(ignored -> categories.remove(id));
                }
                case 3 -> {
                    OverlayRegion region = readRegion(buf);
                    ops.add(ignored -> regions.put(region.id(), region));
                }
                case 4 -> {
                    String id = id(buf);
                    ops.add(ignored -> regions.remove(id));
                }
                case 5 -> {
                    OverlayMarker marker = new OverlayMarker(id(buf), categoryId(buf), Legacy.readString(buf, MAX_STRING), Legacy.readString(buf, MAX_STRING), buf.readInt(), buf.readInt(), buf.readInt(), Legacy.readString(buf, 64), buf.readInt());
                    ops.add(ignored -> markers.put(marker.id(), marker));
                }
                case 6 -> {
                    String id = id(buf);
                    ops.add(ignored -> markers.remove(id));
                }
                case 7 -> {
                    int n = buf.readVarIntFromBuffer();
                    if (n < 0 || n > 65536) {
                        throw new IllegalArgumentException("bad manifest size " + n);
                    }
                    List<String> hashes = new ArrayList<>(n);
                    for (int k = 0; k < n; k++) {
                        hashes.add(Legacy.readString(buf, 64));
                    }
                    ops.add(ignored -> OverlayIcons.manifest(hashes));
                }
                case 8 -> {
                    String hash = Legacy.readString(buf, 64);
                    int total = buf.readVarIntFromBuffer();
                    int offset = buf.readVarIntFromBuffer();
                    int chunkLength = buf.readVarIntFromBuffer();
                    if (chunkLength < 0 || chunkLength > OverlayIcons.MAX_ICON_BYTES || chunkLength > buf.readableBytes()) {
                        throw new io.netty.handler.codec.DecoderException("ByteArray with size " + chunkLength + " is bigger than allowed " + OverlayIcons.MAX_ICON_BYTES);
                    }
                    byte[] chunk = new byte[chunkLength];
                    buf.readBytes(chunk);
                    ops.add(ignored -> OverlayIcons.data(hash, total, offset, chunk));
                }
                case 9 -> {
                    UUID id = UUID.fromString(Legacy.readString(buf, 36));
                    String name = Legacy.readString(buf, MAX_ID);
                    int x = buf.readInt();
                    int y = buf.readInt();
                    int z = buf.readInt();
                    int ttl = MathHelper.clamp_int(buf.readVarIntFromBuffer(), 0, 600_000);
                    ops.add(ignored -> LivePlayers.put(id, name, x, y, z, ttl, System.currentTimeMillis()));
                }
                case 10 -> {
                    UUID id = UUID.fromString(Legacy.readString(buf, 36));
                    ops.add(ignored -> LivePlayers.remove(id));
                }
                default -> throw new IllegalArgumentException("unknown op " + code);
            }
        }
        return ops;
    }

    private static OverlayRegion readRegion(PacketBuffer buf) {
        String id = id(buf);
        String categoryId = categoryId(buf);
        String label = Legacy.readString(buf, MAX_STRING);
        String tooltip = Legacy.readString(buf, MAX_STRING);
        int fill = buf.readInt();
        int stroke = buf.readInt();
        int shape = buf.readByte();
        OverlayRegion region = switch (shape) {
            case 0 -> OverlayRegion.rectangle(id, categoryId, label, tooltip, fill, stroke, buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
            case 1 -> {
                int n = buf.readVarIntFromBuffer();
                if (n < 3 || n > OverlayRegion.MAX_POINTS) {
                    throw new IllegalArgumentException("bad polygon size " + n);
                }
                float[] xs = new float[n];
                float[] zs = new float[n];
                for (int i = 0; i < n; i++) {
                    xs[i] = buf.readInt();
                    zs[i] = buf.readInt();
                }
                yield new OverlayRegion(id, categoryId, label, tooltip, fill, stroke, xs, zs);
            }
            case 2 -> {
                int cx = buf.readInt();
                int cz = buf.readInt();
                int radius = buf.readInt();
                if (radius < 0 || radius > 30_000_000) {
                    throw new IllegalArgumentException("bad radius " + radius);
                }
                yield OverlayRegion.circle(id, categoryId, label, tooltip, fill, stroke, cx, cz, radius);
            }
            default -> throw new IllegalArgumentException("unknown shape " + shape);
        };
        if (buf.readBoolean()) {
            region.yRange(buf.readInt(), buf.readInt());
        }
        return region;
    }

    private static String id(PacketBuffer buf) {
        String id = Legacy.readString(buf, MAX_ID);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("empty id");
        }
        return id;
    }

    private static String categoryId(PacketBuffer buf) {
        return Legacy.readString(buf, MAX_ID);
    }

    public static void clear() {
        categories.clear();
        regions.clear();
        markers.clear();
        LivePlayers.clear();
        OverlayIcons.clearTransfers();
    }

    public static Collection<OverlayRegion> regions() {
        return regions.values();
    }

    public static Collection<OverlayMarker> markers() {
        return markers.values();
    }

    public static boolean isEmpty() {
        return regions.isEmpty() && markers.isEmpty();
    }

    public static OverlayCategory category(String id) {
        return categories.get(id);
    }

    public static List<OverlayCategory> visibleCategoryList() {
        List<OverlayCategory> list = new ArrayList<>();
        boolean uncategorized = false;
        for (OverlayRegion region : regions.values()) {
            uncategorized |= !categories.containsKey(region.categoryId());
        }
        for (OverlayMarker marker : markers.values()) {
            uncategorized |= !categories.containsKey(marker.categoryId());
        }
        list.addAll(categories.values());
        list.sort(Comparator.comparingInt(OverlayCategory::sortOrder).thenComparing(OverlayCategory::name, String.CASE_INSENSITIVE_ORDER));
        if (uncategorized) {
            list.add(new OverlayCategory(UNCATEGORIZED, "", 0xFFAAAAAA, true, Integer.MAX_VALUE));
        }
        return list;
    }

    public static boolean isVisible(String categoryId) {
        loadVisibility();
        OverlayCategory category = categories.get(categoryId);
        String key = category == null ? UNCATEGORIZED : categoryId;
        Boolean override = visibility.get(key);
        if (override != null) {
            return override;
        }
        return category == null || category.defaultVisible();
    }

    public static void setVisible(String categoryId, boolean visible) {
        loadVisibility();
        visibility.put(categoryId, visible);
        saveVisibility();
    }

    private static File visibilityFile() {
        return new File(Minecraft.getMinecraft().mcDataDir, "config/voxelmap-overlay-categories.properties");
    }

    private static String currentWorld() {
        String world = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentWorldName();
        return world == null ? "" : world;
    }

    private static void loadVisibility() {
        String world = currentWorld();
        if (world.equals(visibilityWorld)) {
            return;
        }
        visibilityWorld = world;
        visibility.clear();
        Properties properties = new Properties();
        File file = visibilityFile();
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException e) {
                VoxelConstants.getLogger().warn("Could not read overlay category settings", e);
            }
        }
        String prefix = world + "|";
        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                visibility.put(key.substring(prefix.length()), Boolean.parseBoolean(properties.getProperty(key)));
            }
        }
    }

    private static void saveVisibility() {
        Properties properties = new Properties();
        File file = visibilityFile();
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException e) {
                VoxelConstants.getLogger().warn("Could not read overlay category settings", e);
            }
        }
        String prefix = visibilityWorld + "|";
        properties.keySet().removeIf(key -> key.toString().startsWith(prefix));
        for (Map.Entry<String, Boolean> entry : visibility.entrySet()) {
            properties.setProperty(prefix + entry.getKey(), entry.getValue().toString());
        }
        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            properties.store(writer, null);
        } catch (IOException e) {
            VoxelConstants.getLogger().warn("Could not save overlay category settings", e);
        }
    }
}
