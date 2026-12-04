package com.mamiyaotaru.voxelmap.entityrender;

import com.mamiyaotaru.voxelmap.legacy.Matrix3f;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.Vector3f;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

public interface ModelPartAccess {
    Field QUAD_LIST = ObfuscationReflectionHelper.findField(ModelBox.class, "field_78254_i");

    static List<ModelRenderer> children(ModelRenderer part) {
        return part.childModels == null ? Collections.emptyList() : part.childModels;
    }

    static Stream<ModelRenderer> allParts(ModelRenderer part) {
        return Stream.concat(Stream.of(part), children(part).stream().flatMap(ModelPartAccess::allParts));
    }

    static List<ModelRenderer> rootParts(ModelBase model) {
        Set<ModelRenderer> children = new HashSet<>();
        for (ModelRenderer part : model.boxList) {
            if (part != null) {
                allParts(part).skip(1).forEach(children::add);
            }
        }
        List<ModelRenderer> parts = new ArrayList<>();
        for (ModelRenderer part : model.boxList) {
            if (part != null && !children.contains(part) && !parts.contains(part)) {
                parts.add(part);
            }
        }
        return parts;
    }

    static void render(ModelRenderer part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay) {
        if (part.isHidden || !part.showModel) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(part.offsetX, part.offsetY, part.offsetZ);
        poseStack.translate(part.rotationPointX / 16.0F, part.rotationPointY / 16.0F, part.rotationPointZ / 16.0F);
        if (part.rotateAngleZ != 0.0F) {
            poseStack.mulPose(Vector3f.ZP.rotation(part.rotateAngleZ));
        }
        if (part.rotateAngleY != 0.0F) {
            poseStack.mulPose(Vector3f.YP.rotation(part.rotateAngleY));
        }
        if (part.rotateAngleX != 0.0F) {
            poseStack.mulPose(Vector3f.XP.rotation(part.rotateAngleX));
        }
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        for (ModelBox box : part.cubeList) {
            TexturedQuad[] quads;
            try {
                quads = (TexturedQuad[]) QUAD_LIST.get(box);
            } catch (IllegalAccessException e) {
                continue;
            }
            if (quads == null) {
                continue;
            }
            for (TexturedQuad quad : quads) {
                if (quad == null || quad.vertexPositions == null || quad.vertexPositions.length < 4) {
                    continue;
                }
                Vec3d edge0 = quad.vertexPositions[1].vector3D.subtractReverse(quad.vertexPositions[0].vector3D);
                Vec3d edge1 = quad.vertexPositions[1].vector3D.subtractReverse(quad.vertexPositions[2].vector3D);
                Vec3d faceNormal = edge1.crossProduct(edge0).normalize();
                for (int i = 0; i < 4; i++) {
                    PositionTextureVertex vertex = quad.vertexPositions[i];
                    buffer.vertex(pose, (float) vertex.vector3D.x / 16.0F, (float) vertex.vector3D.y / 16.0F, (float) vertex.vector3D.z / 16.0F)
                            .color(1.0F, 1.0F, 1.0F, 1.0F)
                            .uv(vertex.texturePositionX, vertex.texturePositionY)
                            .overlayCoords(overlay)
                            .uv2(light)
                            .normal(normal, (float) faceNormal.x, (float) faceNormal.y, (float) faceNormal.z)
                            .endVertex();
                }
            }
        }
        for (ModelRenderer child : children(part)) {
            render(child, poseStack, buffer, light, overlay);
        }
        poseStack.popPose();
    }
}
