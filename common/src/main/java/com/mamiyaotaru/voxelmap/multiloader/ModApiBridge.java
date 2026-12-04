package com.mamiyaotaru.voxelmap.multiloader;

import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;

public interface ModApiBridge {
    default boolean isModEnabled(String modID) {
        return false;
    }

    default String getModLoader() {
        return "unknown";
    }

    default String getModVersion(String modID) {
        return "unknown";
    }

    default String getArmorTexture(ItemStack stack, String defaultTexture) {
        return defaultTexture;
    }

    default List<String> listModResources(String directory) {
        return Collections.emptyList();
    }
}
