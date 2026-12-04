package com.mamiyaotaru.voxelmap.fabric;

import com.google.common.collect.ImmutableList;
import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class VoxelMapServerApi {
    static LivePlayerTracker<ServerPlayer> tracker;
    static volatile MinecraftServer server;

    private VoxelMapServerApi() {
    }

    public static void hidePlayer(String owner, UUID player) {
        if (ready()) {
            tracker.hide(owner, player);
            run(() -> {
                if (tracker.isHidden(player)) {
                    tracker.remove(player, players());
                }
            });
        }
    }

    public static void showPlayer(String owner, UUID player) {
        if (ready()) {
            tracker.unhide(owner, player);
        }
    }

    public static boolean isPlayerHidden(UUID player) {
        return tracker != null && tracker.isHidden(player);
    }

    public static void setPlayerFilter(String owner, BiPredicate<ServerPlayer, ServerPlayer> visible) {
        if (ready()) {
            tracker.setFilter(owner, visible);
            run(() -> tracker.prune(players()));
        }
    }

    private static boolean ready() {
        if (tracker == null && FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            throw new IllegalStateException("VoxelMap server is not initialized yet, call this from ServerLifecycleEvents.SERVER_STARTING or later");
        }
        return tracker != null;
    }

    private static void run(Runnable task) {
        MinecraftServer current = server;
        if (current != null) {
            current.execute(task);
        }
    }

    private static List<ServerPlayer> players() {
        MinecraftServer current = server;
        return current == null ? ImmutableList.of() : current.getPlayerList().getPlayers();
    }
}
