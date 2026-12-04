package com.mamiyaotaru.voxelmap.server.overlay;

public record OverlayCategory(String id, String name, int colorArgb, boolean defaultVisible, int sortOrder) {
    public OverlayCategory {
        OverlayChecks.requireId(id, "category id");
        OverlayChecks.requireText(name, "category name");
    }
}
