package com.mamiyaotaru.voxelmap.entityrender.variants;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.TropicalFish;

public class TropicalFishVariantDataFactory extends EntityVariantDataFactory {
    public TropicalFishVariantDataFactory(EntityType<?> type) {
        super(type);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public EntityVariantData create(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        int variant = ((TropicalFish) entity).getVariant();
        int col0 = TropicalFish.getBaseColor(variant).getMaterialColor().col | 0xFF000000;
        ResourceLocation tex1 = ((TropicalFish) entity).getPatternTextureLocation();
        int col1 = TropicalFish.getPatternColor(variant).getMaterialColor().col | 0xFF000000;
        return new EntityVariantData(type(), id, tex0, col0, tex1, col1, addBorder);
    }
}
