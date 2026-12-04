package com.mamiyaotaru.voxelmap.legacy;

public interface MultiBufferSource {
	static MultiBufferSource.BufferSource immediate(BufferBuilder builder) {
		return new MultiBufferSource.BufferSource(builder);
	}

	VertexConsumer getBuffer(RenderType renderType);

	class BufferSource implements MultiBufferSource {
		protected final BufferBuilder builder;
		protected RenderType lastState;

		protected BufferSource(BufferBuilder builder) {
			this.builder = builder;
		}

		@Override
		public VertexConsumer getBuffer(RenderType renderType) {
			if (this.lastState != null && this.lastState != renderType) {
				this.endBatch(this.lastState);
			}
			if (!this.builder.building()) {
				this.builder.begin(renderType.mode(), renderType.format());
			}
			this.lastState = renderType;
			return this.builder;
		}

		public void endBatch() {
			if (this.lastState != null) {
				this.endBatch(this.lastState);
			}
		}

		public void endBatch(RenderType renderType) {
			if (this.lastState == renderType) {
				renderType.end(this.builder, 0, 0, 0);
				this.lastState = null;
			}
		}
	}
}
