package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Touches GeckoLib types directly, so it must only be loaded once GeckoLib is known to be present.
 * Go through {@link GeckolibCompat}, never through this class.
 */
final class GeckolibMeshSupport {
    /**
     * Bone names to try, in order, when looking for something head-shaped. GeckoLib bone names are
     * chosen by the model author, so this is a convention rather than a guarantee; models that use
     * none of these fall back to rendering the whole entity.
     */
    private static final String[] HEAD_BONE_NAMES = {"head", "Head", "head_parts", "neck", "neck1"};

    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;
    private static final int COLOR = 0xFFFFFFFF;

    private GeckolibMeshSupport() {
    }

    @SuppressWarnings("rawtypes")
    static boolean isGeoRenderer(EntityRenderer renderer) {
        return renderer instanceof GeoRenderer;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, EntityRenderer renderer) {
        if (!(entity instanceof GeoAnimatable animatable)) {
            return false;
        }

        GeoRenderer geoRenderer = (GeoRenderer) renderer;
        GeoModel geoModel = geoRenderer.getGeoModel();
        BakedGeoModel model = geoModel.getBakedModel(geoModel.getModelResource(animatable));
        if (model == null) {
            return false;
        }

        List<BonePose> savedPoses = new ArrayList<>();
        for (GeoBone bone : model.topLevelBones()) {
            applyBindPose(bone, savedPoses);
        }

        matrix.pushPose();
        try {
            // GeckoLib geometry is drawn upside down without this. Normally GeoRenderer#preRender
            // and the entity renderer get there first, but they also apply the entity's yaw, pitch
            // and death angle, which an icon must not have - so apply just the flip by hand.
            matrix.mulPose(Axis.ZP.rotationDegrees(180.0F));

            // The bones are reset to their bind pose above. That matches what the vanilla path does,
            // which zeroes out the head part's rotations before drawing it.
            GeoBone head = findHeadBone(model);
            if (head != null) {
                List<GeoBone> parents = new ArrayList<>();
                for (GeoBone parent = head.getParent(); parent != null; parent = parent.getParent()) {
                    parents.addFirst(parent);
                }
                for (GeoBone parent : parents) {
                    RenderUtil.prepMatrixForBone(matrix, parent);
                }
                renderBone(geoRenderer, matrix, buffer, head);
            } else {
                for (GeoBone bone : model.topLevelBones()) {
                    renderBone(geoRenderer, matrix, buffer, bone);
                }
            }
        } finally {
            matrix.popPose();
            for (BonePose pose : savedPoses) {
                pose.restore();
            }
        }

        return true;
    }

    @SuppressWarnings("rawtypes")
    private static void renderBone(GeoRenderer geoRenderer, PoseStack matrix, VertexConsumer buffer, GeoBone bone) {
        matrix.pushPose();
        RenderUtil.prepMatrixForBone(matrix, bone);
        geoRenderer.renderCubesOfBone(matrix, bone, buffer, LIGHT, OVERLAY, COLOR);
        if (!bone.isHidingChildren()) {
            for (GeoBone child : bone.getChildBones()) {
                renderBone(geoRenderer, matrix, buffer, child);
            }
        }
        matrix.popPose();
    }

    private static void applyBindPose(GeoBone bone, List<BonePose> savedPoses) {
        savedPoses.add(new BonePose(bone));
        BoneSnapshot initial = bone.getInitialSnapshot();
        if (initial != null) {
            bone.updateRotation(initial.getRotX(), initial.getRotY(), initial.getRotZ());
            bone.updatePosition(initial.getOffsetX(), initial.getOffsetY(), initial.getOffsetZ());
            bone.updateScale(initial.getScaleX(), initial.getScaleY(), initial.getScaleZ());
        }
        for (GeoBone child : bone.getChildBones()) {
            applyBindPose(child, savedPoses);
        }
    }

    @Nullable
    private static GeoBone findHeadBone(BakedGeoModel model) {
        for (String name : HEAD_BONE_NAMES) {
            GeoBone bone = model.getBone(name).orElse(null);
            if (bone != null) {
                return bone;
            }
        }
        return null;
    }

    private static final class BonePose {
        private final GeoBone bone;
        private final float rotX;
        private final float rotY;
        private final float rotZ;
        private final float posX;
        private final float posY;
        private final float posZ;
        private final float scaleX;
        private final float scaleY;
        private final float scaleZ;

        private BonePose(GeoBone bone) {
            this.bone = bone;
            this.rotX = bone.getRotX();
            this.rotY = bone.getRotY();
            this.rotZ = bone.getRotZ();
            this.posX = bone.getPosX();
            this.posY = bone.getPosY();
            this.posZ = bone.getPosZ();
            this.scaleX = bone.getScaleX();
            this.scaleY = bone.getScaleY();
            this.scaleZ = bone.getScaleZ();
        }

        private void restore() {
            bone.updateRotation(rotX, rotY, rotZ);
            bone.updatePosition(posX, posY, posZ);
            bone.updateScale(scaleX, scaleY, scaleZ);
        }
    }
}
