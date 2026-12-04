package com.mamiyaotaru.voxelmap.entityrender;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.entityrender.compat.AlexsMobsCompat;
import com.mamiyaotaru.voxelmap.entityrender.compat.GeckolibCompat;
import com.mamiyaotaru.voxelmap.mixins.AccessorAgeableListModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mamiyaotaru.voxelmap.rendering.Axis;
import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.SalmonModel;
import net.minecraft.client.model.TropicalFishModelB;
import net.minecraft.client.model.TropicalFishModelA;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.LavaSlimeModel;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.WitherBossModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SkullBlock;

public class EntityMeshBuilder {
    private final Minecraft minecraft = Minecraft.getInstance();
    private final Random randomSource = new Random();
    private final MultiBufferSource emptyBufferSource = renderType -> EmptyVertexConsumer.INSTANCE;
    private final Direction[] allDirections;
    private final Set<Class<?>> fullRenderModels;
    private final ModelPart humanoidModel;
    private final ModelPart slimeOuterModel;

    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    public EntityMeshBuilder() {
        allDirections = new Direction[]{null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

        fullRenderModels = Set.of(CodModel.class, LavaSlimeModel.class, SalmonModel.class, TropicalFishModelA.class, TropicalFishModelB.class);
        CubeDeformation armorInflate = new CubeDeformation(1.0F);
        LayerDefinition layerDefinition = LayerDefinition.create(HumanoidModel.createMesh(armorInflate, 0.0F), 64, 32);
        humanoidModel = layerDefinition.bakeRoot();
        slimeOuterModel = LayerDefinitions.createRoots().get(ModelLayers.SLIME_OUTER).bakeRoot();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, EntityRenderer renderer) {

        if (GeckolibCompat.buildEntityMeshes(matrix, buffer, entity, renderer) || AlexsMobsCompat.buildEntityMeshes(matrix, buffer, renderer)) {
            return;
        }

        try {
            renderer.render(entity, 0.0F, 0.5F, new PoseStack(), emptyBufferSource, LIGHT);
        } catch (RuntimeException | LinkageError e) {
            VoxelConstants.getLogger().debug("Entity renderer of {} failed while preparing the radar icon", entity.getType().getDescriptionId(), e);
        }

        try {
            ModelPart[] modelParts = getPartToRender(renderer);
            if (modelParts != null) {
                for (ModelPart part : modelParts) {
                    part.xRot = 0;
                    part.yRot = 0;
                    part.zRot = 0;
                    part.render(matrix, buffer, LIGHT, OVERLAY);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            VoxelConstants.getLogger().warn("Failed to build the radar icon of {}", entity.getType().getDescriptionId(), e);
        }
    }

    public void buildArmorMeshes(PoseStack matrix, VertexConsumer buffer, ItemStack itemStack) {
        if (itemStack.getItem() instanceof BlockItem blockItem) {
            if (blockItem.getBlock() instanceof SkullBlock skullBlock) {
                matrix.scale(1.1875F, 1.1875F, 1.1875F);
                SkullModelBase skullModel = SkullBlockRenderer.createSkullRenderers(minecraft.getEntityModels()).get(skullBlock.getType());
                if (skullModel != null) {
                    skullModel.renderToBuffer(matrix, buffer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                }
            } else {
                matrix.mulPose(JomlMath.toMojang(Axis.ZP.rotationDegrees(180.0F)));
                matrix.scale(0.625F, 0.625F, 0.625F);
                BakedModel blockModel = minecraft.getBlockRenderer().getBlockModel(blockItem.getBlock().defaultBlockState());
                renderBlockToBuffer(matrix, buffer, blockModel, LIGHT, OVERLAY, 0xFFFFFFFF);
            }
        } else if (itemStack.getItem() instanceof ArmorItem) {
            ModelPart part = humanoidModel.getChild("head");
            part.xRot = 0;
            part.yRot = 0;
            part.zRot = 0;
            part.render(matrix, buffer, LIGHT, OVERLAY);
        }
    }

    private void renderBlockToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, BakedModel model, int light, int overlay, int color) {
        PoseStack.Pose pose = poseStack.last();
        for (Direction direction : allDirections) {
            randomSource.setSeed(42L);
            for (BakedQuad quad : model.getQuads(null, direction, randomSource)) {
                vertexConsumer.putBulkData(pose, quad, ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), light, overlay);
            }
        }
    }

    @SuppressWarnings("rawtypes")
    private ModelPart[] getPartToRender(EntityRenderer renderer) {
        EntityModel<?> model;
        if (renderer instanceof LivingEntityRenderer renderer2) {
            model = renderer2.getModel();
        } else if (renderer instanceof EnderDragonRenderer renderer2) {
            ModelPart head = renderer2.model.head;
            head.getAllParts().forEach(ModelPartAccess::resetPose);
            return new ModelPart[]{head};
        } else {
            return null;
        }
        List<ModelPart> allParts = allParts(model);
        allParts.forEach(ModelPartAccess::resetPose);

        // model type based
        if (fullRenderModels.contains(model.getClass())) {
            return new ModelPart[]{((HierarchicalModel<?>) model).root()};
        }

        if (model instanceof SlimeModel<?> slimeModel) {
            return new ModelPart[]{slimeModel.root(), slimeOuterModel};
        } else if (model instanceof WitherBossModel<?> witherModel) {
            return new ModelPart[]{witherModel.root().getChild("left_head"), witherModel.root().getChild("center_head"), witherModel.root().getChild("right_head")};
        } else if (model instanceof VillagerModel<?> villagerModel) {
            return new ModelPart[]{villagerModel.root().getChild("head"), villagerModel.root().getChild("head").getChild("hat")};
        } else if (model instanceof ZombieVillagerModel<?> zombieVillagerModel) {
            return new ModelPart[]{zombieVillagerModel.getHead(), zombieVillagerModel.hat};
        }

        if (model instanceof AgeableListModel<?> ageableModel) {
            List<ModelPart> headParts = new ArrayList<>();
            ((AccessorAgeableListModel) ageableModel).voxelmap$headParts().forEach(headParts::add);
            if (!headParts.isEmpty()) {
                return headParts.toArray(new ModelPart[0]);
            }
        }

        // model part based
        // horses
        for (ModelPart part : allParts) {
            if (ModelPartAccess.hasChild(part, "head_parts")) {
                return new ModelPart[]{part.getChild("head_parts")};
            }
        }

        // most mobs
        for (ModelPart part : allParts) {
            if (ModelPartAccess.hasChild(part, "head")) {
                if (ModelPartAccess.hasChild(part, "body0")) {
                    // spider
                    return new ModelPart[]{part.getChild("head"), part.getChild("body0")};
                }
                return new ModelPart[]{part.getChild("head")};
            }
        }

        // bee, ghast
        for (ModelPart part : allParts) {
            if (ModelPartAccess.hasChild(part, "body")) {
                return new ModelPart[]{part.getChild("body")};
            }
        }

        // bee, ghast, slime
        for (ModelPart part : allParts) {
            if (ModelPartAccess.hasChild(part, "cube")) {
                return new ModelPart[]{part.getChild("cube")};
            }
        }

        // silverfish, endermite
        for (ModelPart part : allParts) {
            if (ModelPartAccess.hasChild(part, "segment0")) {
                return new ModelPart[]{part.getChild("segment0"), part.getChild("segment1")};
            }
        }

        // fallback
        return rootParts(model).toArray(new ModelPart[0]);
    }

    private static List<ModelPart> allParts(EntityModel<?> model) {
        return rootParts(model).stream().flatMap(ModelPart::getAllParts).distinct().toList();
    }

    private static List<ModelPart> rootParts(EntityModel<?> model) {
        List<ModelPart> parts = new ArrayList<>();
        if (model instanceof HierarchicalModel<?> hierarchicalModel) {
            parts.add(hierarchicalModel.root());
        } else if (model instanceof AgeableListModel<?> ageableModel) {
            ((AccessorAgeableListModel) ageableModel).voxelmap$headParts().forEach(parts::add);
            ((AccessorAgeableListModel) ageableModel).voxelmap$bodyParts().forEach(parts::add);
        } else if (model instanceof ListModel<?> listModel) {
            listModel.parts().forEach(parts::add);
        } else {
            for (Class<?> type = model.getClass(); type != null && type != EntityModel.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || (field.getType() != ModelPart.class && field.getType() != ModelPart[].class)) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        Object value = field.get(model);
                        if (value instanceof ModelPart part) {
                            parts.add(part);
                        } else if (value instanceof ModelPart[] array) {
                            Stream.of(array).filter(part -> part != null).forEach(parts::add);
                        }
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                    }
                }
            }
        }
        return parts;
    }

    private static final class EmptyVertexConsumer implements VertexConsumer {
        private static final EmptyVertexConsumer INSTANCE = new EmptyVertexConsumer();

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
