package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

final class AlexsMobsMeshSupport {
    private static final String MULTIPART_CLASS = "com.github.alexthe666.alexsmobs.entity.IHurtableMultipart";

    private static Class<?> multipart;

    private AlexsMobsMeshSupport() {
    }

    static boolean isMultipartSegment(Entity entity) {
        if (multipart == null) {
            try {
                multipart = Class.forName(MULTIPART_CLASS, false, AlexsMobsMeshSupport.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                return false;
            }
        }
        return multipart.isInstance(entity);
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, EntityRenderer renderer) {
        return false;
    }
}
