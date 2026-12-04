package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.github.alexthe666.alexsmobs.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.alexsmobs.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.alexsmobs.citadel.client.model.basic.BasicEntityModel;
import com.github.alexthe666.alexsmobs.entity.IHurtableMultipart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

final class AlexsMobsMeshSupport {
    private static final String[] HEAD_BOX_NAMES = {"head", "neck", "beak"};

    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    private AlexsMobsMeshSupport() {
    }

    static boolean isMultipartSegment(Entity entity) {
        return entity instanceof IHurtableMultipart;
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, EntityRenderer renderer) {
        if (!(renderer instanceof LivingEntityRenderer livingRenderer) || !(livingRenderer.getModel() instanceof BasicEntityModel<?> model)) {
            return false;
        }

        AdvancedModelBox head = null;
        if (model instanceof AdvancedEntityModel<?> advancedModel) {
            advancedModel.resetToDefaultPose();
            head = findHeadBox(advancedModel);
        }
        AdvancedModelBox headBox = head;
        BiConsumer<PoseStack, VertexConsumer> render = headBox != null
                ? (pose, consumer) -> headBox.render(pose, consumer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F)
                : (pose, consumer) -> ((EntityModel<?>) model).renderToBuffer(pose, consumer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        return IconBounds.renderScaled(matrix, buffer, render);
    }

    @Nullable
    private static AdvancedModelBox findHeadBox(AdvancedEntityModel<?> model) {
        for (String name : HEAD_BOX_NAMES) {
            for (AdvancedModelBox part : model.getAllParts()) {
                if (name.equalsIgnoreCase(part.boxName)) {
                    return part;
                }
            }
        }
        return null;
    }
}
