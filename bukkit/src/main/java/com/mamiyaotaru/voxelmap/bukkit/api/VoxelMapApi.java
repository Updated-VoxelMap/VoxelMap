package com.mamiyaotaru.voxelmap.bukkit.api;

import java.util.UUID;
import java.util.function.BiPredicate;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.mamiyaotaru.voxelmap.server.overlay.OverlayCategory;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayRegion;

public interface VoxelMapApi {
    void putCategory(OverlayCategory category);

    boolean removeCategory(String id);

    String registerIcon(byte[] png);

    void putRegion(World world, OverlayRegion region);

    boolean removeRegion(World world, String id);

    void putMarker(World world, OverlayMarker marker);

    boolean removeMarker(World world, String id);

    void hidePlayer(Plugin owner, UUID player);

    void showPlayer(Plugin owner, UUID player);

    boolean isPlayerHidden(UUID player);

    void setPlayerFilter(Plugin owner, BiPredicate<Player, Player> visible);
}
