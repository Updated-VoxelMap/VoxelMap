package com.mamiyaotaru.voxelmap.util;

import com.google.common.collect.BiMap;
import com.mamiyaotaru.voxelmap.persistent.Flattening;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public class BiomeParser {
    private static final ConcurrentHashMap<Biome, Biome> CANONICAL = new ConcurrentHashMap<>();

    private BiomeParser() {
    }

    public static void parseLine(World world, String line, BiMap<Biome, Integer> map) {
        parseLine(world, line, map, null);
    }

    public static void parseLine(World world, String line, BiMap<Biome, Integer> map, java.util.Map<Integer, Integer> aliases) {
        String[] lineParts = line.split(" ");

        int id = Integer.parseInt(lineParts[0]);
        Biome biome = Biome.getBiome(Flattening.parseBiome(lineParts[1]));
        if (biome != null) {
            Integer existing = aliases == null ? null : map.get(biome);
            if (existing != null && existing != id) {
                aliases.put(id, existing);
            } else {
                map.forcePut(biome, id);
            }
        }
    }

    public static String biomeName(Biome biome) {
        return Flattening.biomeKey(Biome.getIdForBiome(biome));
    }

    public static Biome canonical(Biome biome) {
        Biome canonical = CANONICAL.get(biome);
        if (canonical == null) {
            canonical = Biome.getBiome(Flattening.parseBiome(biomeName(biome)));
            if (canonical == null) {
                canonical = biome;
            }
            CANONICAL.put(biome, canonical);
        }
        return canonical;
    }

    public static void populateLegacyBiomeMap(WorldClient world, BiMap<Biome, Integer> map) {
        for (Biome biome : Biome.REGISTRY) {
            map.forcePut(biome, Biome.getIdForBiome(biome));
        }
    }
}
