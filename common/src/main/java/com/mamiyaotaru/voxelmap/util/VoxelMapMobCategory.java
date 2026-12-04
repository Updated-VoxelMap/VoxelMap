package com.mamiyaotaru.voxelmap.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;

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

    public static VoxelMapMobCategory forEntityType(Class<? extends Entity> entityType) {
        if (EntityPlayer.class.isAssignableFrom(entityType)) {
            return PLAYER;
        } else if (IMob.class.isAssignableFrom(entityType)) {
            return HOSTILE;
        } else {
            return NEUTRAL;
        }
    }

    public static boolean isHostile(Entity entity) {
        if (entity instanceof IMob) {
            return true;
        } else if (entity instanceof EntityRabbit rabbit) {
            return rabbit.getRabbitType() == 99;
        }

        return false;
    }

    public static boolean isOwnable(Entity entity) {
        return entity instanceof EntityTameable;
    }

    public static boolean isPlayer(Entity entity) {
        return entity instanceof EntityPlayer;
    }

    public static boolean isNeutral(Entity entity) {
        return !isPlayer(entity) && !isHostile(entity);
    }
}
