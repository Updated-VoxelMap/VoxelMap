package com.mamiyaotaru.voxelmap.entityrender;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityRegistry;

public final class EntityTypes {
    public static final ResourceLocation PLAYER_ID = new ResourceLocation("minecraft", "player");

    private static final Map<String, String> MODERN_IDS = ImmutableMap.<String, String>builder()
            .put("minecraft:zombie_pigman", "minecraft:zombified_piglin")
            .put("minecraft:villager_golem", "minecraft:iron_golem")
            .put("minecraft:snowman", "minecraft:snow_golem")
            .put("minecraft:evocation_illager", "minecraft:evoker")
            .put("minecraft:vindication_illager", "minecraft:vindicator")
            .put("minecraft:illusion_illager", "minecraft:illusioner")
            .build();

    private EntityTypes() {
    }

    public static Class<? extends Entity> of(Entity entity) {
        return entity instanceof EntityPlayer ? EntityPlayer.class : entity.getClass();
    }

    public static ResourceLocation modernId(ResourceLocation legacyId) {
        String modern = MODERN_IDS.get(legacyId.toString());
        return modern == null ? legacyId : new ResourceLocation(modern);
    }

    public static ResourceLocation getKey(Class<? extends Entity> type) {
        if (EntityPlayer.class.isAssignableFrom(type)) {
            return PLAYER_ID;
        }
        ResourceLocation key = EntityList.getKey(type);
        return key == null ? null : modernId(key);
    }

    public static String getDescriptionId(Class<? extends Entity> type) {
        ResourceLocation key = getKey(type);
        if (key == null) {
            return "entity." + type.getName();
        }
        return "entity." + key.getNamespace() + "." + key.getPath();
    }

    public static String getDescription(Class<? extends Entity> type) {
        EntityEntry entry = EntityRegistry.getEntry(type);
        if (entry == null) {
            return type.getSimpleName();
        }
        return I18n.format("entity." + entry.getName() + ".name");
    }

    public static Entity create(Class<? extends Entity> type, World world) {
        EntityEntry entry = EntityRegistry.getEntry(type);
        return entry == null || world == null ? null : entry.newInstance(world);
    }
}
