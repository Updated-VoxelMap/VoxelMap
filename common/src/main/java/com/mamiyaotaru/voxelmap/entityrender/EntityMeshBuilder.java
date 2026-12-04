package com.mamiyaotaru.voxelmap.entityrender;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.entityrender.compat.AlexsMobsCompat;
import com.mamiyaotaru.voxelmap.entityrender.compat.GeckolibCompat;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import com.mamiyaotaru.voxelmap.rendering.Axis;
import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBat;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBlaze;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.model.ModelDragon;
import net.minecraft.client.model.ModelDragonHead;
import net.minecraft.client.model.ModelEnderMite;
import net.minecraft.client.model.ModelGhast;
import net.minecraft.client.model.ModelGuardian;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.model.ModelHumanoidHead;
import net.minecraft.client.model.ModelIllager;
import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.client.model.ModelMagmaCube;
import net.minecraft.client.model.ModelOcelot;
import net.minecraft.client.model.ModelParrot;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.client.model.ModelRabbit;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelShulker;
import net.minecraft.client.model.ModelSilverfish;
import net.minecraft.client.model.ModelSkeletonHead;
import net.minecraft.client.model.ModelSlime;
import net.minecraft.client.model.ModelSnowMan;
import net.minecraft.client.model.ModelSpider;
import net.minecraft.client.model.ModelSquid;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.model.ModelWither;
import net.minecraft.client.model.ModelWolf;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.AbstractChestHorse;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3i;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

public class EntityMeshBuilder {
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final EnumFacing[] allDirections;
    private final ModelRenderer humanoidModel;
    private final ModelSlime slimeOuterModel;
    private final ModelSkeletonHead skullModel;
    private final ModelSkeletonHead humanoidHeadModel;
    private final ModelDragonHead dragonHeadModel;

    private static final int LIGHT = 15 << 4 | 15 << 20;
    private static final int OVERLAY = 10 << 16;

    public EntityMeshBuilder() {
        allDirections = new EnumFacing[]{null, EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST};

        humanoidModel = new ModelBiped(1.0F).bipedHead;
        slimeOuterModel = new ModelSlime(0);
        skullModel = new ModelSkeletonHead(0, 0, 64, 32);
        humanoidHeadModel = new ModelHumanoidHead();
        dragonHeadModel = new ModelDragonHead(0.0F);
    }

    @SuppressWarnings("rawtypes")
    public void buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, Render renderer) {

        if (GeckolibCompat.buildEntityMeshes(matrix, buffer, entity, renderer) || AlexsMobsCompat.buildEntityMeshes(matrix, buffer, renderer)) {
            return;
        }

        try {
            prepareModel(entity, renderer);
        } catch (RuntimeException | LinkageError e) {
            VoxelConstants.getLogger().debug("Entity renderer of {} failed while preparing the radar icon", EntityTypes.getDescriptionId(EntityTypes.of(entity)), e);
        }

        try {
            ModelRenderer[] modelParts = getPartToRender(renderer, entity);
            if (modelParts != null) {
                for (ModelRenderer part : modelParts) {
                    part.rotateAngleX = 0;
                    part.rotateAngleY = 0;
                    part.rotateAngleZ = 0;
                    ModelPartAccess.render(part, matrix, buffer, LIGHT, OVERLAY);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            VoxelConstants.getLogger().warn("Failed to build the radar icon of {}", EntityTypes.getDescriptionId(EntityTypes.of(entity)), e);
        }
    }

    @SuppressWarnings("rawtypes")
    private void prepareModel(Entity entity, Render renderer) {
        if (!(renderer instanceof RenderLivingBase livingRenderer) || !(entity instanceof EntityLivingBase living)) {
            return;
        }
        ModelBase model = livingRenderer.getMainModel();
        if (model == null) {
            return;
        }
        model.swingProgress = 0.0F;
        model.isRiding = false;
        model.isChild = living.isChild();
        if (model instanceof ModelBiped biped) {
            biped.isSneak = false;
        }
        model.setLivingAnimations(living, 0.0F, 0.0F, 0.5F);
        model.setRotationAngles(0.0F, 0.0F, living.ticksExisted + 0.5F, 0.0F, 0.0F, 0.0625F, living);
    }

    public void buildArmorMeshes(PoseStack matrix, VertexConsumer buffer, ItemStack itemStack) {
        if (itemStack.getItem() instanceof ItemSkull) {
            matrix.scale(1.1875F, 1.1875F, 1.1875F);
            ModelBase model = skullModel(itemStack.getMetadata());
            for (ModelRenderer part : ModelPartAccess.rootParts(model)) {
                ModelPartAccess.render(part, matrix, buffer, LIGHT, OVERLAY);
            }
        } else if (itemStack.getItem() instanceof ItemBlock blockItem) {
            matrix.mulPose(JomlMath.toMojang(Axis.ZP.rotationDegrees(180.0F)));
            matrix.scale(0.625F, 0.625F, 0.625F);
            IBlockState state = blockItem.getBlock().getDefaultState();
            IBakedModel blockModel = minecraft.getBlockRendererDispatcher().getModelForState(state);
            renderBlockToBuffer(matrix, buffer, blockModel, state, LIGHT, OVERLAY, 0xFFFFFFFF);
        } else if (itemStack.getItem() instanceof ItemArmor) {
            ModelRenderer part = humanoidModel;
            part.rotateAngleX = 0;
            part.rotateAngleY = 0;
            part.rotateAngleZ = 0;
            ModelPartAccess.render(part, matrix, buffer, LIGHT, OVERLAY);
        }
    }

    private ModelBase skullModel(int type) {
        return switch (type) {
            case 2, 3 -> humanoidHeadModel;
            case 5 -> dragonHeadModel;
            default -> skullModel;
        };
    }

    private void renderBlockToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, IBakedModel model, IBlockState state, int light, int overlay, int color) {
        PoseStack.Pose pose = poseStack.last();
        float[] data = new float[4];
        for (EnumFacing direction : allDirections) {
            for (BakedQuad quad : model.getQuads(state, direction, 42L)) {
                VertexFormat format = quad.getFormat();
                int position = -1;
                int uv = -1;
                for (int e = 0; e < format.getElementCount(); e++) {
                    VertexFormatElement element = format.getElement(e);
                    if (element.getUsage() == VertexFormatElement.EnumUsage.POSITION) {
                        position = e;
                    } else if (element.getUsage() == VertexFormatElement.EnumUsage.UV && element.getIndex() == 0) {
                        uv = e;
                    }
                }
                if (position < 0 || uv < 0) {
                    continue;
                }
                Vec3i normal = quad.getFace() == null ? new Vec3i(0, 1, 0) : quad.getFace().getDirectionVec();
                for (int v = 0; v < 4; v++) {
                    LightUtil.unpack(quad.getVertexData(), data, format, v, position);
                    float x = data[0];
                    float y = data[1];
                    float z = data[2];
                    LightUtil.unpack(quad.getVertexData(), data, format, v, uv);
                    vertexConsumer.vertex(pose.pose(), x, y, z)
                            .color(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), 1.0F)
                            .uv(data[0], data[1])
                            .overlayCoords(overlay)
                            .uv2(light)
                            .normal(pose.normal(), normal.getX(), normal.getY(), normal.getZ())
                            .endVertex();
                }
            }
        }
    }

    @SuppressWarnings("rawtypes")
    private ModelRenderer[] getPartToRender(Render renderer, Entity entity) {
        ModelBase model;
        if (renderer instanceof RenderLivingBase renderer2) {
            model = renderer2.getMainModel();
        } else {
            return null;
        }
        if (model == null) {
            return null;
        }

        if (model instanceof ModelMagmaCube) {
            return ModelPartAccess.rootParts(model).toArray(new ModelRenderer[0]);
        }

        if (model instanceof ModelSlime) {
            List<ModelRenderer> parts = new ArrayList<>(ModelPartAccess.rootParts(model));
            parts.addAll(ModelPartAccess.rootParts(slimeOuterModel));
            return parts.toArray(new ModelRenderer[0]);
        } else if (model instanceof ModelWither) {
            return parts(array(model, ModelWither.class, "field_82904_b"));
        } else if (model instanceof ModelVillager villagerModel) {
            return parts(villagerModel.villagerHead);
        } else if (model instanceof ModelDragon) {
            return parts(field(model, ModelDragon.class, "field_78221_a"));
        } else if (model instanceof ModelHorse) {
            boolean mule = entity instanceof AbstractChestHorse;
            return parts(field(model, ModelHorse.class, "field_110709_a"),
                    field(model, ModelHorse.class, mule ? "field_110703_f" : "field_110705_d"),
                    field(model, ModelHorse.class, mule ? "field_110704_g" : "field_110706_e"));
        } else if (model instanceof ModelGuardian) {
            ModelRenderer eye = field(model, ModelGuardian.class, "field_178708_b");
            if (eye != null) {
                eye.rotationPointX = 0.0F;
                eye.rotationPointY = 0.0F;
            }
            return parts(field(model, ModelGuardian.class, "field_178710_a"));
        }

        if (model instanceof ModelBiped biped) {
            return parts(biped.bipedHead, biped.bipedHeadwear);
        } else if (model instanceof ModelQuadruped quadruped) {
            return parts(quadruped.head);
        } else if (model instanceof ModelChicken chicken) {
            return parts(chicken.head, chicken.bill, chicken.chin);
        } else if (model instanceof ModelWolf wolf) {
            return parts(wolf.wolfHeadMain);
        } else if (model instanceof ModelOcelot) {
            return parts(field(model, ModelOcelot.class, "field_78156_g"));
        }

        if (model instanceof ModelIronGolem golem) {
            return parts(golem.ironGolemHead);
        } else if (model instanceof ModelIllager illager) {
            return parts(illager.head);
        } else if (model instanceof ModelSnowMan snowMan) {
            return parts(snowMan.head);
        } else if (model instanceof ModelShulker shulker) {
            return parts(shulker.head);
        } else if (model instanceof ModelParrot) {
            return parts(field(model, ModelParrot.class, "field_192768_e"));
        } else if (model instanceof ModelRabbit) {
            return parts(field(model, ModelRabbit.class, "field_178704_h"), field(model, ModelRabbit.class, "field_178705_i"),
                    field(model, ModelRabbit.class, "field_178702_j"), field(model, ModelRabbit.class, "field_178700_l"));
        }

        if (model instanceof ModelBat) {
            return parts(field(model, ModelBat.class, "field_82895_a"));
        } else if (model instanceof ModelBlaze) {
            return parts(field(model, ModelBlaze.class, "field_78105_b"));
        } else if (model instanceof ModelCreeper creeper) {
            return parts(creeper.head);
        } else if (model instanceof ModelGhast) {
            return parts(field(model, ModelGhast.class, "field_78128_a"));
        } else if (model instanceof ModelSquid) {
            return parts(field(model, ModelSquid.class, "field_78202_a"));
        } else if (model instanceof ModelEnderMite) {
            return firstTwo(array(model, ModelEnderMite.class, "field_178713_d"));
        } else if (model instanceof ModelSilverfish) {
            return firstTwo(array(model, ModelSilverfish.class, "field_78171_a"));
        } else if (model instanceof ModelSpider spider) {
            return parts(spider.spiderHead, spider.spiderNeck);
        }

        // fallback
        return ModelPartAccess.rootParts(model).toArray(new ModelRenderer[0]);
    }

    private static ModelRenderer[] parts(ModelRenderer... parts) {
        return parts == null ? null : Arrays.stream(parts).filter(Objects::nonNull).toArray(ModelRenderer[]::new);
    }

    private static ModelRenderer[] firstTwo(ModelRenderer[] parts) {
        return parts == null || parts.length < 2 ? null : parts(parts[0], parts[1]);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ModelRenderer field(ModelBase model, Class<? extends ModelBase> owner, String srgName) {
        try {
            return (ModelRenderer) ObfuscationReflectionHelper.getPrivateValue((Class) owner, model, srgName);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ModelRenderer[] array(ModelBase model, Class<? extends ModelBase> owner, String srgName) {
        try {
            return (ModelRenderer[]) ObfuscationReflectionHelper.getPrivateValue((Class) owner, model, srgName);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
