package com.mamiyaotaru.voxelmap.rendering;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mamiyaotaru.voxelmap.legacy.Vector4f;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

class JomlMathTest {
    @Test
    void matrixConversionKeepsTransform() {
        Matrix4f matrix = new Matrix4f().translate(3.0F, -2.0F, 5.0F).rotateZ(0.7F).scale(2.0F);
        Vector4f mojang = new Vector4f(1.0F, 2.0F, 3.0F, 1.0F);
        mojang.transform(JomlMath.toMojang(matrix));
        org.joml.Vector4f joml = matrix.transform(new org.joml.Vector4f(1.0F, 2.0F, 3.0F, 1.0F));
        assertEquals(joml.x, mojang.x(), 1.0E-5F);
        assertEquals(joml.y, mojang.y(), 1.0E-5F);
        assertEquals(joml.z, mojang.z(), 1.0E-5F);
        assertEquals(matrix, JomlMath.fromMojang(JomlMath.toMojang(matrix)));
    }
}
