package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayCategory;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIcon;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayStore;
import java.util.UUID;
import java.util.function.BiPredicate;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

public final class VoxelMapServerApi {
    static LivePlayerTracker<EntityPlayerMP> tracker;
    static OverlayStore store;

    private VoxelMapServerApi() {
    }

    public static void hidePlayer(String owner, UUID player) {
        if (ready()) {
            tracker.hide(owner, player);
            VoxelMapForgeServerMod.runOnServer(() -> {
                if (tracker.isHidden(player)) {
                    tracker.remove(player, VoxelMapForgeServerMod.players());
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

    public static void setPlayerFilter(String owner, BiPredicate<EntityPlayerMP, EntityPlayerMP> visible) {
        if (ready()) {
            tracker.setFilter(owner, visible);
            VoxelMapForgeServerMod.runOnServer(() -> tracker.prune(VoxelMapForgeServerMod.players()));
        }
    }

    public static void putCategory(OverlayCategory category) {
        requireStore().putCategory(category);
    }

    public static boolean removeCategory(String id) {
        return requireStore().removeCategory(id);
    }

    public static String registerIcon(byte[] png) {
        return requireStore().putIcon(new OverlayIcon(png));
    }

    public static void putRegion(World world, OverlayRegion region) {
        requireStore().putRegion(VoxelMapForgeServerMod.worldId(world), region);
    }

    public static boolean removeRegion(World world, String id) {
        return requireStore().removeRegion(VoxelMapForgeServerMod.worldId(world), id);
    }

    public static void putMarker(World world, OverlayMarker marker) {
        requireStore().putMarker(VoxelMapForgeServerMod.worldId(world), marker);
    }

    public static boolean removeMarker(World world, String id) {
        return requireStore().removeMarker(VoxelMapForgeServerMod.worldId(world), id);
    }

    private static OverlayStore requireStore() {
        if (store == null) {
            throw new IllegalStateException("VoxelMap server is not initialized yet, call this from FMLServerStartingEvent or later");
        }
        return store;
    }

    private static boolean ready() {
        if (tracker == null) {
            throw new IllegalStateException("VoxelMap server is not initialized yet, call this from FMLServerStartingEvent or later");
        }
        return true;
    }
}
