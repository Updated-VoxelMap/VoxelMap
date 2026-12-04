package com.mamiyaotaru.voxelmap.entityrender.armors;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ResourceLocation;

public class ArmorVariantDataFactory {
    private static final ConcurrentHashMap<UUID, ResourceLocation> SKIN_TEXTURES = new ConcurrentHashMap<>();

    private static final HashMap<Integer, ResourceLocation> SKULL_TEXTURES = Maps.newHashMap(
            ImmutableMap.<Integer, ResourceLocation>builder()
                    .put(0, new ResourceLocation("textures/entity/skeleton/skeleton.png"))
                    .put(1, new ResourceLocation("textures/entity/skeleton/wither_skeleton.png"))
                    .put(3, new ResourceLocation("textures/entity/steve.png"))
                    .put(2, new ResourceLocation("textures/entity/zombie/zombie.png"))
                    .put(4, new ResourceLocation("textures/entity/creeper/creeper.png"))
                    .put(5, new ResourceLocation("textures/entity/enderdragon/dragon.png"))
                    .build()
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

        if (stack.getItem() instanceof ItemSkull) {
            return SKULL_TEXTURES.get(stack.getItemDamage());
        }
        if (stack.getItem() instanceof ItemBlock) {
            return TextureMap.locationBlocksTexture;
        }

        if (stack.getItem() instanceof ItemArmor armorItem) {
            return getArmorTexture(stack, armorItem);
        }

        return null;
    }

    public static int getBaseColor(ItemStack stack) {
        if (stack.getItem() instanceof ItemArmor dyeable && dyeable.hasColor(stack)) {
            return dyeable.getColor(stack) | 0xFF000000;
        }

        // I know it's a bit messy, but performance is first.
        if (stack.getItem() instanceof ItemArmor armor && armor.getArmorMaterial() == ItemArmor.ArmorMaterial.CLOTH) {
            return 10511680 | 0xFF000000;
        }

        return 0xFFFFFFFF;
    }

    private static ResourceLocation getArmorTexture(ItemStack stack, ItemArmor armorItem) {
        String name = RenderBiped.bipedArmorFilenamePrefix[Math.max(0, Math.min(RenderBiped.bipedArmorFilenamePrefix.length - 1, armorItem.renderIndex))];
        String namespace = "minecraft";
        int separator = name.indexOf(':');
        if (separator != -1) {
            namespace = name.substring(0, separator);
            name = name.substring(separator + 1);
        }
        String path = namespace + ":textures/models/armor/" + name + "_layer_1.png";
        return new ResourceLocation(MultiLoaderManager.getModApiBridge().getArmorTexture(stack, path));
    }

    private static GameProfile getSkullProfile(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (stack.getItem() != Items.skull || stack.getItemDamage() != 3 || tag == null) {
            return null;
        }
        if (tag.hasKey("SkullOwner", 10)) {
            return NBTUtil.func_152459_a(tag.getCompoundTag("SkullOwner"));
        }
        if (tag.hasKey("SkullOwner", 8) && !tag.getString("SkullOwner").trim().isEmpty()) {
            String name = tag.getString("SkullOwner");
            return new GameProfile(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8)), name);
        }
        return null;
    }

    private static ResourceLocation loadSkinTexture(GameProfile profile) {
        UUID uuid = profile.getId() != null ? profile.getId() : UUID.nameUUIDFromBytes(("OfflinePlayer:" + profile.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));

        if (SKIN_TEXTURES.containsKey(uuid)) {
            return SKIN_TEXTURES.get(uuid);
        }

        ResourceLocation defaultSkin = AbstractClientPlayer.locationStevePng;
        SKIN_TEXTURES.put(uuid, defaultSkin);

        CompletableFuture.supplyAsync(() -> profile.getProperties().isEmpty() ? VoxelConstants.getMinecraft().func_152347_ac().fillProfileProperties(profile, true) : profile, ForkJoinPool.commonPool()).thenAcceptAsync(profile2 -> {
            SkinManager skinManager = VoxelConstants.getMinecraft().func_152342_ad();
            MinecraftProfileTexture texture = VoxelConstants.getMinecraft().func_152347_ac().getTextures(profile2, false).get(MinecraftProfileTexture.Type.SKIN);
            if (texture != null) {
                SKIN_TEXTURES.put(uuid, skinManager.func_152792_a(texture, MinecraftProfileTexture.Type.SKIN));
            }
        }, Legacy::addScheduledTask);

        return defaultSkin;
    }
}
