package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.VertexSorting;

public enum ProjectionType {
    PERSPECTIVE(VertexSorting.DISTANCE_TO_ORIGIN),
    ORTHOGRAPHIC(VertexSorting.ORTHOGRAPHIC_Z);

    private final VertexSorting vertexSorting;

    ProjectionType(VertexSorting vertexSorting) {
        this.vertexSorting = vertexSorting;
    }

    public VertexSorting vertexSorting() {
        return vertexSorting;
    }
}
