package com.mamiyaotaru.voxelmap.entityrender.variants;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;

public class VillagerVariantDataFactory extends EntityVariantDataFactory {
    private static final ResourceLocation INVISIBLE_TEXTURE = new ResourceLocation("invisible");

    private static final Map<VillagerType, ResourceLocation> TYPE_TEXTURES = Maps.newHashMap(
            ImmutableMap.<VillagerType, ResourceLocation>builder()
                    .put(VillagerType.DESERT, new ResourceLocation("textures/entity/villager/type/desert.png"))
                    .put(VillagerType.JUNGLE, new ResourceLocation("textures/entity/villager/type/jungle.png"))
                    .put(VillagerType.PLAINS, new ResourceLocation("textures/entity/villager/type/plains.png"))
                    .put(VillagerType.SAVANNA, new ResourceLocation("textures/entity/villager/type/savanna.png"))
                    .put(VillagerType.SNOW, new ResourceLocation("textures/entity/villager/type/snow.png"))
                    .put(VillagerType.SWAMP, new ResourceLocation("textures/entity/villager/type/swamp.png"))
                    .put(VillagerType.TAIGA, new ResourceLocation("textures/entity/villager/type/taiga.png"))
                    .build()
    );

    private static final Map<VillagerType, ResourceLocation> TYPE_TEXTURES_BABY = Maps.newHashMap(
            ImmutableMap.<VillagerType, ResourceLocation>builder()
                    .put(VillagerType.DESERT, new ResourceLocation("textures/entity/villager/type/desert.png"))
                    .put(VillagerType.JUNGLE, new ResourceLocation("textures/entity/villager/type/jungle.png"))
                    .put(VillagerType.PLAINS, new ResourceLocation("textures/entity/villager/type/plains.png"))
                    .put(VillagerType.SAVANNA, new ResourceLocation("textures/entity/villager/type/savanna.png"))
                    .put(VillagerType.SNOW, new ResourceLocation("textures/entity/villager/type/snow.png"))
                    .put(VillagerType.SWAMP, new ResourceLocation("textures/entity/villager/type/swamp.png"))
                    .put(VillagerType.TAIGA, new ResourceLocation("textures/entity/villager/type/taiga.png"))
                    .build()
    );

    private static final Map<VillagerProfession, ResourceLocation> PROFESSION_TEXTURES = Maps.newHashMap(
            ImmutableMap.<VillagerProfession, ResourceLocation>builder()
                    .put(VillagerProfession.NONE, INVISIBLE_TEXTURE)
                    .put(VillagerProfession.ARMORER, new ResourceLocation("textures/entity/villager/profession/armorer.png"))
                    .put(VillagerProfession.BUTCHER, new ResourceLocation("textures/entity/villager/profession/butcher.png"))
                    .put(VillagerProfession.CARTOGRAPHER, new ResourceLocation("textures/entity/villager/profession/cartographer.png"))
                    .put(VillagerProfession.CLERIC, new ResourceLocation("textures/entity/villager/profession/cleric.png"))
                    .put(VillagerProfession.FARMER, new ResourceLocation("textures/entity/villager/profession/farmer.png"))
                    .put(VillagerProfession.FISHERMAN, new ResourceLocation("textures/entity/villager/profession/fisherman.png"))
                    .put(VillagerProfession.FLETCHER, new ResourceLocation("textures/entity/villager/profession/fletcher.png"))
                    .put(VillagerProfession.LEATHERWORKER, new ResourceLocation("textures/entity/villager/profession/leatherworker.png"))
                    .put(VillagerProfession.LIBRARIAN, new ResourceLocation("textures/entity/villager/profession/librarian.png"))
                    .put(VillagerProfession.MASON, new ResourceLocation("textures/entity/villager/profession/mason.png"))
                    .put(VillagerProfession.NITWIT, new ResourceLocation("textures/entity/villager/profession/nitwit.png"))
                    .put(VillagerProfession.SHEPHERD, new ResourceLocation("textures/entity/villager/profession/shepherd.png"))
                    .put(VillagerProfession.TOOLSMITH, new ResourceLocation("textures/entity/villager/profession/toolsmith.png"))
                    .put(VillagerProfession.WEAPONSMITH, new ResourceLocation("textures/entity/villager/profession/weaponsmith.png"))
                    .build()
    );


    public VillagerVariantDataFactory(EntityType<?> type) {
        super(type);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public EntityVariantData create(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        VillagerDataHolder villager = (VillagerDataHolder) entity;
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        ResourceLocation tex1 = null;
        ResourceLocation tex2 = null;

        boolean isBaby = ((LivingEntity) entity).isBaby();

        VillagerType villagerType = villager.getVillagerData().getType();
        tex1 = isBaby ? TYPE_TEXTURES_BABY.get(villagerType) : TYPE_TEXTURES.get(villagerType);

        if (!isBaby) {
            tex2 = PROFESSION_TEXTURES.get(villager.getVillagerData().getProfession());
        }

        return new EntityVariantData(type(), id, tex0, 0xFFFFFFFF, tex1, 0xFFFFFFFF, tex2 == INVISIBLE_TEXTURE ? null : tex2, 0xFFFFFFFF, addBorder);
    }
}
