package com.mamiyaotaru.voxelmap.entityrender.armors;

import com.google.common.collect.Maps;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

public class ArmorVariantDataFactory {
    private static final ConcurrentHashMap<UUID, ResourceLocation> SKIN_TEXTURES = new ConcurrentHashMap<>();

    private static final HashMap<SkullBlock.Type, ResourceLocation> SKULL_TEXTURES = Maps.newHashMap(
            Map.ofEntries(
                    Map.entry(SkullBlock.Types.SKELETON, new ResourceLocation("textures/entity/skeleton/skeleton.png")),
                    Map.entry(SkullBlock.Types.WITHER_SKELETON, new ResourceLocation("textures/entity/skeleton/wither_skeleton.png")),
                    Map.entry(SkullBlock.Types.PLAYER, new ResourceLocation("textures/entity/player/wide/steve.png")),
                    Map.entry(SkullBlock.Types.ZOMBIE, new ResourceLocation("textures/entity/zombie/zombie.png")),
                    Map.entry(SkullBlock.Types.CREEPER, new ResourceLocation("textures/entity/creeper.png")),
                    Map.entry(SkullBlock.Types.PIGLIN, new ResourceLocation("textures/entity/piglin/piglin.png")),
                    Map.entry(SkullBlock.Types.DRAGON, new ResourceLocation("textures/entity/enderdragon/dragon.png"))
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
        GameProfile profile = getSkullProfile(stack);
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
            return getArmorTexture(stack, armorItem);
        }

        return null;
    }

    public static int getBaseColor(ItemStack stack) {
        if (stack.getItem() instanceof DyeableLeatherItem dyeable && dyeable.hasCustomColor(stack)) {
            return dyeable.getColor(stack) | 0xFF000000;
        }

        // I know it's a bit messy, but performance is first.
        if (stack.getItem() instanceof DyeableLeatherItem) {
            return DyeableLeatherItem.DEFAULT_LEATHER_COLOR | 0xFF000000;
        }

        return 0xFFFFFFFF;
    }

    private static ResourceLocation getArmorTexture(ItemStack stack, ArmorItem armorItem) {
        String name = armorItem.getMaterial().getName();
        String namespace = "minecraft";
        int separator = name.indexOf(':');
        if (separator != -1) {
            namespace = name.substring(0, separator);
            name = name.substring(separator + 1);
        }
        String path = namespace + ":textures/models/armor/" + name + "_layer_1.png";
        return ResourceLocation.tryParse(MultiLoaderManager.getModApiBridge().getArmorTexture(stack, path));
    }

    private static GameProfile getSkullProfile(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (!stack.is(Items.PLAYER_HEAD) || tag == null) {
            return null;
        }
        if (tag.contains(SkullBlockEntity.TAG_SKULL_OWNER, Tag.TAG_COMPOUND)) {
            return NbtUtils.readGameProfile(tag.getCompound(SkullBlockEntity.TAG_SKULL_OWNER));
        }
        if (tag.contains(SkullBlockEntity.TAG_SKULL_OWNER, Tag.TAG_STRING) && !tag.getString(SkullBlockEntity.TAG_SKULL_OWNER).isBlank()) {
            String name = tag.getString(SkullBlockEntity.TAG_SKULL_OWNER);
            return new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name);
        }
        return null;
    }

    private static ResourceLocation loadSkinTexture(GameProfile profile) {
        UUID uuid = UUIDUtil.getOrCreatePlayerUUID(profile);

        if (SKIN_TEXTURES.containsKey(uuid)) {
            return SKIN_TEXTURES.get(uuid);
        }

        ResourceLocation defaultSkin = DefaultPlayerSkin.getDefaultSkin(uuid);
        SKIN_TEXTURES.put(uuid, defaultSkin);

        SkullBlockEntity.updateGameprofile(profile, (profile2) -> {
            SkinManager skinManager = VoxelConstants.getMinecraft().getSkinManager();
            MinecraftProfileTexture texture = skinManager.getInsecureSkinInformation(profile2).get(MinecraftProfileTexture.Type.SKIN);
            if (texture != null) {
                SKIN_TEXTURES.put(uuid, skinManager.registerTexture(texture, MinecraftProfileTexture.Type.SKIN));
            }
        });

        return defaultSkin;
    }
}
