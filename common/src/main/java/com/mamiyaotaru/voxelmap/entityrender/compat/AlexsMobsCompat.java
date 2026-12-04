package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

public final class AlexsMobsCompat {
    private static final String BASIC_ENTITY_MODEL_CLASS = "com.github.alexthe666.alexsmobs.citadel.client.model.basic.BasicEntityModel";

    private static final String CITADEL_BASIC_ENTITY_MODEL_CLASS = "com.github.alexthe666.citadel.client.model.AdvancedEntityModel";
    private static final String MULTIPART_CLASS = "com.github.alexthe666.alexsmobs.entity.IHurtableMultipart";

    private static final boolean AVAILABLE = isClassPresent(BASIC_ENTITY_MODEL_CLASS);
    private static final boolean CITADEL_AVAILABLE = isClassPresent(CITADEL_BASIC_ENTITY_MODEL_CLASS);
    private static final boolean MULTIPART_AVAILABLE = isClassPresent(MULTIPART_CLASS);

    private AlexsMobsCompat() {
    }

    public static boolean isMultipartSegment(Entity entity) {
        if (!MULTIPART_AVAILABLE) {
            return false;
        }
        try {
            return AlexsMobsMeshSupport.isMultipartSegment(entity);
        } catch (LinkageError e) {
            return false;
        }
    }

    @SuppressWarnings("rawtypes")
    public static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, EntityRenderer renderer) {
        if (!AVAILABLE && !CITADEL_AVAILABLE) {
            return false;
        }
        try {
            return AVAILABLE && AlexsMobsMeshSupport.buildEntityMeshes(matrix, buffer, renderer)
                    || CITADEL_AVAILABLE && CitadelMeshSupport.buildEntityMeshes(matrix, buffer, renderer);
        } catch (RuntimeException | LinkageError | ReflectiveOperationException e) {
            VoxelConstants.getLogger().warn("Failed to build Alex's Mobs mesh for radar icon", e);
            return false;
        }
    }

    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className, false, AlexsMobsCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
