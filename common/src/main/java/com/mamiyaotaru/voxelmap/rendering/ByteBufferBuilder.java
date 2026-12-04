package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import com.mamiyaotaru.voxelmap.legacy.VertexFormat;

public final class ByteBufferBuilder implements AutoCloseable {
    private BufferBuilder builder;

    public ByteBufferBuilder(int capacity) {
        this.builder = new BufferBuilder(Math.max(1, capacity / 4));
    }

    public BufferBuilder begin(int mode, VertexFormat format) {
        this.builder.begin(mode, format);
        return this.builder;
    }

    @Override
    public void close() {
        this.builder = null;
    }
}
