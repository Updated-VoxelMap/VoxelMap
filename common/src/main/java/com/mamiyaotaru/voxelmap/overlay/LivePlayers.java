package com.mamiyaotaru.voxelmap.overlay;

import com.github.bsideup.jabel.Desugar;
import java.util.ArrayList;
import net.minecraft.util.MathHelper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;

public final class LivePlayers {
    @Desugar
    public record Entry(UUID id, String name, double fromX, double fromY, double fromZ, int x, int y, int z, long updatedAt, long lerpMillis, long expiresAt) {
        private double progress(long now) {
            return this.lerpMillis <= 0 ? 1.0 : MathHelper.clamp_double((double) (now - this.updatedAt) / this.lerpMillis, 0.0, 1.0);
        }

        public double x(long now) {
            return this.fromX + (this.x - this.fromX) * this.progress(now);
        }

        public double y(long now) {
            return this.fromY + (this.y - this.fromY) * this.progress(now);
        }

        public double z(long now) {
            return this.fromZ + (this.z - this.fromZ) * this.progress(now);
        }
    }

    private static final Map<UUID, Entry> players = new LinkedHashMap<>();

    private LivePlayers() {
    }

    public static void put(UUID id, String name, int x, int y, int z, int ttlMillis, long now) {
        Entry previous = players.get(id);
        if (previous == null || now >= previous.expiresAt()) {
            players.put(id, new Entry(id, name, x, y, z, x, y, z, now, 0, now + ttlMillis));
            return;
        }
        long lerp = Math.max(1L, Math.min(5000L, now - previous.updatedAt()));
        players.put(id, new Entry(id, name, previous.x(now), previous.y(now), previous.z(now), x, y, z, now, lerp, now + ttlMillis));
    }

    public static void remove(UUID id) {
        players.remove(id);
    }

    public static void clear() {
        players.clear();
    }

    public static ResourceLocation skinTexture(UUID id) {
        NetHandlerPlayClient connection = Minecraft.getMinecraft().getNetHandler();
        NetworkPlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        return info != null ? info.getLocationSkin() : DefaultPlayerSkin.getDefaultSkin(id);
    }

    public static List<Entry> current(long now) {
        players.values().removeIf(entry -> now >= entry.expiresAt());
        return new ArrayList<>(players.values());
    }
}
