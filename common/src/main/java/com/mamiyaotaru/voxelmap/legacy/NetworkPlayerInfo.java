package com.mamiyaotaru.voxelmap.legacy;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

public final class NetworkPlayerInfo {
    private static final Map<UUID, ResourceLocation> SKINS = new ConcurrentHashMap<>();
    private final GameProfile profile;
    private final int responseTime;

    private NetworkPlayerInfo(GameProfile profile, int responseTime) {
        this.profile = profile;
        this.responseTime = responseTime;
    }

    public static List<NetworkPlayerInfo> all(NetHandlerPlayClient connection) {
        List<NetworkPlayerInfo> infos = new ArrayList<>();
        if (connection == null) {
            return infos;
        }
        for (Object entry : connection.playerInfoList) {
            GuiPlayerInfo info = (GuiPlayerInfo) entry;
            infos.add(new NetworkPlayerInfo(profile(info.name), info.responseTime));
        }
        return infos;
    }

    public static NetworkPlayerInfo get(NetHandlerPlayClient connection, UUID id) {
        for (NetworkPlayerInfo info : all(connection)) {
            if (id.equals(info.profile.getId())) {
                return info;
            }
        }
        return null;
    }

    private static GameProfile profile(String name) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld != null) {
            EntityPlayer player = minecraft.theWorld.getPlayerEntityByName(name);
            if (player != null) {
                return player.getGameProfile();
            }
        }
        return new GameProfile(offlineId(name), name);
    }

    public static UUID offlineId(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    public GameProfile getGameProfile() {
        return this.profile;
    }

    public int getResponseTime() {
        return this.responseTime;
    }

    public ResourceLocation getLocationSkin() {
        return skin(this.profile.getId(), this.profile.getName());
    }

    public static ResourceLocation skin(UUID id, String name) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld != null) {
            for (Object entry : minecraft.theWorld.playerEntities) {
                if (entry instanceof AbstractClientPlayer player && id.equals(player.getUniqueID())) {
                    return player.getLocationSkin();
                }
            }
        }
        ResourceLocation cached = SKINS.get(id);
        if (cached != null) {
            return cached;
        }
        SKINS.put(id, AbstractClientPlayer.locationStevePng);
        if (name != null && !name.isEmpty()) {
            CompletableFuture.supplyAsync(() -> minecraft.func_152347_ac().fillProfileProperties(new GameProfile(id, name), true), ForkJoinPool.commonPool()).thenAcceptAsync(profile -> {
                MinecraftProfileTexture texture = minecraft.func_152347_ac().getTextures(profile, false).get(MinecraftProfileTexture.Type.SKIN);
                if (texture != null) {
                    SKINS.put(id, minecraft.func_152342_ad().func_152792_a(texture, MinecraftProfileTexture.Type.SKIN));
                }
            }, Legacy::addScheduledTask);
        }
        return AbstractClientPlayer.locationStevePng;
    }
}
