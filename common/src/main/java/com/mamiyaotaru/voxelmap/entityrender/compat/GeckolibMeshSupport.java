package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mamiyaotaru.voxelmap.legacy.Matrix3f;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.Vector3f;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.vecmath.Tuple3f;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.Vec3i;
import org.jetbrains.annotations.Nullable;

final class GeckolibMeshSupport {
    private static final String[] HEAD_BONE_NAMES = {"head", "Head", "head_parts", "neck", "neck1"};
    private static final String ANIMATABLE_CLASS = "software.bernie.geckolib3.core.IAnimatable";
    private static final String MODEL_PROVIDER_CLASS = "software.bernie.geckolib3.model.provider.GeoModelProvider";

    private static final int LIGHT = 15 << 4 | 15 << 20;
    private static final int OVERLAY = 10 << 16;

    private static Class<?> animatable;
    private static Class<?> modelProvider;

    private GeckolibMeshSupport() {
    }

    @SuppressWarnings("rawtypes")
    static boolean isGeoRenderer(Render renderer) {
        return GeckolibCompat.GEO_RENDERER.isInstance(renderer);
    }

    @SuppressWarnings("rawtypes")
    static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, Render renderer) throws ReflectiveOperationException {
        if (animatable == null) {
            animatable = Class.forName(ANIMATABLE_CLASS, false, GeckolibMeshSupport.class.getClassLoader());
            modelProvider = Class.forName(MODEL_PROVIDER_CLASS, false, GeckolibMeshSupport.class.getClassLoader());
        }
        if (!animatable.isInstance(entity)) {
            return false;
        }

        Object geoModel = GeckolibCompat.GEO_RENDERER.getMethod("getGeoModelProvider").invoke(renderer);
        Object location = modelProvider.getMethod("getModelLocation", Object.class).invoke(geoModel, entity);
        Object model = modelProvider.getMethod("getModel", ResourceLocation.class).invoke(geoModel, location);
        if (model == null) {
            return false;
        }

        List<BonePose> savedPoses = new ArrayList<>();
        for (Object bone : bones(model, "topLevelBones")) {
            applyBindPose(bone, savedPoses);
        }

        matrix.pushPose();
        try {
            matrix.mulPose(Vector3f.ZP.rotationDegrees(180.0F));

            Object head = findHeadBone(model);
            if (head != null) {
                List<Object> parents = new ArrayList<>();
                for (Object parent = get(head, "parent"); parent != null; parent = get(parent, "parent")) {
                    parents.add(0, parent);
                }
                for (Object parent : parents) {
                    prepMatrixForBone(matrix, parent);
                }
                renderBone(matrix, buffer, head);
            } else {
                for (Object bone : bones(model, "topLevelBones")) {
                    renderBone(matrix, buffer, bone);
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

    private static void renderBone(PoseStack matrix, VertexConsumer buffer, Object bone) throws ReflectiveOperationException {
        matrix.pushPose();
        prepMatrixForBone(matrix, bone);
        if (!(Boolean) call(bone, "isHidden")) {
            for (Object cube : (List<?>) get(bone, "childCubes")) {
                matrix.pushPose();
                renderCube(matrix, buffer, cube);
                matrix.popPose();
            }
        }
        if (!(Boolean) call(bone, "childBonesAreHiddenToo")) {
            for (Object child : bones(bone, "childBones")) {
                renderBone(matrix, buffer, child);
            }
        }
        matrix.popPose();
    }

    private static void renderCube(PoseStack matrix, VertexConsumer buffer, Object cube) throws ReflectiveOperationException {
        Tuple3f pivot = (Tuple3f) get(cube, "pivot");
        Tuple3f rotation = (Tuple3f) get(cube, "rotation");
        matrix.translate(pivot.x / 16.0F, pivot.y / 16.0F, pivot.z / 16.0F);
        matrix.mulPose(Vector3f.ZP.rotation(rotation.z));
        matrix.mulPose(Vector3f.YP.rotation(rotation.y));
        matrix.mulPose(Vector3f.XP.rotation(rotation.x));
        matrix.translate(-pivot.x / 16.0F, -pivot.y / 16.0F, -pivot.z / 16.0F);

        Matrix4f pose = matrix.last().pose();
        Matrix3f normalMatrix = matrix.last().normal();
        for (Object quad : (Object[]) get(cube, "quads")) {
            if (quad == null) {
                continue;
            }
            Vec3i normal = (Vec3i) get(quad, "normal");
            for (Object vertex : (Object[]) get(quad, "vertices")) {
                Tuple3f position = (Tuple3f) get(vertex, "position");
                buffer.vertex(pose, position.x, position.y, position.z)
                        .color(1.0F, 1.0F, 1.0F, 1.0F)
                        .uv((Float) get(vertex, "textureU"), (Float) get(vertex, "textureV"))
                        .overlayCoords(OVERLAY)
                        .uv2(LIGHT)
                        .normal(normalMatrix, normal.getX(), normal.getY(), normal.getZ())
                        .endVertex();
            }
        }
    }

    private static void prepMatrixForBone(PoseStack matrix, Object bone) throws ReflectiveOperationException {
        matrix.translate(-floatCall(bone, "getPositionX") / 16.0F, floatCall(bone, "getPositionY") / 16.0F, floatCall(bone, "getPositionZ") / 16.0F);
        float pivotX = (Float) get(bone, "rotationPointX") / 16.0F;
        float pivotY = (Float) get(bone, "rotationPointY") / 16.0F;
        float pivotZ = (Float) get(bone, "rotationPointZ") / 16.0F;
        matrix.translate(pivotX, pivotY, pivotZ);
        float rotZ = floatCall(bone, "getRotationZ");
        float rotY = floatCall(bone, "getRotationY");
        float rotX = floatCall(bone, "getRotationX");
        if (rotZ != 0.0F) {
            matrix.mulPose(Vector3f.ZP.rotation(rotZ));
        }
        if (rotY != 0.0F) {
            matrix.mulPose(Vector3f.YP.rotation(rotY));
        }
        if (rotX != 0.0F) {
            matrix.mulPose(Vector3f.XP.rotation(rotX));
        }
        matrix.scale(floatCall(bone, "getScaleX"), floatCall(bone, "getScaleY"), floatCall(bone, "getScaleZ"));
        matrix.translate(-pivotX, -pivotY, -pivotZ);
    }

    private static void applyBindPose(Object bone, List<BonePose> savedPoses) throws ReflectiveOperationException {
        savedPoses.add(new BonePose(bone));
        Object initial = call(bone, "getInitialSnapshot");
        if (initial != null) {
            set(bone, "setRotationX", (Float) get(initial, "rotationValueX"));
            set(bone, "setRotationY", (Float) get(initial, "rotationValueY"));
            set(bone, "setRotationZ", (Float) get(initial, "rotationValueZ"));
            set(bone, "setPositionX", (Float) get(initial, "positionOffsetX"));
            set(bone, "setPositionY", (Float) get(initial, "positionOffsetY"));
            set(bone, "setPositionZ", (Float) get(initial, "positionOffsetZ"));
            set(bone, "setScaleX", (Float) get(initial, "scaleValueX"));
            set(bone, "setScaleY", (Float) get(initial, "scaleValueY"));
            set(bone, "setScaleZ", (Float) get(initial, "scaleValueZ"));
        }
        for (Object child : bones(bone, "childBones")) {
            applyBindPose(child, savedPoses);
        }
    }

    @Nullable
    private static Object findHeadBone(Object model) throws ReflectiveOperationException {
        for (String name : HEAD_BONE_NAMES) {
            Optional<?> bone = (Optional<?>) model.getClass().getMethod("getBone", String.class).invoke(model, name);
            if (bone.isPresent()) {
                return bone.get();
            }
        }
        return null;
    }

    private static List<?> bones(Object owner, String field) throws ReflectiveOperationException {
        return (List<?>) get(owner, field);
    }

    private static Object get(Object owner, String field) throws ReflectiveOperationException {
        return owner.getClass().getField(field).get(owner);
    }

    private static Object call(Object owner, String method) throws ReflectiveOperationException {
        return owner.getClass().getMethod(method).invoke(owner);
    }

    private static float floatCall(Object owner, String method) throws ReflectiveOperationException {
        return (Float) call(owner, method);
    }

    private static void set(Object owner, String method, float value) throws ReflectiveOperationException {
        owner.getClass().getMethod(method, float.class).invoke(owner, value);
    }

    private static final class BonePose {
        private static final String[] PROPERTIES = {"RotationX", "RotationY", "RotationZ", "PositionX", "PositionY", "PositionZ", "ScaleX", "ScaleY", "ScaleZ"};

        private final Object bone;
        private final float[] values = new float[PROPERTIES.length];

        private BonePose(Object bone) throws ReflectiveOperationException {
            this.bone = bone;
            for (int i = 0; i < PROPERTIES.length; i++) {
                values[i] = floatCall(bone, "get" + PROPERTIES[i]);
            }
        }

        private void restore() {
            try {
                for (int i = 0; i < PROPERTIES.length; i++) {
                    set(bone, "set" + PROPERTIES[i], values[i]);
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
    }
}
