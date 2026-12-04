package com.mamiyaotaru.voxelmap.util;

import com.google.common.collect.BiMap;
import com.mamiyaotaru.voxelmap.persistent.Flattening;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import org.jetbrains.annotations.Nullable;

public final class BlockStateParser {
    private static final String LEGACY_GRASS = "minecraft:grass";
    private static final String MODERN_GRASS = "minecraft:short_grass";
    private static final ConcurrentHashMap<IBlockState, IBlockState> CANONICAL = new ConcurrentHashMap<>();

    private BlockStateParser() {}

    public static String modernName(String name) {
        return LEGACY_GRASS.equals(name) ? MODERN_GRASS : name;
    }

    public static String modernStateString(String stateString) {
        return stateString.replace("{" + LEGACY_GRASS + "}", "{" + MODERN_GRASS + "}");
    }

    public static String stateString(IBlockState state) {
        Block block = state.getBlock();
        int meta;
        try {
            meta = block.getMetaFromState(state);
        } catch (RuntimeException e) {
            meta = 0;
        }
        return Flattening.stateKey(Block.getIdFromBlock(block) << 4 | meta & 15);
    }

    public static IBlockState canonical(IBlockState state) {
        IBlockState canonical = CANONICAL.get(state);
        if (canonical == null) {
            canonical = parseStateString(stateString(state));
            if (canonical == null) {
                canonical = state;
            }
            CANONICAL.put(state, canonical);
        }
        return canonical;
    }

    public static void parseLine(String line, BiMap<IBlockState, Integer> map) {
        parseLine(line, map, null);
    }

    public static void parseLine(String line, BiMap<IBlockState, Integer> map, java.util.Map<Integer, Integer> aliases) {
        String[] lineParts = line.split(" ");

        int id = Integer.parseInt(lineParts[0]);
        IBlockState blockState = parseStateString(lineParts[1]);

        if (blockState != null) {
            Integer existing = aliases == null ? null : map.get(blockState);
            if (existing != null && existing != id) {
                aliases.put(id, existing);
            } else {
                map.forcePut(blockState, id);
            }
        }
    }

    @Nullable
    private static IBlockState parseStateString(String stateString) {
        int legacy = Flattening.parseStateKey(stateString);
        Block block = Block.getBlockById(legacy >> 4);
        if (block == null || block == Blocks.AIR && legacy != 0) {
            return null;
        }
        try {
            return block.getStateFromMeta(legacy & 15);
        } catch (RuntimeException e) {
            return block.getDefaultState();
        }
    }
}
