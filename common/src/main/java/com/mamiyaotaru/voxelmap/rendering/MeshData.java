package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.nio.ByteBuffer;
import org.jetbrains.annotations.Nullable;

public final class MeshData implements AutoCloseable {
    private final BufferBuilder.RenderedBuffer buffer;
    private boolean closed;

    private MeshData(BufferBuilder.RenderedBuffer buffer) {
        this.buffer = buffer;
    }

    @Nullable
    public static MeshData of(@Nullable BufferBuilder.RenderedBuffer buffer) {
        return buffer == null ? null : new MeshData(buffer);
    }

    public BufferBuilder.RenderedBuffer buffer() {
        this.closed = true;
        return this.buffer;
    }

    public ByteBuffer vertexBuffer() {
        return this.buffer.vertexBuffer();
    }

    public BufferBuilder.DrawState drawState() {
        return this.buffer.drawState();
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            this.buffer.release();
        }
    }
}
