package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.multiloader.ModApiBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.fml.ModList;

public class ForgeModApiBridge implements ModApiBridge {
    @Override
    public boolean isModEnabled(String modID) {
        return ModList.get().isLoaded(modID);
    }

    @Override
    public Biome.ClimateSettings getBiomeClimateSettings(Biome biome) {
        return biome.getModifiedClimateSettings();
    }

    @Override
    public String getModLoader() {
        return "forge";
    }

    @Override
    public String getArmorTexture(ItemStack stack, String defaultTexture) {
        try {
            String texture = stack.getItem().getArmorTexture(stack, Minecraft.getInstance().player, EquipmentSlot.HEAD, null);
            return texture != null ? texture : defaultTexture;
        } catch (RuntimeException e) {
            return defaultTexture;
        }
    }

    @Override
    public String getModVersion(String modID) {
        return ModList.get().getModContainerById(modID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }
}
