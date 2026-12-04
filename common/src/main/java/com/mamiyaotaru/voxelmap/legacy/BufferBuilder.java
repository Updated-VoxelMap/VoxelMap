package com.mamiyaotaru.voxelmap.legacy;

import com.github.bsideup.jabel.Desugar;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;

public class BufferBuilder implements VertexConsumer {
	public ByteBuffer buffer;
	public final List<DrawState> vertexCounts = new ArrayList<>();
	private int lastRenderedCountIndex;
	private int totalRenderedBytes;
	private int nextElementByte;
	private int totalUploadedBytes;
	private int vertices;
	private int mode;
	private VertexFormat format;
	private boolean building;
	private boolean defaultColorSet;
	private int defaultR;
	private int defaultG;
	private int defaultB;
	private int defaultA;
	private int positionOffset;
	private int colorOffset;
	private int uv0Offset;
	private int uv1Offset;
	private int uv2Offset;
	private int normalOffset;

	public BufferBuilder(int capacity) {
		this.buffer = ByteBuffer.allocateDirect(capacity * 4).order(ByteOrder.nativeOrder());
	}

	private void ensureCapacity(int bytes) {
		if (this.nextElementByte + bytes > this.buffer.capacity()) {
			int capacity = this.buffer.capacity();
			int newCapacity = capacity + Math.max(bytes, Math.max(2097152, capacity / 2));
			ByteBuffer grown = ByteBuffer.allocateDirect(newCapacity).order(ByteOrder.nativeOrder());
			this.buffer.position(0);
			this.buffer.limit(capacity);
			grown.put(this.buffer);
			grown.clear();
			this.buffer = grown;
		}
	}

	public void begin(int mode, VertexFormat format) {
		if (this.building) {
			throw new IllegalStateException("Already building!");
		}
		this.building = true;
		this.mode = mode;
		this.format = format;
		this.positionOffset = format.offsetOf(DefaultVertexFormat.ELEMENT_POSITION);
		this.colorOffset = format.offsetOf(DefaultVertexFormat.ELEMENT_COLOR);
		this.uv0Offset = format.offsetOf(DefaultVertexFormat.ELEMENT_UV0);
		this.uv1Offset = format.offsetOf(DefaultVertexFormat.ELEMENT_UV1);
		this.uv2Offset = format.offsetOf(DefaultVertexFormat.ELEMENT_UV2);
		this.normalOffset = format.offsetOf(DefaultVertexFormat.ELEMENT_NORMAL);
		this.buffer.clear();
	}

	public void end() {
		if (!this.building) {
			throw new IllegalStateException("Not building!");
		}
		this.building = false;
		this.vertexCounts.add(new DrawState(this.format, this.vertices, this.mode));
		this.totalUploadedBytes += this.vertices * this.format.getVertexSize();
		this.vertices = 0;
		this.format = null;
	}

	public boolean building() {
		return this.building;
	}

	public VertexFormat getVertexFormat() {
		return this.format;
	}

	public Pair<DrawState, ByteBuffer> popNextBuffer() {
		DrawState drawState = this.vertexCounts.get(this.lastRenderedCountIndex++);
		this.buffer.position(this.totalRenderedBytes);
		this.totalRenderedBytes += drawState.vertexCount() * drawState.format().getVertexSize();
		this.buffer.limit(this.totalRenderedBytes);
		if (this.lastRenderedCountIndex == this.vertexCounts.size() && this.vertices == 0) {
			this.clear();
		}
		ByteBuffer slice = this.buffer.slice().order(ByteOrder.nativeOrder());
		this.buffer.clear();
		return Pair.of(drawState, slice);
	}

	public void clear() {
		this.discard();
	}

	public void discard() {
		this.totalRenderedBytes = 0;
		this.totalUploadedBytes = 0;
		this.nextElementByte = 0;
		this.vertexCounts.clear();
		this.lastRenderedCountIndex = 0;
		this.vertices = 0;
		this.building = false;
	}

	public void defaultColor(int r, int g, int b, int a) {
		this.defaultR = r;
		this.defaultG = g;
		this.defaultB = b;
		this.defaultA = a;
		this.defaultColorSet = true;
	}

	public void unsetDefaultColor() {
		this.defaultColorSet = false;
	}

	@Override
	public VertexConsumer vertex(double x, double y, double z) {
		this.ensureCapacity(this.format.getVertexSize());
		if (this.positionOffset >= 0) {
			int at = this.nextElementByte + this.positionOffset;
			this.buffer.putFloat(at, (float) x);
			this.buffer.putFloat(at + 4, (float) y);
			this.buffer.putFloat(at + 8, (float) z);
		}
		return this;
	}

	@Override
	public VertexConsumer color(int r, int g, int b, int a) {
		if (this.colorOffset >= 0) {
			int at = this.nextElementByte + this.colorOffset;
			this.buffer.put(at, (byte) r);
			this.buffer.put(at + 1, (byte) g);
			this.buffer.put(at + 2, (byte) b);
			this.buffer.put(at + 3, (byte) a);
		}
		return this;
	}

	@Override
	public VertexConsumer uv(float u, float v) {
		if (this.uv0Offset >= 0) {
			int at = this.nextElementByte + this.uv0Offset;
			this.buffer.putFloat(at, u);
			this.buffer.putFloat(at + 4, v);
		}
		return this;
	}

	@Override
	public VertexConsumer overlayCoords(int u, int v) {
		return this.putShorts(this.uv1Offset, u, v);
	}

	@Override
	public VertexConsumer uv2(int u, int v) {
		return this.putShorts(this.uv2Offset, u, v);
	}

	private VertexConsumer putShorts(int offset, int u, int v) {
		if (offset >= 0) {
			int at = this.nextElementByte + offset;
			this.buffer.putShort(at, (short) u);
			this.buffer.putShort(at + 2, (short) v);
		}
		return this;
	}

	@Override
	public VertexConsumer normal(float x, float y, float z) {
		if (this.normalOffset >= 0) {
			int at = this.nextElementByte + this.normalOffset;
			this.buffer.put(at, normalIntValue(x));
			this.buffer.put(at + 1, normalIntValue(y));
			this.buffer.put(at + 2, normalIntValue(z));
		}
		return this;
	}

	private static byte normalIntValue(float f) {
		return (byte) ((int) (Math.max(-1.0F, Math.min(1.0F, f)) * 127.0F) & 0xFF);
	}

	@Override
	public void endVertex() {
		if (this.defaultColorSet) {
			this.color(this.defaultR, this.defaultG, this.defaultB, this.defaultA);
		}
		this.nextElementByte += this.format.getVertexSize();
		this.vertices++;
	}

	@Desugar
	public record DrawState(VertexFormat format, int vertexCount, int mode) {
	}
}
