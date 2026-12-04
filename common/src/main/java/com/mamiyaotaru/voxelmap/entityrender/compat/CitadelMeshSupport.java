package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.Nullable;

final class CitadelMeshSupport {
    private static final String[] HEAD_BOX_NAMES = {"head", "neck", "beak"};
    private static final String ADVANCED_ENTITY_MODEL_CLASS = "com.github.alexthe666.citadel.client.model.AdvancedEntityModel";
    private static final String ADVANCED_MODEL_BOX_CLASS = "com.github.alexthe666.citadel.client.model.AdvancedModelBox";

    private static final int LIGHT = LightTexture.pack(15, 15);
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    private static Class<?> advancedEntityModel;
    private static Method resetToDefaultPose;
    private static Method getAllParts;
    private static Field boxName;

    private CitadelMeshSupport() {
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, EntityRenderer renderer) throws ReflectiveOperationException {
        if (advancedEntityModel == null) {
            ClassLoader loader = CitadelMeshSupport.class.getClassLoader();
            advancedEntityModel = Class.forName(ADVANCED_ENTITY_MODEL_CLASS, false, loader);
            resetToDefaultPose = advancedEntityModel.getMethod("resetToDefaultPose");
            getAllParts = advancedEntityModel.getMethod("getAllParts");
            boxName = Class.forName(ADVANCED_MODEL_BOX_CLASS, false, loader).getField("boxName");
        }
        if (!(renderer instanceof LivingEntityRenderer livingRenderer) || !advancedEntityModel.isInstance(livingRenderer.getModel())) {
            return false;
        }

        EntityModel<?> model = livingRenderer.getModel();
        resetToDefaultPose.invoke(model);
        ModelPart headBox = findHeadBox(model);
        BiConsumer<PoseStack, VertexConsumer> render = headBox != null
                ? (pose, consumer) -> headBox.render(pose, consumer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F)
                : (pose, consumer) -> model.renderToBuffer(pose, consumer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        return IconBounds.renderScaled(matrix, buffer, render);
    }

    @Nullable
    private static ModelPart findHeadBox(EntityModel<?> model) throws ReflectiveOperationException {
        Iterable<?> parts = (Iterable<?>) getAllParts.invoke(model);
        for (String name : HEAD_BOX_NAMES) {
            for (Object part : parts) {
                if (name.equalsIgnoreCase((String) boxName.get(part))) {
                    return (ModelPart) part;
                }
            }
        }
        return null;
    }
}
