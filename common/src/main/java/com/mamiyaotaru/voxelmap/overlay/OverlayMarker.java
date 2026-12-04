package com.mamiyaotaru.voxelmap.overlay;

import com.github.bsideup.jabel.Desugar;

@Desugar
public record OverlayMarker(String id, String categoryId, String label, String tooltip, int x, int y, int z, String iconHash, int color) {
}
