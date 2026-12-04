package com.mamiyaotaru.voxelmap.legacy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class IBakedModel {
    static final IBakedModel EMPTY = new IBakedModel();
    private final List<List<BakedQuad>> faceQuads = new ArrayList<>(6);
    private final List<BakedQuad> generalQuads = new ArrayList<>();

    IBakedModel() {
        for (int i = 0; i < 6; i++) {
            this.faceQuads.add(new ArrayList<>());
        }
    }

    void add(EnumFacing cullFace, BakedQuad quad) {
        if (cullFace == null) {
            this.generalQuads.add(quad);
        } else {
            this.faceQuads.get(cullFace.ordinal()).add(quad);
        }
    }

    public List<BakedQuad> getFaceQuads(EnumFacing side) {
        return Collections.unmodifiableList(this.faceQuads.get(side.ordinal()));
    }

    public List<BakedQuad> getGeneralQuads() {
        return Collections.unmodifiableList(this.generalQuads);
    }
}
