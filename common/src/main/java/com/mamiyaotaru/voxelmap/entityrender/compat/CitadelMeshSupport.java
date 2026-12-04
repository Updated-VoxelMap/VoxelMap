package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.entityrender.ModelPartAccess;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import org.jetbrains.annotations.Nullable;

final class CitadelMeshSupport {
    private static final String[] HEAD_BOX_NAMES = {"head", "neck", "beak"};
    private static final String ADVANCED_ENTITY_MODEL_CLASS = "com.github.alexthe666.citadel.client.model.AdvancedEntityModel";
    private static final String ADVANCED_MODEL_BOX_CLASS = "com.github.alexthe666.citadel.client.model.AdvancedModelBox";

    private static final int LIGHT = 15 << 4 | 15 << 20;
    private static final int OVERLAY = 10 << 16;

    private static Class<?> advancedEntityModel;
    private static Method resetToDefaultPose;
    private static Method getAllParts;
    private static Field boxName;

    private CitadelMeshSupport() {
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Render renderer) throws ReflectiveOperationException {
        if (advancedEntityModel == null) {
            ClassLoader loader = CitadelMeshSupport.class.getClassLoader();
            advancedEntityModel = Class.forName(ADVANCED_ENTITY_MODEL_CLASS, false, loader);
            resetToDefaultPose = advancedEntityModel.getMethod("resetToDefaultPose");
            getAllParts = advancedEntityModel.getMethod("getAllParts");
            boxName = Class.forName(ADVANCED_MODEL_BOX_CLASS, false, loader).getField("boxName");
        }
        if (!(renderer instanceof RendererLivingEntity livingRenderer) || !advancedEntityModel.isInstance(Legacy.mainModel(livingRenderer))) {
            return false;
        }

        ModelBase model = Legacy.mainModel(livingRenderer);
        resetToDefaultPose.invoke(model);
        ModelRenderer headBox = findHeadBox(model);
        BiConsumer<PoseStack, VertexConsumer> render = headBox != null
                ? (pose, consumer) -> ModelPartAccess.render(headBox, pose, consumer, LIGHT, OVERLAY)
                : (pose, consumer) -> ModelPartAccess.rootParts(model).forEach(part -> ModelPartAccess.render(part, pose, consumer, LIGHT, OVERLAY));

        return IconBounds.renderScaled(matrix, buffer, render);
    }

    @Nullable
    private static ModelRenderer findHeadBox(ModelBase model) throws ReflectiveOperationException {
        Iterable<?> parts = (Iterable<?>) getAllParts.invoke(model);
        for (String name : HEAD_BOX_NAMES) {
            for (Object part : parts) {
                if (name.equalsIgnoreCase((String) boxName.get(part))) {
                    return (ModelRenderer) part;
                }
            }
        }
        return null;
    }
}
