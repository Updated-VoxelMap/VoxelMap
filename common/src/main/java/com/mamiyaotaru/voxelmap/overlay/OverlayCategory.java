package com.mamiyaotaru.voxelmap.overlay;

import com.github.bsideup.jabel.Desugar;

@Desugar
public record OverlayCategory(String id, String name, int color, boolean defaultVisible, int sortOrder) {
}
