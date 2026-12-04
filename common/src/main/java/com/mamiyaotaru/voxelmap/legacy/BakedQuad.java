package com.mamiyaotaru.voxelmap.legacy;

public final class BakedQuad {
    private final int[] vertexData;
    private final EnumFacing face;
    private final int tintIndex;

    public BakedQuad(int[] vertexData, int tintIndex, EnumFacing face) {
        this.vertexData = vertexData;
        this.tintIndex = tintIndex;
        this.face = face;
    }

    public int[] getVertexData() {
        return this.vertexData;
    }

    public EnumFacing getFace() {
        return this.face;
    }

    public int getTintIndex() {
        return this.tintIndex;
    }

    public boolean hasTintIndex() {
        return this.tintIndex != -1;
    }
}
