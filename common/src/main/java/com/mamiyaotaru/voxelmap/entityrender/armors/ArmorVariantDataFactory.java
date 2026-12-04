package com.mamiyaotaru.voxelmap.entityrender.armors;

import com.google.common.collect.Maps;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;

public class ArmorVariantDataFactory {
    private static final ConcurrentHashMap<UUID, ResourceLocation> SKIN_TEXTURES = new ConcurrentHashMap<>();

    private static final HashMap<SkullBlock.Type, ResourceLocation> SKULL_TEXTURES = Maps.newHashMap(
            Map.ofEntries(
                    Map.entry(SkullBlock.Types.SKELETON, ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png")),
                    Map.entry(SkullBlock.Types.WITHER_SKELETON, ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png")),
                    Map.entry(SkullBlock.Types.PLAYER, ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png")),
                    Map.entry(SkullBlock.Types.ZOMBIE, ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png")),
                    Map.entry(SkullBlock.Types.CREEPER, ResourceLocation.withDefaultNamespace("textures/entity/creeper.png")),
                    Map.entry(SkullBlock.Types.PIGLIN, ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin.png")),
                    Map.entry(SkullBlock.Types.DRAGON, ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon.png"))
            )
    );

    private final Item type;
    private final ResourceLocation tex1;
    private final int col1;
    private final ResourceLocation tex2;
    private final int col2;
    private final ResourceLocation tex3;
    private final int col3;

    public ArmorVariantDataFactory(Item type) {
        this(type, null, -1);
    }

    public ArmorVariantDataFactory(Item type, ResourceLocation tex1, int col1) {
        this(type, tex1, col1, null, -1);
    }

    public ArmorVariantDataFactory(Item type, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2) {
        this(type, tex1, col1, tex2, col2, null, -1);
    }

    public ArmorVariantDataFactory(Item type, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2, ResourceLocation tex3, int col3) {
        this.type = type;
        this.tex1 = tex1;
        this.col1 = col1;
        this.tex2 = tex2;
        this.col2 = col2;
        this.tex3 = tex3;
        this.col3 = col3;
    }

    public Item type() {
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

    public ArmorVariantData create(ItemStack stack, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(stack);
        int col0 = getBaseColor(stack);
        return new ArmorVariantData(stack.getItem(), id, tex0, col0, tex1, col1, tex2, col2, tex3, col3, addBorder);
    }

    public static ArmorVariantData createSimple(ItemStack stack, String id, boolean addBorder) {
        ResourceLocation tex0 = loadBaseTexture(stack);
        int col0 = getBaseColor(stack);
        return new ArmorVariantData(stack.getItem(), id, tex0, col0, addBorder);
    }

    public static ResourceLocation loadBaseTexture(ItemStack stack) {
        ResolvableProfile profile = stack.get(DataComponents.PROFILE);
        if (profile != null) {
            return loadSkinTexture(profile);
        }

        if (stack.getItem() instanceof BlockItem blockItem) {
            if (blockItem.getBlock() instanceof SkullBlock skullBlock) {
                return SKULL_TEXTURES.get(skullBlock.getType());
            }
            return TextureAtlas.LOCATION_BLOCKS;
        }

        if (stack.getItem() instanceof ArmorItem armorItem) {
            List<ArmorMaterial.Layer> layers = getArmorLayers(armorItem);
            if (!layers.isEmpty()) {
                return layers.getFirst().texture(false);
            }
        }

        return null;
    }

    public static int getBaseColor(ItemStack stack) {
        DyedItemColor dyedColor = stack.get(DataComponents.DYED_COLOR);
        if (dyedColor != null) {
            return dyedColor.rgb() | 0xFF000000;
        }

        // I know it's a bit messy, but performance is first.
        if (stack.getItem() instanceof ArmorItem armorItem) {
            List<ArmorMaterial.Layer> layers = getArmorLayers(armorItem);
            if (!layers.isEmpty() && layers.getFirst().dyeable()) {
                return DyedItemColor.LEATHER_COLOR | 0xFF000000;
            }
        }

        return 0xFFFFFFFF;
    }

    private static List<ArmorMaterial.Layer> getArmorLayers(ArmorItem armorItem) {
        return armorItem.getMaterial().value().layers();
    }

    private static ResourceLocation loadSkinTexture(ResolvableProfile profile) {
        UUID uuid = profile.gameProfile().getId();

        if (SKIN_TEXTURES.containsKey(uuid)) {
            return SKIN_TEXTURES.get(uuid);
        }

        ResourceLocation defaultSkin = DefaultPlayerSkin.get(uuid).texture();
        SKIN_TEXTURES.put(uuid, defaultSkin);

        profile.resolve().thenAccept((profile2) -> {
            SkinManager skinManager = VoxelConstants.getMinecraft().getSkinManager();
            skinManager.getOrLoad(profile2.gameProfile()).thenAccept((skin) -> SKIN_TEXTURES.put(uuid, skin.texture()));
        });

        return defaultSkin;
    }
}
