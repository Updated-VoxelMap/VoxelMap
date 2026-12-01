package com.mamiyaotaru.voxelmap.paper.api;

import com.mamiyaotaru.voxelmap.server.overlay.OverlayCategory;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayRegion;
import org.bukkit.World;

public interface VoxelMapApi {
    void putCategory(OverlayCategory category);

    boolean removeCategory(String id);

    String registerIcon(byte[] png);

    void putRegion(World world, OverlayRegion region);

    boolean removeRegion(World world, String id);

    void putMarker(World world, OverlayMarker marker);

    boolean removeMarker(World world, String id);
}
