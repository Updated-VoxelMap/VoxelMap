package com.mamiyaotaru.voxelmap.overlay;

import com.mamiyaotaru.voxelmap.legacy.NetworkPlayerInfo;
import com.github.bsideup.jabel.Desugar;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import net.minecraft.util.MathHelper;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;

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
    private static final Map<UUID, EntityOtherPlayerMP> entities = new HashMap<>();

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

    public static EntityOtherPlayerMP entity(Entry entry, long now) {
        WorldClient level = Minecraft.getMinecraft().theWorld;
        if (level == null) {
            return null;
        }
        EntityOtherPlayerMP player = entities.get(entry.id());
        if (player == null || player.worldObj != level) {
            player = new EntityOtherPlayerMP(level, new GameProfile(entry.id(), entry.name()));
            player.setEntityId(-1);
            entities.put(entry.id(), player);
        }
        player.func_152121_a(MinecraftProfileTexture.Type.SKIN, NetworkPlayerInfo.skin(entry.id(), entry.name()));
        player.setPosition(entry.x(now) + 0.5, entry.y(now) + player.yOffset, entry.z(now) + 0.5);
        player.prevPosX = player.lastTickPosX = player.posX;
        player.prevPosY = player.lastTickPosY = player.posY;
        player.prevPosZ = player.lastTickPosZ = player.posZ;
        return player;
    }

    public static boolean isLive(Entity entity) {
        return entities.get(entity.getUniqueID()) == entity;
    }

    public static boolean move(Entity entity, long now) {
        Entry entry = players.get(entity.getUniqueID());
        return entry != null && now < entry.expiresAt() && entity(entry, now) == entity;
    }

    public static List<Entry> current(long now) {
        players.values().removeIf(entry -> now >= entry.expiresAt());
        return new ArrayList<>(players.values());
    }
}
