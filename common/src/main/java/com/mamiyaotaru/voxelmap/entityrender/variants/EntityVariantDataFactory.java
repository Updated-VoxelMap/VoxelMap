package com.mamiyaotaru.voxelmap.entityrender.variants;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class EntityVariantDataFactory {
    private final EntityType<?> type;
    private final ResourceLocation tex1;
    private final int col1;
    private final ResourceLocation tex2;
    private final int col2;
    private final ResourceLocation tex3;
    private final int col3;

    public EntityVariantDataFactory(EntityType<?> type) {
        this(type, null, -1);
    }

    public EntityVariantDataFactory(EntityType<?> type, ResourceLocation tex1, int col1) {
        this(type, tex1, col1, null, -1);
    }

    public EntityVariantDataFactory(EntityType<?> type, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2) {
        this(type, tex1, col1, tex2, col2, null, -1);
    }

    public EntityVariantDataFactory(EntityType<?> type, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2, ResourceLocation tex3, int col3) {
        this.type = type;
        this.tex1 = tex1;
        this.col1 = col1;
        this.tex2 = tex2;
        this.col2 = col2;
        this.tex3 = tex3;
        this.col3 = col3;
    }

    public EntityType<?> type() {
        return type;
    }

    public ResourceLocation tex1() {
        return tex1;
    }

    public int col1() {
        return col1;
    }

    public ResourceLocation tex2() {
        return tex2;
    }

    public int col2() {
        return col2;
    }

    public ResourceLocation tex3() {
        return tex3;
    }

    public int col3() {
        return col3;
    }

    @SuppressWarnings("rawtypes")
    public EntityVariantData create(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        return new EntityVariantData(entity.getType(), id, tex0, 0xFFFFFFFF, tex1, col1, tex2, col2, tex3, col3, addBorder);
    }

    @SuppressWarnings("rawtypes")
    public static EntityVariantData createSimple(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        return new EntityVariantData(entity.getType(), id, tex0, 0xFFFFFFFF, addBorder);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ResourceLocation loadBaseTexture(EntityRenderer renderer, Entity entity) {
        try {
            return renderer.getTextureLocation(entity);
        } catch (RuntimeException | LinkageError e) {
            VoxelConstants.getLogger().warn("Failed to read the radar icon texture of {}", entity.getType().getDescriptionId(), e);
            return null;
        }
    }
}
