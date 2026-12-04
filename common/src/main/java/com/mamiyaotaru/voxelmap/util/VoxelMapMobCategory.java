package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public enum VoxelMapMobCategory {
    PLAYER,
    HOSTILE,
    NEUTRAL;
//    TAMEABLE,

    public static VoxelMapMobCategory forEntity(Entity entity) {
        if (isPlayer(entity)) {
            return PLAYER;
        } else if (isHostile(entity)) {
            return HOSTILE;
        } else {
            return NEUTRAL;
        }
    }

    public static VoxelMapMobCategory forEntityType(EntityType<?> entityType) {
        if (entityType == EntityType.PLAYER) {
            return PLAYER;
        } else if (entityType.getCategory() == MobCategory.MONSTER) {
            return HOSTILE;
        } else {
            return NEUTRAL;
        }
    }

    public static boolean isHostile(Entity entity) {
        if (entity instanceof Enemy) {
            return true;
        } else if (entity instanceof Rabbit rabbit) {
            return rabbit.getRabbitType() == Rabbit.TYPE_EVIL;
        } else if (entity instanceof NeutralMob neutralMob) {
            if (neutralMob.getPersistentAngerTarget() != null) {
                return neutralMob.getPersistentAngerTarget().equals(VoxelConstants.getPlayer().getUUID());
            }
        }

        return false;
    }

    public static boolean isOwnable(Entity entity) {
        return entity instanceof OwnableEntity;
    }

    public static boolean isPlayer(Entity entity) {
        return entity instanceof Player;
    }

    public static boolean isNeutral(Entity entity) {
        return !isPlayer(entity) && !isHostile(entity);
    }
}
