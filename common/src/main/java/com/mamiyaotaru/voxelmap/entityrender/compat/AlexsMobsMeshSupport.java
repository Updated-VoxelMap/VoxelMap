package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.github.alexthe666.alexsmobs.entity.IHurtableMultipart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

final class AlexsMobsMeshSupport {
    private AlexsMobsMeshSupport() {
    }

    static boolean isMultipartSegment(Entity entity) {
        return entity instanceof IHurtableMultipart;
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, EntityRenderer renderer) {
        return false;
    }
}
