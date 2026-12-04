package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import java.nio.ByteBuffer;
import org.jetbrains.annotations.Nullable;

public final class MeshData implements AutoCloseable {
    private final BufferBuilder builder;
    private final BufferBuilder.DrawState drawState;
    private boolean closed;

    private MeshData(BufferBuilder builder, BufferBuilder.DrawState drawState) {
        this.builder = builder;
        this.drawState = drawState;
    }

    @Nullable
    public static MeshData of(BufferBuilder builder) {
        builder.end();
        BufferBuilder.DrawState drawState = builder.vertexCounts.get(builder.vertexCounts.size() - 1);
        if (drawState.vertexCount() == 0) {
            builder.discard();
            return null;
        }
        return new MeshData(builder, drawState);
    }

    public BufferBuilder buffer() {
        this.closed = true;
        return this.builder;
    }

    public ByteBuffer vertexBuffer() {
        ByteBuffer slice = this.builder.buffer.duplicate();
        slice.position(0);
        slice.limit(this.drawState.vertexCount() * this.drawState.format().getVertexSize());
        return slice.slice();
    }

    public BufferBuilder.DrawState drawState() {
        return this.drawState;
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            this.builder.discard();
        }
    }
}
