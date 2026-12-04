package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.google.common.collect.BiMap;
import com.mamiyaotaru.voxelmap.persistent.Flattening;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class BiomeParser {
    private static final ConcurrentHashMap<BiomeGenBase, BiomeGenBase> CANONICAL = new ConcurrentHashMap<>();

    private BiomeParser() {
    }

    public static void parseLine(World world, String line, BiMap<BiomeGenBase, Integer> map) {
        parseLine(world, line, map, null);
    }

    public static void parseLine(World world, String line, BiMap<BiomeGenBase, Integer> map, java.util.Map<Integer, Integer> aliases) {
        String[] lineParts = line.split(" ");

        int id = Integer.parseInt(lineParts[0]);
        BiomeGenBase biome = BiomeGenBase.getBiome(Flattening.parseBiome(lineParts[1]));
        if (biome != null) {
            Integer existing = aliases == null ? null : map.get(biome);
            if (existing != null && existing != id) {
                aliases.put(id, existing);
            } else {
                map.forcePut(biome, id);
            }
        }
    }

    public static String biomeName(BiomeGenBase biome) {
        return Flattening.biomeKey(biome.biomeID);
    }

    public static BiomeGenBase canonical(BiomeGenBase biome) {
        BiomeGenBase canonical = CANONICAL.get(biome);
        if (canonical == null) {
            canonical = BiomeGenBase.getBiome(Flattening.parseBiome(biomeName(biome)));
            if (canonical == null) {
                canonical = biome;
            }
            CANONICAL.put(biome, canonical);
        }
        return canonical;
    }

    public static void populateLegacyBiomeMap(WorldClient world, BiMap<BiomeGenBase, Integer> map) {
        for (BiomeGenBase biome : Legacy.biomes()) {
            map.forcePut(biome, biome.biomeID);
        }
    }
}
