package com.mamiyaotaru.voxelmap.entityrender;

import com.google.common.collect.ImmutableSet;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.BatModel;
import net.minecraft.client.model.BlazeModel;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.DolphinModel;
import net.minecraft.client.model.dragon.DragonHeadModel;
import net.minecraft.client.model.EndermiteModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.GhastModel;
import net.minecraft.client.model.GuardianModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HumanoidHeadModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.ParrotModel;
import net.minecraft.client.model.PhantomModel;
import net.minecraft.client.model.PufferfishBigModel;
import net.minecraft.client.model.PufferfishMidModel;
import net.minecraft.client.model.PufferfishSmallModel;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.RavagerModel;
import net.minecraft.client.model.ShulkerModel;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.SnowGolemModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.StriderModel;
import net.minecraft.client.model.SalmonModel;
import net.minecraft.client.model.TropicalFishModelB;
import net.minecraft.client.model.TropicalFishModelA;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.LavaSlimeModel;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.WitherBossModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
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
    private final Set<Class<?>> firstPartModels;
    private final Set<Class<?>> firstTwoPartsModels;
    private final ModelPart humanoidModel;
    private final SlimeModel<?> slimeOuterModel;
    private final SkullModel skullModel;
    private final SkullModel humanoidHeadModel;
    private final DragonHeadModel dragonHeadModel;

    private static final int LIGHT = LightTexture.pack(15, 15);
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    public EntityMeshBuilder() {
        allDirections = new Direction[]{null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

        fullRenderModels = ImmutableSet.of(CodModel.class, LavaSlimeModel.class, SalmonModel.class, TropicalFishModelA.class, TropicalFishModelB.class);
        firstPartModels = ImmutableSet.of(BatModel.class, BlazeModel.class, CreeperModel.class, DolphinModel.class, GhastModel.class, GuardianModel.class, IronGolemModel.class, PhantomModel.class, PufferfishBigModel.class, PufferfishMidModel.class, PufferfishSmallModel.class, SquidModel.class, StriderModel.class);
        firstTwoPartsModels = ImmutableSet.of(EndermiteModel.class, SilverfishModel.class, SpiderModel.class);
        humanoidModel = new HumanoidModel<>(1.0F).head;
        slimeOuterModel = new SlimeModel<>(0);
        skullModel = new SkullModel(0, 0, 64, 32);
        humanoidHeadModel = new HumanoidHeadModel();
        dragonHeadModel = new DragonHeadModel(0.0F);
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
                SkullModel model = skullModel(skullBlock.getType());
                if (model != null) {
                    model.renderToBuffer(matrix, buffer, LIGHT, OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                }
            } else {
                matrix.mulPose(JomlMath.toMojang(Axis.ZP.rotationDegrees(180.0F)));
                matrix.scale(0.625F, 0.625F, 0.625F);
                BakedModel blockModel = minecraft.getBlockRenderer().getBlockModel(blockItem.getBlock().defaultBlockState());
                renderBlockToBuffer(matrix, buffer, blockModel, LIGHT, OVERLAY, 0xFFFFFFFF);
            }
        } else if (itemStack.getItem() instanceof ArmorItem) {
            ModelPart part = humanoidModel;
            part.xRot = 0;
            part.yRot = 0;
            part.zRot = 0;
            part.render(matrix, buffer, LIGHT, OVERLAY);
        }
    }

    private SkullModel skullModel(SkullBlock.Type type) {
        if (type == SkullBlock.Types.PLAYER) {
            return humanoidHeadModel;
        } else if (type == SkullBlock.Types.DRAGON) {
            return dragonHeadModel;
        }
        return type instanceof SkullBlock.Types ? skullModel : null;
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
            ModelPartAccess.allParts(head).forEach(ModelPartAccess::resetPose);
            return new ModelPart[]{head};
        } else {
            return null;
        }
        List<ModelPart> allParts = allParts(model);
        allParts.forEach(ModelPartAccess::resetPose);

        // model type based
        if (fullRenderModels.contains(model.getClass())) {
            return rootParts(model).toArray(new ModelPart[0]);
        }

        if (model instanceof SlimeModel<?> slimeModel) {
            List<ModelPart> parts = new ArrayList<>();
            slimeModel.parts().forEach(parts::add);
            slimeOuterModel.parts().forEach(parts::add);
            return parts.toArray(new ModelPart[0]);
        } else if (model instanceof WitherBossModel<?> witherModel) {
            return witherModel.heads.clone();
        } else if (model instanceof VillagerModel<?> villagerModel) {
            return new ModelPart[]{villagerModel.getHead()};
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

        if (model instanceof HeadedModel headedModel) {
            return new ModelPart[]{headedModel.getHead()};
        } else if (model instanceof SnowGolemModel<?> snowGolemModel) {
            return new ModelPart[]{snowGolemModel.getHead()};
        } else if (model instanceof ShulkerModel<?> shulkerModel) {
            return new ModelPart[]{shulkerModel.getHead()};
        } else if (model instanceof ParrotModel parrotModel) {
            return new ModelPart[]{parrotModel.head};
        } else if (model instanceof RavagerModel ravagerModel) {
            return new ModelPart[]{ravagerModel.head};
        } else if (model instanceof LlamaModel<?> llamaModel) {
            return new ModelPart[]{llamaModel.head};
        } else if (model instanceof RabbitModel<?> rabbitModel) {
            return new ModelPart[]{rabbitModel.head};
        }

        List<ModelPart> roots = rootParts(model);
        if (firstPartModels.contains(model.getClass()) && !roots.isEmpty()) {
            return new ModelPart[]{roots.get(0)};
        } else if (firstTwoPartsModels.contains(model.getClass()) && roots.size() >= 2) {
            return new ModelPart[]{roots.get(0), roots.get(1)};
        }

        // fallback
        return rootParts(model).toArray(new ModelPart[0]);
    }

    private static List<ModelPart> allParts(EntityModel<?> model) {
        return rootParts(model).stream().flatMap(ModelPartAccess::allParts).distinct().collect(Collectors.toList());
    }

    private static List<ModelPart> rootParts(EntityModel<?> model) {
        List<ModelPart> parts = new ArrayList<>();
        if (model instanceof AgeableListModel<?> ageableModel) {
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
    }
}
