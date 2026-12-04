package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.block.Block;
import net.minecraft.world.biome.BiomeGenBase;

public final class Flattening {
    private static final String[][] BLOCK_KEYWORDS = {
            { "deepslate", "minecraft:cobblestone" }, { "tuff", "minecraft:stone" }, { "calcite", "minecraft:diorite" }, { "dripstone", "minecraft:hardened_clay" },
            { "basalt", "minecraft:stone" }, { "blackstone", "minecraft:cobblestone" }, { "copper", "minecraft:hardened_clay" }, { "amethyst", "minecraft:purple_wool" },
            { "mud", "minecraft:dirt" }, { "rooted_dirt", "minecraft:dirt" }, { "moss", "minecraft:grass_block" }, { "azalea", "minecraft:oak_leaves" },
            { "mangrove_leaves", "minecraft:jungle_leaves" }, { "cherry_leaves", "minecraft:pink_wool" }, { "leaves", "minecraft:oak_leaves" },
            { "mangrove", "minecraft:jungle_log" }, { "cherry", "minecraft:birch_log" }, { "bamboo", "minecraft:sugar_cane" }, { "crimson", "minecraft:netherrack" },
            { "warped", "minecraft:mycelium" }, { "nylium", "minecraft:netherrack" }, { "shroomlight", "minecraft:glowstone" }, { "sculk", "minecraft:obsidian" },
            { "kelp", "minecraft:water" }, { "seagrass", "minecraft:water" }, { "coral", "minecraft:pink_wool" }, { "prismarine", "minecraft:diamond_ore" },
            { "terracotta", "minecraft:terracotta" }, { "concrete_powder", "minecraft:sand" }, { "concrete", "minecraft:white_wool" },
            { "_log", "minecraft:oak_log" }, { "_wood", "minecraft:oak_log" }, { "stem", "minecraft:oak_log" }, { "hyphae", "minecraft:oak_log" },
            { "planks", "minecraft:oak_planks" }, { "sandstone", "minecraft:sandstone" }, { "snow", "minecraft:snow_block" }, { "ice", "minecraft:ice" },
            { "grass", "minecraft:short_grass" }, { "fern", "minecraft:fern" }, { "flower", "minecraft:dandelion" }, { "glass", "minecraft:glass" },
            { "brick", "minecraft:stone_bricks" }, { "ore", "minecraft:stone" }, { "lava", "minecraft:lava" }, { "water", "minecraft:water" }, { "sand", "minecraft:sand" },
            { "gravel", "minecraft:gravel" }, { "clay", "minecraft:clay" }, { "dirt", "minecraft:dirt" }, { "stone", "minecraft:stone" } };
    private static final String[][] BIOME_KEYWORDS = {
            { "deep_", "24" }, { "ocean", "0" }, { "river", "7" }, { "beach", "16" }, { "shore", "25" }, { "desert", "2" }, { "bamboo", "21" }, { "jungle", "21" },
            { "mangrove", "6" }, { "swamp", "6" }, { "savanna", "35" }, { "badlands", "37" }, { "snowy_taiga", "30" }, { "taiga", "5" }, { "birch", "27" },
            { "dark_forest", "29" }, { "cherry", "4" }, { "grove", "30" }, { "meadow", "1" }, { "forest", "4" }, { "plains", "1" }, { "ice", "12" },
            { "frozen", "12" }, { "snowy", "12" }, { "peaks", "3" }, { "slopes", "12" }, { "mushroom", "14" }, { "nether", "8" }, { "basalt", "8" },
            { "crimson", "8" }, { "warped", "8" }, { "soul", "8" }, { "end", "9" }, { "void", "9" }, { "windswept", "3" }, { "hills", "3" }, { "caves", "1" },
            { "deep_dark", "1" } };
    private static Map<Integer, String> toModern;
    private static Map<String, Integer> exact;
    private static Map<String, Integer> byName;
    private static Map<Integer, String> biomeToModern;
    private static Map<String, Integer> biomeFromModern;

    private Flattening() {
    }

    private static final int LAST_VANILLA_ID = 255;

    private static synchronized void load() {
        if (toModern != null) {
            return;
        }
        Map<Integer, String> forward = new HashMap<>();
        Map<String, Integer> exactMap = new HashMap<>();
        Map<String, Integer> nameMap = new HashMap<>();
        for (String line : lines("blocks.txt")) {
            int eq = line.indexOf('=');
            int colon = line.indexOf(':');
            int id = Integer.parseInt(line.substring(0, colon));
            int meta = Integer.parseInt(line.substring(colon + 1, eq));
            if (id > LAST_VANILLA_ID) {
                continue;
            }
            String state = line.substring(eq + 1);
            int key = id << 4 | meta;
            forward.put(key, state);
            if (id == 9 || id == 11) {
                exactMap.put(normalize(state), key);
                nameMap.put(name(state), key);
            } else {
                exactMap.putIfAbsent(normalize(state), key);
                nameMap.putIfAbsent(name(state), key);
            }
        }
        Map<Integer, String> biomeForward = new HashMap<>();
        Map<String, Integer> biomeReverse = new HashMap<>();
        for (String line : lines("biomes.txt")) {
            int eq = line.indexOf('=');
            int id = Integer.parseInt(line.substring(0, eq));
            String name = line.substring(eq + 1);
            biomeForward.put(id, name);
            if (BiomeGenBase.getBiome(id) != null) {
                biomeReverse.putIfAbsent(name, id);
            }
        }
        toModern = forward;
        exact = exactMap;
        byName = nameMap;
        biomeToModern = biomeForward;
        biomeFromModern = biomeReverse;
    }

    private static Iterable<String> lines(String file) {
        java.util.List<String> out = new java.util.ArrayList<>();
        try (InputStream in = Flattening.class.getResourceAsStream("/assets/voxelmap/flattening/" + file); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty() && !line.startsWith("#")) {
                    out.add(line);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Missing flattening table " + file, e);
        }
        return out;
    }

    private static String name(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    private static String normalize(String state) {
        int bracket = state.indexOf('[');
        if (bracket < 0) {
            return state;
        }
        String props = state.substring(bracket + 1, state.endsWith("]") ? state.length() - 1 : state.length());
        Map<String, String> sorted = new TreeMap<>();
        for (String pair : props.split(",")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                sorted.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
            }
        }
        StringBuilder sb = new StringBuilder(state.substring(0, bracket));
        if (!sorted.isEmpty()) {
            sb.append('[');
            boolean first = true;
            for (Map.Entry<String, String> e : sorted.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(e.getKey()).append('=').append(e.getValue());
            }
            sb.append(']');
        }
        return sb.toString();
    }

    public static String stateKey(int state) {
        load();
        String modern = toModern.get(state);
        Object registryName = Block.blockRegistry.getNameForObject(Block.getBlockById(state >> 4));
        if (modern != null && registryName != null && registryName.toString().startsWith("minecraft:")) {
            int bracket = modern.indexOf('[');
            return bracket < 0 ? "Block{" + modern + "}" : "Block{" + modern.substring(0, bracket) + "}" + modern.substring(bracket);
        }
        Block block = Block.getBlockById(state >> 4);
        Object name = Block.blockRegistry.getNameForObject(block);
        return "Block{" + (name == null ? "minecraft:air" : name) + "}[meta=" + (state & 15) + "]";
    }

    public static int parseStateKey(String key) {
        load();
        String text = key.trim();
        int open = text.indexOf('{');
        int close = text.indexOf('}');
        String name = open >= 0 && close > open ? text.substring(open + 1, close) : name(text);
        if (!name.contains(":")) {
            name = "minecraft:" + name;
        }
        int bracket = text.indexOf('[', Math.max(0, close));
        String props = bracket >= 0 ? text.substring(bracket) : "";
        if (props.startsWith("[meta=")) {
            Object block = Block.blockRegistry.getObject(new net.minecraft.util.ResourceLocation(name));
            if (block instanceof Block b && b != net.minecraft.init.Blocks.air) {
                int meta = 0;
                try {
                    meta = Integer.parseInt(props.substring(6, props.indexOf(']')));
                } catch (RuntimeException ignored) {
                }
                return Block.getIdFromBlock(b) << 4 | (meta & 15);
            }
        }
        Integer state = exact.get(normalize(name + props));
        if (state == null) {
            state = byName.get(name);
        }
        if (state != null && state >> 4 != 0 && Block.getBlockById(state >> 4) == net.minecraft.init.Blocks.air) {
            state = null;
        }
        if (state == null) {
            Object block = Block.blockRegistry.getObject(new net.minecraft.util.ResourceLocation(name));
            if (block instanceof Block b && b != net.minecraft.init.Blocks.air) {
                return Block.getIdFromBlock(b) << 4;
            }
            String path = name.substring(name.indexOf(':') + 1);
            for (String[] rule : BLOCK_KEYWORDS) {
                if (path.contains(rule[0])) {
                    String target = rule[1];
                    java.util.regex.Matcher dye = java.util.regex.Pattern.compile("^(white|orange|magenta|light_blue|yellow|lime|pink|gray|light_gray|cyan|purple|blue|brown|green|red|black)_").matcher(path);
                    if (target.endsWith("_wool") && dye.find()) {
                        target = "minecraft:" + dye.group(1) + "_wool";
                    }
                    state = byName.get(target);
                    if (state == null) {
                        state = byName.get(rule[1]);
                    }
                    if (state != null) {
                        break;
                    }
                }
            }
        }
        if (state == null) {
            return name.equals("minecraft:air") || name.endsWith("_air") ? 0 : 1 << 4;
        }
        return state;
    }

    public static String biomeKey(int id) {
        load();
        BiomeGenBase biome = id < 0 || id > 255 ? null : BiomeGenBase.getBiome(id);
        if (biome != null && !isVanilla(biome)) {
            return moddedBiomeName(biome);
        }
        String name = biomeToModern.get(id);
        if (name != null) {
            return name;
        }
        return biome == null ? "minecraft:plains" : moddedBiomeName(biome);
    }

    private static boolean isVanilla(BiomeGenBase biome) {
        return biome.getClass().getName().startsWith("net.minecraft.");
    }

    private static String moddedBiomeName(BiomeGenBase biome) {
        String name = biome.biomeName == null ? "biome_" + biome.biomeID : biome.biomeName;
        return "minecraft:" + name.toLowerCase(Locale.ROOT).trim().replace(' ', '_').replaceAll("[^a-z0-9_./-]", "");
    }

    public static int parseBiome(String key) {
        load();
        String name = key.trim().contains(":") ? key.trim() : "minecraft:" + key.trim();
        Integer id = biomeFromModern.get(name);
        if (id != null) {
            return id;
        }
        for (BiomeGenBase biome : Legacy.biomes()) {
            if (!isVanilla(biome) && moddedBiomeName(biome).equals(name)) {
                return biome.biomeID;
            }
        }
        String path = name.substring(name.indexOf(':') + 1);
        for (String[] rule : BIOME_KEYWORDS) {
            if (path.contains(rule[0])) {
                return Integer.parseInt(rule[1]);
            }
        }
        return 1;
    }
}
