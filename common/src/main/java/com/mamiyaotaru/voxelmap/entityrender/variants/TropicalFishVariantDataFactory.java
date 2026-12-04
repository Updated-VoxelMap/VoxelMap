package com.mamiyaotaru.voxelmap.entityrender.variants;

import com.google.common.collect.Maps;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.TropicalFish;

public class TropicalFishVariantDataFactory extends EntityVariantDataFactory {
    private static final EnumMap<TropicalFish.Pattern, ResourceLocation> PATTERN_TEXTURES = Maps.newEnumMap(
            Map.ofEntries(
                    Map.entry(TropicalFish.Pattern.KOB, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_1.png")),
                    Map.entry(TropicalFish.Pattern.SUNSTREAK, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_2.png")),
                    Map.entry(TropicalFish.Pattern.SNOOPER, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_3.png")),
                    Map.entry(TropicalFish.Pattern.DASHER, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_4.png")),
                    Map.entry(TropicalFish.Pattern.BRINELY, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_5.png")),
                    Map.entry(TropicalFish.Pattern.SPOTTY, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_6.png")),
                    Map.entry(TropicalFish.Pattern.FLOPPER, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_1.png")),
                    Map.entry(TropicalFish.Pattern.STRIPEY, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_2.png")),
                    Map.entry(TropicalFish.Pattern.GLITTER, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_3.png")),
                    Map.entry(TropicalFish.Pattern.BLOCKFISH, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_4.png")),
                    Map.entry(TropicalFish.Pattern.BETTY, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_5.png")),
                    Map.entry(TropicalFish.Pattern.CLAYFISH, ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_b_pattern_6.png"))
            )
    );

    public TropicalFishVariantDataFactory(EntityType<?> type) {
        super(type);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public EntityVariantData create(Entity entity, EntityRenderer renderer, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(renderer, entity);
        int col0 = ((TropicalFish) entity).getBaseColor().getMapColor().col | 0xFF000000;
        ResourceLocation tex1 = PATTERN_TEXTURES.get(((TropicalFish) entity).getVariant());
        int col1 = ((TropicalFish) entity).getPatternColor().getMapColor().col | 0xFF000000;
        return new EntityVariantData(type(), id, tex0, col0, tex1, col1, addBorder);
    }
}
