package com.mamiyaotaru.voxelmap.legacy;

import java.util.ArrayDeque;
import java.util.Deque;

public class PoseStack {
	private final Deque<PoseStack.Pose> poseStack = new ArrayDeque<>();

	public PoseStack() {
		Matrix4f matrix4f = new Matrix4f();
		matrix4f.setIdentity();
		Matrix3f matrix3f = new Matrix3f();
		matrix3f.setIdentity();
		this.poseStack.add(new PoseStack.Pose(matrix4f, matrix3f));
	}

	public void translate(double d, double e, double f) {
		PoseStack.Pose pose = this.poseStack.getLast();
		pose.pose.multiply(Matrix4f.createTranslateMatrix((float) d, (float) e, (float) f));
	}

	public void scale(float f, float g, float h) {
		PoseStack.Pose pose = this.poseStack.getLast();
		pose.pose.multiply(Matrix4f.createScaleMatrix(f, g, h));
		if (f == g && g == h) {
			if (f > 0.0F) {
				return;
			}

			pose.normal.mul(-1.0F);
		}

		float i = 1.0F / f;
		float j = 1.0F / g;
		float k = 1.0F / h;
		float l = fastInvCubeRoot(i * j * k);
		pose.normal.mul(Matrix3f.createScaleMatrix(l * i, l * j, l * k));
	}

	public void mulPose(Quaternion quaternion) {
		PoseStack.Pose pose = this.poseStack.getLast();
		pose.pose.multiply(quaternion);
		pose.normal.mul(quaternion);
	}

	public void pushPose() {
		PoseStack.Pose pose = this.poseStack.getLast();
		this.poseStack.addLast(new PoseStack.Pose(pose.pose.copy(), pose.normal.copy()));
	}

	public void popPose() {
		this.poseStack.removeLast();
	}

	public PoseStack.Pose last() {
		return this.poseStack.getLast();
	}

	public boolean clear() {
		return this.poseStack.size() == 1;
	}

	public void pushGl() {
		RenderSystem.pushMatrix();
		RenderSystem.multMatrix(last().pose());
	}

	public static void popGl() {
		RenderSystem.popMatrix();
	}

	private static float fastInvCubeRoot(float f) {
		int i = Float.floatToIntBits(f);
		i = 1419967116 - i / 3;
		float g = Float.intBitsToFloat(i);
		g = 0.6666667F * g + 1.0F / (3.0F * g * g * f);
		return 0.6666667F * g + 1.0F / (3.0F * g * g * f);
	}

	public static final class Pose {
		private final Matrix4f pose;
		private final Matrix3f normal;

		private Pose(Matrix4f matrix4f, Matrix3f matrix3f) {
			this.pose = matrix4f;
			this.normal = matrix3f;
		}

		public Matrix4f pose() {
			return this.pose;
		}

		public Matrix3f normal() {
			return this.normal;
		}
	}
}
