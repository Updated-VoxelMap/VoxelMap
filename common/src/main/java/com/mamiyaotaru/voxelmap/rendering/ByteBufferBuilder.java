package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.lwjgl.system.MemoryUtil;

public final class ByteBufferBuilder implements AutoCloseable {
    private BufferBuilder builder;

    public ByteBufferBuilder(int capacity) {
        this.builder = new BufferBuilder(capacity);
    }

    public BufferBuilder begin(VertexFormat.Mode mode, VertexFormat format) {
        this.builder.begin(mode, format);
        return this.builder;
    }

    @Override
    public void close() {
        BufferBuilder released = this.builder;
        this.builder = null;
        if (released != null) {
            MemoryUtil.getAllocator(false).free(MemoryUtil.memAddress0(released.buffer));
        }
    }
}
