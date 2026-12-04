package com.mamiyaotaru.voxelmap.entityrender;

import com.google.common.collect.ImmutableMap;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public final class EntityTypes {
    public static final ResourceLocation PLAYER_ID = new ResourceLocation("minecraft", "player");

    private static final Map<String, String> MODERN_IDS = ImmutableMap.<String, String>builder()
            .put("Item", "item")
            .put("XPOrb", "experience_orb")
            .put("LeashKnot", "leash_knot")
            .put("Painting", "painting")
            .put("Arrow", "arrow")
            .put("Snowball", "snowball")
            .put("Fireball", "fireball")
            .put("SmallFireball", "small_fireball")
            .put("ThrownEnderpearl", "ender_pearl")
            .put("EyeOfEnderSignal", "eye_of_ender")
            .put("ThrownPotion", "potion")
            .put("ThrownExpBottle", "experience_bottle")
            .put("ItemFrame", "item_frame")
            .put("WitherSkull", "wither_skull")
            .put("PrimedTnt", "tnt")
            .put("FallingSand", "falling_block")
            .put("FireworksRocketEntity", "firework_rocket")
            .put("ArmorStand", "armor_stand")
            .put("Boat", "boat")
            .put("MinecartRideable", "minecart")
            .put("MinecartChest", "chest_minecart")
            .put("MinecartFurnace", "furnace_minecart")
            .put("MinecartTNT", "tnt_minecart")
            .put("MinecartHopper", "hopper_minecart")
            .put("MinecartSpawner", "spawner_minecart")
            .put("MinecartCommandBlock", "command_block_minecart")
            .put("Mob", "mob")
            .put("Monster", "monster")
            .put("Creeper", "creeper")
            .put("Skeleton", "skeleton")
            .put("Spider", "spider")
            .put("Giant", "giant")
            .put("Zombie", "zombie")
            .put("Slime", "slime")
            .put("Ghast", "ghast")
            .put("PigZombie", "zombified_piglin")
            .put("Enderman", "enderman")
            .put("CaveSpider", "cave_spider")
            .put("Silverfish", "silverfish")
            .put("Blaze", "blaze")
            .put("LavaSlime", "magma_cube")
            .put("EnderDragon", "ender_dragon")
            .put("WitherBoss", "wither")
            .put("Bat", "bat")
            .put("Witch", "witch")
            .put("Endermite", "endermite")
            .put("Guardian", "guardian")
            .put("Pig", "pig")
            .put("Sheep", "sheep")
            .put("Cow", "cow")
            .put("Chicken", "chicken")
            .put("Squid", "squid")
            .put("Wolf", "wolf")
            .put("MushroomCow", "mooshroom")
            .put("SnowMan", "snow_golem")
            .put("Ozelot", "ocelot")
            .put("VillagerGolem", "iron_golem")
            .put("EntityHorse", "horse")
            .put("Rabbit", "rabbit")
            .put("Villager", "villager")
            .put("EnderCrystal", "end_crystal")
            .build();

    private static final Map<Class<? extends Entity>, String> VARIANT_IDS = ImmutableMap.<Class<? extends Entity>, String>builder()
            .put(WitherSkeleton.class, "wither_skeleton")
            .put(ZombieVillager.class, "zombie_villager")
            .put(ElderGuardian.class, "elder_guardian")
            .put(Donkey.class, "donkey")
            .put(Mule.class, "mule")
            .put(ZombieHorse.class, "zombie_horse")
            .put(SkeletonHorse.class, "skeleton_horse")
            .build();

    private static final Map<Class<? extends Entity>, String> VARIANT_LANG = ImmutableMap.<Class<? extends Entity>, String>builder()
            .put(Donkey.class, "entity.donkey.name")
            .put(Mule.class, "entity.mule.name")
            .put(ZombieHorse.class, "entity.zombiehorse.name")
            .put(SkeletonHorse.class, "entity.skeletonhorse.name")
            .build();

    private EntityTypes() {
    }

    public static Class<? extends Entity> of(Entity entity) {
        if (entity instanceof EntityPlayer) {
            return EntityPlayer.class;
        }
        Class<? extends Entity> type = entity.getClass();
        if (type == EntitySkeleton.class && ((EntitySkeleton) entity).getSkeletonType() == 1) {
            return WitherSkeleton.class;
        }
        if (type == EntityZombie.class && ((EntityZombie) entity).isVillager()) {
            return ZombieVillager.class;
        }
        if (type == EntityGuardian.class && ((EntityGuardian) entity).isElder()) {
            return ElderGuardian.class;
        }
        if (type == EntityHorse.class) {
            switch (((EntityHorse) entity).getHorseType()) {
                case 1:
                    return Donkey.class;
                case 2:
                    return Mule.class;
                case 3:
                    return ZombieHorse.class;
                case 4:
                    return SkeletonHorse.class;
                default:
                    return type;
            }
        }
        return type;
    }

    public static List<Class<? extends Entity>> all() {
        List<Class<? extends Entity>> types = new ArrayList<>(EntityList.classToStringMapping.keySet());
        types.addAll(VARIANT_IDS.keySet());
        return types;
    }

    public static ResourceLocation getKey(Class<? extends Entity> type) {
        if (EntityPlayer.class.isAssignableFrom(type)) {
            return PLAYER_ID;
        }
        String variant = VARIANT_IDS.get(type);
        if (variant != null) {
            return new ResourceLocation("minecraft", variant);
        }
        String name = EntityList.classToStringMapping.get(type);
        if (name == null) {
            return null;
        }
        String modern = MODERN_IDS.get(name);
        if (modern != null) {
            return new ResourceLocation("minecraft", modern);
        }
        int dot = name.indexOf('.');
        String namespace = dot > 0 ? name.substring(0, dot) : "minecraft";
        String path = dot > 0 ? name.substring(dot + 1) : name;
        return new ResourceLocation(namespace.toLowerCase(Locale.ROOT), path.toLowerCase(Locale.ROOT).replace(' ', '_'));
    }

    public static String getDescriptionId(Class<? extends Entity> type) {
        ResourceLocation key = getKey(type);
        if (key == null) {
            return "entity." + type.getName();
        }
        return "entity." + key.getResourceDomain() + "." + key.getResourcePath();
    }

    public static String getDescription(Class<? extends Entity> type) {
        String lang = VARIANT_LANG.get(type);
        if (lang != null) {
            return I18n.format(lang);
        }
        String variant = VARIANT_IDS.get(type);
        if (variant != null) {
            return TextUtils.prettify(variant);
        }
        String name = EntityList.classToStringMapping.get(type);
        if (name == null) {
            return type.getSimpleName();
        }
        return I18n.format("entity." + name + ".name");
    }

    public static Entity create(Class<? extends Entity> type, World world) {
        if (world == null) {
            return null;
        }
        if (type == WitherSkeleton.class) {
            EntitySkeleton skeleton = new EntitySkeleton(world);
            skeleton.setSkeletonType(1);
            return skeleton;
        }
        if (type == ZombieVillager.class) {
            EntityZombie zombie = new EntityZombie(world);
            zombie.setVillager(true);
            return zombie;
        }
        if (type == ElderGuardian.class) {
            EntityGuardian guardian = new EntityGuardian(world);
            guardian.setElder(true);
            return guardian;
        }
        int horseType = type == Donkey.class ? 1 : type == Mule.class ? 2 : type == ZombieHorse.class ? 3 : type == SkeletonHorse.class ? 4 : -1;
        if (horseType >= 0) {
            EntityHorse horse = new EntityHorse(world);
            horse.setHorseType(horseType);
            return horse;
        }
        String name = EntityList.classToStringMapping.get(type);
        return name == null ? null : EntityList.createEntityByName(name, world);
    }

    public static final class WitherSkeleton extends EntitySkeleton {
        private WitherSkeleton(World world) {
            super(world);
        }
    }

    public static final class ZombieVillager extends EntityZombie {
        private ZombieVillager(World world) {
            super(world);
        }
    }

    public static final class ElderGuardian extends EntityGuardian {
        private ElderGuardian(World world) {
            super(world);
        }
    }

    public static final class Donkey extends EntityHorse {
        private Donkey(World world) {
            super(world);
        }
    }

    public static final class Mule extends EntityHorse {
        private Mule(World world) {
            super(world);
        }
    }

    public static final class ZombieHorse extends EntityHorse {
        private ZombieHorse(World world) {
            super(world);
        }
    }

    public static final class SkeletonHorse extends EntityHorse {
        private SkeletonHorse(World world) {
            super(world);
        }
    }
}
