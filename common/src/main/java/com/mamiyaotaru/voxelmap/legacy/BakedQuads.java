package com.mamiyaotaru.voxelmap.legacy;

import java.util.List;

public final class BakedQuads {
    public static final int COLOR_OFFSET = 3;
    public static final int UV_OFFSET = 4;

    private BakedQuads() {
    }

    public static List<BakedQuad> get(IBakedModel model, EnumFacing side) {
        return side == null ? model.getGeneralQuads() : model.getFaceQuads(side);
    }

    public static List<BakedQuad> get(IBakedModel model, EnumFacing side, long seed) {
        return get(model, side);
    }

    public static int stride(BakedQuad quad) {
        return quad.getVertexData().length / 4;
    }
}
