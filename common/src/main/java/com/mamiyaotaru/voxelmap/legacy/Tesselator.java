package com.mamiyaotaru.voxelmap.legacy;

public class Tesselator {
	private static final Tesselator INSTANCE = new Tesselator();
	private final BufferBuilder builder;

	public Tesselator(int capacity) {
		this.builder = new BufferBuilder(capacity);
	}

	public Tesselator() {
		this(2097152);
	}

	public static Tesselator getInstance() {
		return INSTANCE;
	}

	public void end() {
		this.builder.end();
		BufferUploader.end(this.builder);
	}

	public BufferBuilder getBuilder() {
		return this.builder;
	}
}
