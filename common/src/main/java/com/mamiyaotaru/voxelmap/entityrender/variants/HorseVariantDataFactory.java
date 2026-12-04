package com.mamiyaotaru.voxelmap.entityrender.variants;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Markings;

public class HorseVariantDataFactory extends EntityVariantDataFactory {
    private static final ResourceLocation INVISIBLE_TEXTURE = new ResourceLocation("invisible");
    private static final Map<Markings, ResourceLocation> LOCATION_BY_MARKINGS = Maps.newEnumMap(
            ImmutableMap.<Markings, ResourceLocation>builder()
                    .put(Markings.NONE, INVISIBLE_TEXTURE)
                    .put(Markings.WHITE, new ResourceLocation("textures/entity/horse/horse_markings_white.png"))
                    .put(Markings.WHITE_FIELD, new ResourceLocation("textures/entity/horse/horse_markings_whitefield.png"))
                    .put(Markings.WHITE_DOTS, new ResourceLocation("textures/entity/horse/horse_markings_whitedots.png"))
                    .put(Markings.BLACK_DOTS, new ResourceLocation("textures/entity/horse/horse_markings_blackdots.png"))
                    .build()
    );

    public HorseVariantDataFactory(EntityType<?> type) {
        super(type);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public EntityVariantData create(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        ResourceLocation tex1 = LOCATION_BY_MARKINGS.get(((Horse) entity).getMarkings());
        return new EntityVariantData(type(), id, tex0, 0xFFFFFFFF, tex1 == INVISIBLE_TEXTURE ? null : tex1, 0xFFFFFFFF, addBorder);
    }
}
