package com.mamiyaotaru.voxelmap.legacy;

import java.nio.ByteBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.apache.commons.lang3.tuple.Pair;

public class VertexBuffer implements AutoCloseable {
	private int id;
	private final VertexFormat format;
	private int vertexCount;

	public VertexBuffer(VertexFormat format) {
		this.format = format;
		this.id = OpenGlHelper.glGenBuffers();
	}

	public void bind() {
		OpenGlHelper.glBindBuffer(OpenGlHelper.GL_ARRAY_BUFFER, this.id);
	}

	public void upload(BufferBuilder builder) {
		Pair<BufferBuilder.DrawState, ByteBuffer> pair = builder.popNextBuffer();
		if (this.id != -1) {
			ByteBuffer data = pair.getRight();
			this.vertexCount = data.remaining() / this.format.getVertexSize();
			this.bind();
			OpenGlHelper.glBufferData(OpenGlHelper.GL_ARRAY_BUFFER, data, OpenGlHelper.GL_STATIC_DRAW);
			unbind();
		}
	}

	public void draw(Matrix4f matrix, int mode) {
		RenderSystem.pushMatrix();
		RenderSystem.loadIdentity();
		RenderSystem.multMatrix(matrix);
		net.minecraft.client.renderer.GlStateManager.glDrawArrays(mode, 0, this.vertexCount);
		RenderSystem.popMatrix();
	}

	public static void unbind() {
		OpenGlHelper.glBindBuffer(OpenGlHelper.GL_ARRAY_BUFFER, 0);
	}

	@Override
	public void close() {
		if (this.id >= 0) {
			OpenGlHelper.glDeleteBuffers(this.id);
			this.id = -1;
		}
	}
}
