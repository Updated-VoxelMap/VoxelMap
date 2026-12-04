package com.mamiyaotaru.voxelmap.legacy;

import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL15;
import org.apache.commons.lang3.tuple.Pair;

public class VertexBuffer implements AutoCloseable {
	private int id;
	private final VertexFormat format;
	private int vertexCount;

	public VertexBuffer(VertexFormat format) {
		this.format = format;
		this.id = GL15.glGenBuffers();
	}

	public void bind() {
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, this.id);
	}

	public void upload(BufferBuilder builder) {
		Pair<BufferBuilder.DrawState, ByteBuffer> pair = builder.popNextBuffer();
		if (this.id != -1) {
			ByteBuffer data = pair.getRight();
			this.vertexCount = data.remaining() / this.format.getVertexSize();
			this.bind();
			GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
			unbind();
		}
	}

	public void draw(Matrix4f matrix, int mode) {
		RenderSystem.pushMatrix();
		RenderSystem.loadIdentity();
		RenderSystem.multMatrix(matrix);
		org.lwjgl.opengl.GL11.glDrawArrays(mode, 0, this.vertexCount);
		RenderSystem.popMatrix();
	}

	public static void unbind() {
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
	}

	@Override
	public void close() {
		if (this.id >= 0) {
			GL15.glDeleteBuffers(this.id);
			this.id = -1;
		}
	}
}
