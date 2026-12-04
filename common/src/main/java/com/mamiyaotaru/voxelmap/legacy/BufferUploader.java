package com.mamiyaotaru.voxelmap.legacy;

import java.nio.ByteBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.apache.commons.lang3.tuple.Pair;

public final class BufferUploader {
	private BufferUploader() {
	}

	public static void end(BufferBuilder builder) {
		Pair<BufferBuilder.DrawState, ByteBuffer> pair = builder.popNextBuffer();
		BufferBuilder.DrawState drawState = pair.getLeft();
		draw(pair.getRight(), drawState.mode(), drawState.format(), drawState.vertexCount());
	}

	private static void draw(ByteBuffer buffer, int mode, VertexFormat format, int count) {
		if (count <= 0) {
			return;
		}
		if (OpenGlHelper.vboSupported) {
			VertexBuffer.unbind();
		}
		format.setupBufferState(buffer);
		net.minecraft.client.renderer.GlStateManager.glDrawArrays(mode, 0, count);
		format.clearBufferState();
	}
}
