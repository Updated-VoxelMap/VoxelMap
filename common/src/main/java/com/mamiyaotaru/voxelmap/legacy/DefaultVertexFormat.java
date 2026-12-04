package com.mamiyaotaru.voxelmap.legacy;

import com.google.common.collect.ImmutableList;
import org.lwjgl.opengl.GL11;

public final class DefaultVertexFormat {
	public static final VertexFormatElement ELEMENT_POSITION = new VertexFormatElement(0, GL11.GL_FLOAT, VertexFormatElement.Usage.POSITION, 3, 12);
	public static final VertexFormatElement ELEMENT_COLOR = new VertexFormatElement(0, GL11.GL_UNSIGNED_BYTE, VertexFormatElement.Usage.COLOR, 4, 4);
	public static final VertexFormatElement ELEMENT_UV0 = new VertexFormatElement(0, GL11.GL_FLOAT, VertexFormatElement.Usage.UV, 2, 8);
	public static final VertexFormatElement ELEMENT_UV1 = new VertexFormatElement(1, GL11.GL_SHORT, VertexFormatElement.Usage.UV, 2, 4);
	public static final VertexFormatElement ELEMENT_UV2 = new VertexFormatElement(2, GL11.GL_SHORT, VertexFormatElement.Usage.UV, 2, 4);
	public static final VertexFormatElement ELEMENT_NORMAL = new VertexFormatElement(0, GL11.GL_BYTE, VertexFormatElement.Usage.NORMAL, 3, 3);
	public static final VertexFormatElement ELEMENT_PADDING = new VertexFormatElement(0, GL11.GL_BYTE, VertexFormatElement.Usage.PADDING, 1, 1);
	public static final VertexFormat BLOCK = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR, ELEMENT_UV0, ELEMENT_UV2, ELEMENT_NORMAL, ELEMENT_PADDING));
	public static final VertexFormat NEW_ENTITY = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR, ELEMENT_UV0, ELEMENT_UV1, ELEMENT_UV2, ELEMENT_NORMAL, ELEMENT_PADDING));
	public static final VertexFormat PARTICLE = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_UV0, ELEMENT_COLOR, ELEMENT_UV2));
	public static final VertexFormat POSITION = new VertexFormat(ImmutableList.of(ELEMENT_POSITION));
	public static final VertexFormat POSITION_COLOR = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR));
	public static final VertexFormat POSITION_COLOR_LIGHTMAP = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR, ELEMENT_UV2));
	public static final VertexFormat POSITION_TEX = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_UV0));
	public static final VertexFormat POSITION_COLOR_TEX = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR, ELEMENT_UV0));
	public static final VertexFormat POSITION_TEX_COLOR = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_UV0, ELEMENT_COLOR));
	public static final VertexFormat POSITION_COLOR_TEX_LIGHTMAP = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_COLOR, ELEMENT_UV0, ELEMENT_UV2));
	public static final VertexFormat POSITION_TEX_LIGHTMAP_COLOR = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_UV0, ELEMENT_UV2, ELEMENT_COLOR));
	public static final VertexFormat POSITION_TEX_COLOR_NORMAL = new VertexFormat(ImmutableList.of(ELEMENT_POSITION, ELEMENT_UV0, ELEMENT_COLOR, ELEMENT_NORMAL, ELEMENT_PADDING));

	private DefaultVertexFormat() {
	}
}
