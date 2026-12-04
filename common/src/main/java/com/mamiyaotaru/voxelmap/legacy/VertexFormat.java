package com.mamiyaotaru.voxelmap.legacy;

import com.google.common.collect.ImmutableList;
import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;

public class VertexFormat {
	private final ImmutableList<VertexFormatElement> elements;
	private final Map<VertexFormatElement, Integer> offsets = new IdentityHashMap<>();
	private final int vertexSize;

	public VertexFormat(ImmutableList<VertexFormatElement> elements) {
		this.elements = elements;
		int offset = 0;
		for (VertexFormatElement element : elements) {
			this.offsets.put(element, offset);
			offset += element.getByteSize();
		}
		this.vertexSize = offset;
	}

	public ImmutableList<VertexFormatElement> getElements() {
		return this.elements;
	}

	public int getVertexSize() {
		return this.vertexSize;
	}

	public int getIntegerSize() {
		return this.vertexSize / 4;
	}

	public int offsetOf(VertexFormatElement element) {
		Integer offset = this.offsets.get(element);
		return offset == null ? -1 : offset;
	}

	public void setupBufferState(long pointer) {
		for (VertexFormatElement element : this.elements) {
			element.setupBufferState(this.vertexSize, pointer + this.offsetOf(element), null);
		}
	}

	public void setupBufferState(ByteBuffer buffer) {
		int position = buffer.position();
		for (VertexFormatElement element : this.elements) {
			buffer.position(position + this.offsetOf(element));
			element.setupBufferState(this.vertexSize, 0L, buffer.slice());
		}
		buffer.position(position);
	}

	public void clearBufferState() {
		for (VertexFormatElement element : this.elements) {
			element.clearBufferState();
		}
	}

	@Override
	public String toString() {
		return "format: " + this.elements.size() + " elements: " + this.elements;
	}
}
