package com.mamiyaotaru.voxelmap.entityrender.variants;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

public class EnderDragonVariantDataFactory extends EntityVariantDataFactory {
    private static final ResourceLocation DRAGON_TEXTURE = new ResourceLocation("textures/entity/enderdragon/dragon.png");

    public EnderDragonVariantDataFactory(Class<? extends Entity> type) {
        super(type);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public EntityVariantData create(Entity entity, Render renderer, String id, boolean addBorder) {
        return new EntityVariantData(type(), id, DRAGON_TEXTURE, 0xFFFFFFFF, addBorder);
    }
}
