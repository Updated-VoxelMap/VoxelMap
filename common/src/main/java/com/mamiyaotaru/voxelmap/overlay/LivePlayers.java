package com.mamiyaotaru.voxelmap.overlay;

import com.github.bsideup.jabel.Desugar;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import net.minecraft.util.Mth;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;

public final class LivePlayers {
    @Desugar
    public record Entry(UUID id, String name, double fromX, double fromY, double fromZ, int x, int y, int z, long updatedAt, long lerpMillis, long expiresAt) {
        private double progress(long now) {
            return this.lerpMillis <= 0 ? 1.0 : Mth.clamp((double) (now - this.updatedAt) / this.lerpMillis, 0.0, 1.0);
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
    private static final Map<UUID, RemotePlayer> entities = new HashMap<>();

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
        entities.remove(id);
    }

    public static void clear() {
        players.clear();
        entities.clear();
    }

    public static RemotePlayer entity(Entry entry, long now) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        RemotePlayer player = entities.get(entry.id());
        if (player == null || player.level != level) {
            player = new RemotePlayer(level, new GameProfile(entry.id(), entry.name()));
            player.setId(-1);
            entities.put(entry.id(), player);
        }
        player.setPos(entry.x(now) + 0.5, entry.y(now), entry.z(now) + 0.5);
        player.xo = player.getX();
        player.yo = player.getY();
        player.zo = player.getZ();
        return player;
    }

    public static boolean isLive(Entity entity) {
        return entities.get(entity.getUUID()) == entity;
    }

    public static boolean move(Entity entity, long now) {
        Entry entry = players.get(entity.getUUID());
        return entry != null && now < entry.expiresAt() && entity(entry, now) == entity;
    }

    public static List<Entry> current(long now) {
        players.values().removeIf(entry -> now >= entry.expiresAt());
        return new ArrayList<>(players.values());
    }
}
