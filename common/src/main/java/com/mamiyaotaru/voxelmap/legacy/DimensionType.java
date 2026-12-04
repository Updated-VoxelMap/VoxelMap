package com.mamiyaotaru.voxelmap.legacy;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.DimensionManager;

public final class DimensionType {
    public static final DimensionType OVERWORLD = new DimensionType(0, "overworld");
    public static final DimensionType NETHER = new DimensionType(-1, "the_nether");
    public static final DimensionType THE_END = new DimensionType(1, "the_end");
    private static final Map<Integer, DimensionType> MODDED = new ConcurrentHashMap<>();

    private final int id;
    private final String name;

    private DimensionType(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public static DimensionType of(WorldProvider provider) {
        int id = provider.getDimensionId();
        int providerType = id == 0 || id == -1 || id == 1 ? id : providerType(id);
        if (providerType == 0) {
            return OVERWORLD;
        }
        if (providerType == -1) {
            return NETHER;
        }
        if (providerType == 1) {
            return THE_END;
        }
        return MODDED.computeIfAbsent(providerType, type -> new DimensionType(type, provider.getDimensionName()));
    }

    public static String path(WorldProvider provider) {
        DimensionType type = of(provider);
        int id = provider.getDimensionId();
        if (id == 0 || id == -1 || id == 1) {
            return type.name;
        }
        String name = type.name == null ? "dim" + id : type.name.toLowerCase(Locale.ROOT).replace(' ', '_');
        int sharing = 0;
        for (Integer other : DimensionManager.getStaticDimensionIDs()) {
            if (providerType(other) == type.id) {
                sharing++;
            }
        }
        return sharing > 1 ? name + "_" + id : name;
    }

    private static int providerType(int id) {
        try {
            return DimensionManager.getProviderType(id);
        } catch (RuntimeException e) {
            return id;
        }
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
