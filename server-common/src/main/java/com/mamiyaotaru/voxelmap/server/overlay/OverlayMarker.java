package com.mamiyaotaru.voxelmap.server.overlay;

import com.github.bsideup.jabel.Desugar;

@Desugar
public record OverlayMarker(String id, String categoryId, String label, String tooltip, int x, int y, int z, String iconHash, int colorArgb) {
    public OverlayMarker {
        OverlayChecks.requireId(id, "marker id");
        OverlayChecks.requireCategoryRef(categoryId);
        OverlayChecks.requireText(label, "label");
        OverlayChecks.requireText(tooltip, "tooltip");
        OverlayChecks.requireIconHash(iconHash, true);
    }
}
