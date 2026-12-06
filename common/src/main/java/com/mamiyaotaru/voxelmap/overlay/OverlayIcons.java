package com.mamiyaotaru.voxelmap.overlay;

import com.google.common.collect.ImmutableList;
import com.google.common.io.BaseEncoding;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import com.mamiyaotaru.voxelmap.persistent.ThreadManager;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.legacy.NativeImage;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

public final class OverlayIcons {
    public static final int MAX_ICON_BYTES = 32768;
    public static final int MAX_ICON_SIZE = 64;
    public static final long CACHE_BUDGET_BYTES = 16L * 1024L * 1024L;
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");

    private static final Map<String, ResourceLocation> loaded = new HashMap<>();
    private static final Set<String> pending = new HashSet<>();
    private static final Map<String, Assembly> assemblies = new HashMap<>();
    private static final Map<String, Long> requested = new HashMap<>();
    private static final int MAX_LOADED = 4096;
    private static final int MAX_ASSEMBLIES = 64;
    private static final long REQUEST_TIMEOUT = 30000L;

    private OverlayIcons() {
    }

    public static boolean isValidHash(String hash) {
        return HASH.matcher(hash).matches();
    }

    public static ResourceLocation get(String hash) {
        return loaded.get(hash);
    }

    static void manifest(List<String> hashes) {
        List<String> missing = new ArrayList<>();
        for (String hash : hashes) {
            if (!isValidHash(hash) || loaded.containsKey(hash) || pending.contains(hash) && System.currentTimeMillis() - requested.getOrDefault(hash, 0L) < REQUEST_TIMEOUT) {
                continue;
            }
            if (loaded.size() >= MAX_LOADED) {
                break;
            }
            File file = cacheFile(hash);
            pending.add(hash);
            if (file.isFile()) {
                ThreadManager.executorService.execute(() -> {
                    try {
                        byte[] bytes = Files.readAllBytes(file.toPath());
                        file.setLastModified(System.currentTimeMillis());
                        decodeAndUpload(hash, bytes, false);
                    } catch (IOException e) {
                        Minecraft.getMinecraft().addScheduledTask(() -> {
                            pending.remove(hash);
                            requestIcons(ImmutableList.of(hash));
                        });
                    }
                });
            } else {
                missing.add(hash);
                requested.put(hash, System.currentTimeMillis());
            }
        }
        requestIcons(missing);
    }

    private static void requestIcons(List<String> hashes) {
        for (int start = 0; start < hashes.size(); start += 256) {
            List<String> part = hashes.subList(start, Math.min(hashes.size(), start + 256));
            PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
            buf.writeByte(1);
            buf.writeVarIntToBuffer(part.size());
            for (String hash : part) {
                buf.writeString(hash);
            }
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            if (MultiLoaderManager.getPacketBridge() != null) {
                MultiLoaderManager.getPacketBridge().sendIconRequest(data);
            }
        }
    }

    static void data(String hash, int totalLength, int offset, byte[] chunk) {
        if (!isValidHash(hash) || loaded.containsKey(hash) || !requested.containsKey(hash) || totalLength <= 0 || totalLength > MAX_ICON_BYTES) {
            return;
        }
        if (offset < 0 || offset > totalLength - chunk.length) {
            assemblies.remove(hash);
            return;
        }
        Assembly assembly = assemblies.get(hash);
        if (assembly == null || assembly.data.length != totalLength) {
            if (assemblies.size() >= MAX_ASSEMBLIES) {
                return;
            }
            assembly = new Assembly(new byte[totalLength]);
            assemblies.put(hash, assembly);
        }
        System.arraycopy(chunk, 0, assembly.data, offset, chunk.length);
        assembly.received += chunk.length;
        if (assembly.received >= totalLength) {
            assemblies.remove(hash);
            requested.remove(hash);
            byte[] bytes = assembly.data;
            pending.add(hash);
            ThreadManager.executorService.execute(() -> decodeAndUpload(hash, bytes, true));
        }
    }

    private static void decodeAndUpload(String hash, byte[] bytes, boolean store) {
        if (!hash.equals(sha256(bytes)) || bytes.length > MAX_ICON_BYTES) {
            VoxelConstants.getLogger().warn("Rejected server icon " + hash + ": hash mismatch or too large");
            Minecraft.getMinecraft().addScheduledTask(() -> {
                pending.remove(hash);
            });
            return;
        }
        if (!pngSizeOk(bytes)) {
            VoxelConstants.getLogger().warn("Rejected server icon " + hash + ": not a PNG of at most 64x64");
            Minecraft.getMinecraft().addScheduledTask(() -> {
                pending.remove(hash);
            });
            return;
        }
        NativeImage image;
        try {
            image = NativeImage.read(new java.io.ByteArrayInputStream(bytes));
        } catch (IOException | RuntimeException e) {
            VoxelConstants.getLogger().warn("Rejected server icon " + hash + ": not a PNG");
            Minecraft.getMinecraft().addScheduledTask(() -> {
                pending.remove(hash);
            });
            return;
        }
        if (image.getWidth() > MAX_ICON_SIZE || image.getHeight() > MAX_ICON_SIZE) {
            image.close();
            VoxelConstants.getLogger().warn("Rejected server icon " + hash + ": larger than 64x64");
            Minecraft.getMinecraft().addScheduledTask(() -> {
                pending.remove(hash);
            });
            return;
        }
        if (store) {
            store(hash, bytes);
        }
        Minecraft.getMinecraft().addScheduledTask(() -> {
            pending.remove(hash);
            ResourceLocation id = new ResourceLocation(VoxelConstants.MOD_ID, "overlay_icons/" + hash);
            ConfiguredDynamicTexture texture = new ConfiguredDynamicTexture(() -> "VoxelMap server icon", image);
            Minecraft.getMinecraft().getTextureManager().loadTexture(id, texture);
            texture.setSampler(RenderUtils.getSampler(true, false));
            loaded.put(hash, id);
        });
    }

    private static synchronized void store(String hash, byte[] bytes) {
        File dir = cacheDir();
        try {
            Files.createDirectories(dir.toPath());
            Files.write(cacheFile(hash).toPath(), bytes);
        } catch (IOException e) {
            VoxelConstants.getLogger().warn("Could not cache server icon " + hash, e);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".png"));
        if (files == null) {
            return;
        }
        long total = Arrays.stream(files).mapToLong(File::length).sum();
        Arrays.sort(files, Comparator.comparingLong(File::lastModified));
        for (File file : files) {
            if (total <= CACHE_BUDGET_BYTES) {
                break;
            }
            total -= file.length();
            file.delete();
        }
    }

    private static File cacheDir() {
        return new File(Minecraft.getMinecraft().mcDataDir, "voxelmap/cache/icons");
    }

    private static File cacheFile(String hash) {
        return new File(cacheDir(), hash + ".png");
    }

    static String sha256(byte[] bytes) {
        try {
            return BaseEncoding.base16().lowerCase().encode(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static void clearTransfers() {
        assemblies.clear();
        requested.clear();
        pending.clear();
    }

    private static boolean pngSizeOk(byte[] bytes) {
        if (bytes.length < 24 || (bytes[0] & 0xFF) != 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G'
                || bytes[12] != 'I' || bytes[13] != 'H' || bytes[14] != 'D' || bytes[15] != 'R') {
            return false;
        }
        long width = ((bytes[16] & 0xFFL) << 24) | ((bytes[17] & 0xFF) << 16) | ((bytes[18] & 0xFF) << 8) | (bytes[19] & 0xFF);
        long height = ((bytes[20] & 0xFFL) << 24) | ((bytes[21] & 0xFF) << 16) | ((bytes[22] & 0xFF) << 8) | (bytes[23] & 0xFF);
        return width > 0 && height > 0 && width <= MAX_ICON_SIZE && height <= MAX_ICON_SIZE;
    }

    private static final class Assembly {
        private final byte[] data;
        private int received;

        private Assembly(byte[] data) {
            this.data = data;
        }
    }
}
