package com.mamiyaotaru.voxelmap.entityrender.variants;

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
    private static final ResourceLocation INVISIBLE_TEXTURE = ResourceLocation.withDefaultNamespace("invisible");

    private static final Map<VillagerType, ResourceLocation> TYPE_TEXTURES = Maps.newHashMap(
            Map.ofEntries(
                    Map.entry(VillagerType.DESERT, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/desert.png")),
                    Map.entry(VillagerType.JUNGLE, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/jungle.png")),
                    Map.entry(VillagerType.PLAINS, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/plains.png")),
                    Map.entry(VillagerType.SAVANNA, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/savanna.png")),
                    Map.entry(VillagerType.SNOW, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/snow.png")),
                    Map.entry(VillagerType.SWAMP, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/swamp.png")),
                    Map.entry(VillagerType.TAIGA, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/taiga.png"))
            )
    );

    private static final Map<VillagerType, ResourceLocation> TYPE_TEXTURES_BABY = Maps.newHashMap(
            Map.ofEntries(
                    Map.entry(VillagerType.DESERT, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/desert.png")),
                    Map.entry(VillagerType.JUNGLE, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/jungle.png")),
                    Map.entry(VillagerType.PLAINS, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/plains.png")),
                    Map.entry(VillagerType.SAVANNA, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/savanna.png")),
                    Map.entry(VillagerType.SNOW, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/snow.png")),
                    Map.entry(VillagerType.SWAMP, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/swamp.png")),
                    Map.entry(VillagerType.TAIGA, ResourceLocation.withDefaultNamespace("textures/entity/villager/type/taiga.png"))
            )
    );

    private static final Map<VillagerProfession, ResourceLocation> PROFESSION_TEXTURES = Maps.newHashMap(
            Map.ofEntries(
                    Map.entry(VillagerProfession.NONE, INVISIBLE_TEXTURE),
                    Map.entry(VillagerProfession.ARMORER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/armorer.png")),
                    Map.entry(VillagerProfession.BUTCHER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/butcher.png")),
                    Map.entry(VillagerProfession.CARTOGRAPHER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/cartographer.png")),
                    Map.entry(VillagerProfession.CLERIC, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/cleric.png")),
                    Map.entry(VillagerProfession.FARMER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/farmer.png")),
                    Map.entry(VillagerProfession.FISHERMAN, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/fisherman.png")),
                    Map.entry(VillagerProfession.FLETCHER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/fletcher.png")),
                    Map.entry(VillagerProfession.LEATHERWORKER, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/leatherworker.png")),
                    Map.entry(VillagerProfession.LIBRARIAN, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/librarian.png")),
                    Map.entry(VillagerProfession.MASON, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/mason.png")),
                    Map.entry(VillagerProfession.NITWIT, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/nitwit.png")),
                    Map.entry(VillagerProfession.SHEPHERD, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/shepherd.png")),
                    Map.entry(VillagerProfession.TOOLSMITH, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/toolsmith.png")),
                    Map.entry(VillagerProfession.WEAPONSMITH, ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/weaponsmith.png"))
            )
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
