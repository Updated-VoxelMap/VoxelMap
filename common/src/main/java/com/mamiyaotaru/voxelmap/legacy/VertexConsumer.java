package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.math.Vec3i;

public interface VertexConsumer {
	VertexConsumer vertex(double d, double e, double f);

	VertexConsumer color(int i, int j, int k, int l);

	VertexConsumer uv(float f, float g);

	VertexConsumer overlayCoords(int i, int j);

	VertexConsumer uv2(int i, int j);

	VertexConsumer normal(float f, float g, float h);

	void endVertex();

	default void vertex(float f, float g, float h, float i, float j, float k, float l, float m, float n, int o, int p, float q, float r, float s) {
		this.vertex(f, g, h);
		this.color(i, j, k, l);
		this.uv(m, n);
		this.overlayCoords(o);
		this.uv2(p);
		this.normal(q, r, s);
		this.endVertex();
	}

	default VertexConsumer color(float f, float g, float h, float i) {
		return this.color((int) (f * 255.0F), (int) (g * 255.0F), (int) (h * 255.0F), (int) (i * 255.0F));
	}

	default VertexConsumer color(int argb) {
		return this.color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
	}

	default VertexConsumer uv2(int i) {
		return this.uv2(i & 65535, i >> 16 & 65535);
	}

	default VertexConsumer overlayCoords(int i) {
		return this.overlayCoords(i & 65535, i >> 16 & 65535);
	}

	default void putBulkData(PoseStack.Pose pose, BakedQuad bakedQuad, float f, float g, float h, int i, int j) {
		this.putBulkData(pose, bakedQuad, new float[]{1.0F, 1.0F, 1.0F, 1.0F}, f, g, h, new int[]{i, i, i, i}, j, false);
	}

	default void putBulkData(PoseStack.Pose pose, BakedQuad bakedQuad, float[] fs, float f, float g, float h, int[] is, int i, boolean bl) {
		int[] js = bakedQuad.getVertexData();
		net.minecraft.client.renderer.vertex.VertexFormat format = bakedQuad.getFormat();
		int stride = format.getIntegerSize();
		int colorOffset = format.hasColor() ? format.getColorOffset() / 4 : -1;
		int uvOffset = format.getUvOffsetById(0) / 4;
		Vec3i vec3i = bakedQuad.getFace().getDirectionVec();
		Vector3f vector3f = new Vector3f(vec3i.getX(), vec3i.getY(), vec3i.getZ());
		Matrix4f matrix4f = pose.pose();
		vector3f.transform(pose.normal());
		int k = js.length / stride;

		for (int l = 0; l < k; l++) {
			int base = l * stride;
			float m = Float.intBitsToFloat(js[base]);
			float n = Float.intBitsToFloat(js[base + 1]);
			float o = Float.intBitsToFloat(js[base + 2]);
			float s;
			float t;
			float u;
			if (bl && colorOffset >= 0) {
				int color = js[base + colorOffset];
				s = (color & 255) / 255.0F * fs[l] * f;
				t = (color >> 8 & 255) / 255.0F * fs[l] * g;
				u = (color >> 16 & 255) / 255.0F * fs[l] * h;
			} else {
				s = fs[l] * f;
				t = fs[l] * g;
				u = fs[l] * h;
			}

			int v = is[l];
			float q = Float.intBitsToFloat(js[base + uvOffset]);
			float r = Float.intBitsToFloat(js[base + uvOffset + 1]);
			Vector4f vector4f = new Vector4f(m, n, o, 1.0F);
			vector4f.transform(matrix4f);
			this.vertex(vector4f.x(), vector4f.y(), vector4f.z(), s, t, u, 1.0F, q, r, i, v, vector3f.x(), vector3f.y(), vector3f.z());
		}
	}

	default VertexConsumer vertex(Matrix4f matrix4f, float f, float g, float h) {
		Vector4f vector4f = new Vector4f(f, g, h, 1.0F);
		vector4f.transform(matrix4f);
		return this.vertex(vector4f.x(), vector4f.y(), vector4f.z());
	}

	default VertexConsumer normal(Matrix3f matrix3f, float f, float g, float h) {
		Vector3f vector3f = new Vector3f(f, g, h);
		vector3f.transform(matrix3f);
		return this.normal(vector3f.x(), vector3f.y(), vector3f.z());
	}
}
