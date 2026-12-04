package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.math.Quaternion;
import java.nio.FloatBuffer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class JomlMath {

    private JomlMath() {
    }

    public static com.mojang.math.Matrix4f toMojang(Matrix4f matrix) {
        com.mojang.math.Matrix4f result = new com.mojang.math.Matrix4f();
        result.load(FloatBuffer.wrap(matrix.get(new float[16])));
        return result;
    }

    public static Matrix4f fromMojang(com.mojang.math.Matrix4f matrix) {
        float[] values = new float[16];
        matrix.store(FloatBuffer.wrap(values));
        return new Matrix4f().set(values);
    }

    public static com.mojang.math.Matrix3f toMojang(Matrix3f matrix) {
        com.mojang.math.Matrix3f result = new com.mojang.math.Matrix3f();
        result.load(FloatBuffer.wrap(matrix.get(new float[9])));
        return result;
    }

    public static Matrix3f fromMojang(com.mojang.math.Matrix3f matrix) {
        float[] values = new float[9];
        matrix.store(FloatBuffer.wrap(values));
        return new Matrix3f().set(values);
    }

    public static Quaternion toMojang(Quaternionf rotation) {
        return new Quaternion(rotation.x, rotation.y, rotation.z, rotation.w);
    }

    public static com.mojang.math.Vector3f toMojang(Vector3f vector) {
        return new com.mojang.math.Vector3f(vector.x, vector.y, vector.z);
    }

    public static Vector3f fromMojang(com.mojang.math.Vector3f vector) {
        return new Vector3f(vector.x(), vector.y(), vector.z());
    }
}
