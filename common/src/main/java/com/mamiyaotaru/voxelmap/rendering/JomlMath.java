package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.Quaternion;
import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class JomlMath {

    private JomlMath() {
    }

    public static com.mamiyaotaru.voxelmap.legacy.Matrix4f toMojang(Matrix4f matrix) {
        com.mamiyaotaru.voxelmap.legacy.Matrix4f result = new com.mamiyaotaru.voxelmap.legacy.Matrix4f();
        result.m00 = matrix.m00();
        result.m01 = matrix.m10();
        result.m02 = matrix.m20();
        result.m03 = matrix.m30();
        result.m10 = matrix.m01();
        result.m11 = matrix.m11();
        result.m12 = matrix.m21();
        result.m13 = matrix.m31();
        result.m20 = matrix.m02();
        result.m21 = matrix.m12();
        result.m22 = matrix.m22();
        result.m23 = matrix.m32();
        result.m30 = matrix.m03();
        result.m31 = matrix.m13();
        result.m32 = matrix.m23();
        result.m33 = matrix.m33();
        return result;
    }

    public static Matrix4f fromMojang(com.mamiyaotaru.voxelmap.legacy.Matrix4f matrix) {
        float[] values = new float[16];
        matrix.store(FloatBuffer.wrap(values));
        return new Matrix4f().set(values);
    }

    public static void load(com.mamiyaotaru.voxelmap.legacy.Matrix4f target, com.mamiyaotaru.voxelmap.legacy.Matrix4f source) {
        target.setIdentity();
        target.multiply(source);
    }

    public static Quaternion toMojang(Quaternionf rotation) {
        return new Quaternion(rotation.x, rotation.y, rotation.z, rotation.w);
    }

    public static com.mamiyaotaru.voxelmap.legacy.Vector3f toMojang(Vector3f vector) {
        return new com.mamiyaotaru.voxelmap.legacy.Vector3f(vector.x, vector.y, vector.z);
    }

    public static Vector3f fromMojang(com.mamiyaotaru.voxelmap.legacy.Vector3f vector) {
        return new Vector3f(vector.x(), vector.y(), vector.z());
    }
}
