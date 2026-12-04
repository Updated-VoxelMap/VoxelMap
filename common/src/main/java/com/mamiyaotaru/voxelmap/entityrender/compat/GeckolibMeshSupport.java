package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mamiyaotaru.voxelmap.rendering.Axis;
import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.snapshot.BoneSnapshot;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.geckolib3.model.provider.GeoModelProvider;
import software.bernie.geckolib3.util.RenderUtils;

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

    private static final int LIGHT = LightTexture.pack(15, 15);
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    private static Method getGeoModelProvider;
    private static Method renderCubesOfBone;

    private GeckolibMeshSupport() {
    }

    @SuppressWarnings("rawtypes")
    static boolean isGeoRenderer(EntityRenderer renderer) {
        return GeckolibCompat.GEO_RENDERER.isInstance(renderer);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, EntityRenderer renderer) throws ReflectiveOperationException {
        if (!(entity instanceof IAnimatable animatable)) {
            return false;
        }

        if (getGeoModelProvider == null) {
            getGeoModelProvider = GeckolibCompat.GEO_RENDERER.getMethod("getGeoModelProvider");
            renderCubesOfBone = GeckolibCompat.GEO_RENDERER.getMethod("renderCubesOfBone", GeoBone.class, PoseStack.class, VertexConsumer.class, int.class, int.class, float.class, float.class, float.class, float.class);
        }
        Object geoRenderer = renderer;
        GeoModelProvider geoModel = (GeoModelProvider) getGeoModelProvider.invoke(geoRenderer);
        GeoModel model = geoModel.getModel(geoModel.getModelLocation(animatable));
        if (model == null) {
            return false;
        }

        List<BonePose> savedPoses = new ArrayList<>();
        for (GeoBone bone : model.topLevelBones) {
            applyBindPose(bone, savedPoses);
        }

        matrix.pushPose();
        try {
            // GeckoLib geometry is drawn upside down without this. Normally GeoRenderer#preRender
            // and the entity renderer get there first, but they also apply the entity's yaw, pitch
            // and death angle, which an icon must not have - so apply just the flip by hand.
            matrix.mulPose(JomlMath.toMojang(Axis.ZP.rotationDegrees(180.0F)));

            // The bones are reset to their bind pose above. That matches what the vanilla path does,
            // which zeroes out the head part's rotations before drawing it.
            GeoBone head = findHeadBone(model);
            if (head != null) {
                List<GeoBone> parents = new ArrayList<>();
                for (GeoBone parent = head.getParent(); parent != null; parent = parent.getParent()) {
                    parents.add(0, parent);
                }
                for (GeoBone parent : parents) {
                    prepMatrixForBone(matrix, parent);
                }
                renderBone(geoRenderer, matrix, buffer, head);
            } else {
                for (GeoBone bone : model.topLevelBones) {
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
    private static void renderBone(Object geoRenderer, PoseStack matrix, VertexConsumer buffer, GeoBone bone) throws ReflectiveOperationException {
        matrix.pushPose();
        prepMatrixForBone(matrix, bone);
        renderCubesOfBone.invoke(geoRenderer, bone, matrix, buffer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        if (!bone.childBonesAreHiddenToo()) {
            for (GeoBone child : bone.childBones) {
                renderBone(geoRenderer, matrix, buffer, child);
            }
        }
        matrix.popPose();
    }

    private static void prepMatrixForBone(PoseStack matrix, GeoBone bone) {
        RenderUtils.translate(bone, matrix);
        RenderUtils.moveToPivot(bone, matrix);
        RenderUtils.rotate(bone, matrix);
        RenderUtils.scale(bone, matrix);
        RenderUtils.moveBackFromPivot(bone, matrix);
    }

    private static void applyBindPose(GeoBone bone, List<BonePose> savedPoses) {
        savedPoses.add(new BonePose(bone));
        BoneSnapshot initial = bone.getInitialSnapshot();
        if (initial != null) {
            bone.setRotation(initial.rotationValueX, initial.rotationValueY, initial.rotationValueZ);
            bone.setPosition(initial.positionOffsetX, initial.positionOffsetY, initial.positionOffsetZ);
            bone.setScale(initial.scaleValueX, initial.scaleValueY, initial.scaleValueZ);
        }
        for (GeoBone child : bone.childBones) {
            applyBindPose(child, savedPoses);
        }
    }

    @Nullable
    private static GeoBone findHeadBone(GeoModel model) {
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
            this.rotX = bone.getRotationX();
            this.rotY = bone.getRotationY();
            this.rotZ = bone.getRotationZ();
            this.posX = bone.getPositionX();
            this.posY = bone.getPositionY();
            this.posZ = bone.getPositionZ();
            this.scaleX = bone.getScaleX();
            this.scaleY = bone.getScaleY();
            this.scaleZ = bone.getScaleZ();
        }

        private void restore() {
            bone.setRotation(rotX, rotY, rotZ);
            bone.setPosition(posX, posY, posZ);
            bone.setScale(scaleX, scaleY, scaleZ);
        }
    }
}
