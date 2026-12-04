package com.mamiyaotaru.voxelmap.legacy;

import java.nio.ByteBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

public class VertexFormatElement {
	private final Usage usage;
	private final int index;
	private final int count;
	private final int type;
	private final int byteSize;

	public VertexFormatElement(int index, int type, Usage usage, int count, int byteSize) {
		this.index = index;
		this.type = type;
		this.usage = usage;
		this.count = count;
		this.byteSize = byteSize;
	}

	public Usage getUsage() {
		return this.usage;
	}

	public int getIndex() {
		return this.index;
	}

	public int getCount() {
		return this.count;
	}

	public int getType() {
		return this.type;
	}

	public int getByteSize() {
		return this.byteSize;
	}

	public boolean isPosition() {
		return this.usage == Usage.POSITION;
	}

	void setupBufferState(int stride, long offset, ByteBuffer buffer) {
		switch (this.usage) {
			case POSITION -> {
				if (buffer != null) {
					GL11.glVertexPointer(this.count, this.type, stride, buffer);
				} else {
					GL11.glVertexPointer(this.count, this.type, stride, offset);
				}
				GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
			}
			case COLOR -> {
				if (buffer != null) {
					GL11.glColorPointer(this.count, this.type, stride, buffer);
				} else {
					GL11.glColorPointer(this.count, this.type, stride, offset);
				}
				GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
			}
			case NORMAL -> {
				if (buffer != null) {
					GL11.glNormalPointer(this.type, stride, buffer);
				} else {
					GL11.glNormalPointer(this.type, stride, offset);
				}
				GL11.glEnableClientState(GL11.GL_NORMAL_ARRAY);
			}
			case UV -> {
				int unit = textureUnit();
				if (unit < 0) {
					return;
				}
				OpenGlHelper.setClientActiveTexture(unit);
				if (buffer != null) {
					GL11.glTexCoordPointer(this.count, this.type, stride, buffer);
				} else {
					GL11.glTexCoordPointer(this.count, this.type, stride, offset);
				}
				GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			}
			default -> {
			}
		}
	}

	void clearBufferState() {
		switch (this.usage) {
			case POSITION -> GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
			case COLOR -> {
				GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
				com.mamiyaotaru.voxelmap.legacy.GlStateManager.resetColor();
			}
			case NORMAL -> GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
			case UV -> {
				int unit = textureUnit();
				if (unit < 0) {
					return;
				}
				OpenGlHelper.setClientActiveTexture(unit);
				GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			}
			default -> {
			}
		}
	}

	private int textureUnit() {
		return switch (this.index) {
			case 0 -> OpenGlHelper.defaultTexUnit;
			case 2 -> OpenGlHelper.lightmapTexUnit;
			default -> -1;
		};
	}

	@Override
	public String toString() {
		return this.count + "," + this.usage + "," + this.index;
	}

	public enum Usage {
		POSITION,
		NORMAL,
		COLOR,
		UV,
		PADDING
	}
}
