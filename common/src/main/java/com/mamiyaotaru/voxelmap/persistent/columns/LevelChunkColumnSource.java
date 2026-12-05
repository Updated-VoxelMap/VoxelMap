package com.mamiyaotaru.voxelmap.persistent.columns;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import com.google.common.collect.ImmutableSet;
import com.mamiyaotaru.voxelmap.util.BlockStateParser;
import java.util.Arrays;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.block.material.Material;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;
import com.mamiyaotaru.voxelmap.legacy.BlockPos;
import com.mamiyaotaru.voxelmap.legacy.DimensionType;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public final class LevelChunkColumnSource implements ColumnSource {
    public static final Set<String> STRIPPED_PROPERTIES = ImmutableSet.of("distance", "persistent", "power", "snowy", "note", "instrument", "powered");

    private final World level;
    private final Chunk[] chunks = new Chunk[5];
    private final int baseX;
    private final int baseZ;
    private final RegionPalette palette;
    private final boolean overworld;
    private final Map<IBlockState, Integer> ids = new IdentityHashMap<>();
    private final BitSet opaque = new BitSet();
    private final MutableBlockPos pos = new MutableBlockPos(0, 0, 0);

    public LevelChunkColumnSource(World level, Chunk chunk, NeighbourLookup neighbours, RegionPalette palette) {
        this.level = level;
        this.palette = palette;
        this.overworld = dimension(level) == ColumnDimension.OVERWORLD;
        this.baseX = chunk.xPosition << 4;
        this.baseZ = chunk.zPosition << 4;
        int chunkX = chunk.getChunkCoordIntPair().chunkXPos;
        int chunkZ = chunk.getChunkCoordIntPair().chunkZPos;
        this.chunks[0] = chunk;
        this.chunks[1] = neighbours.get(chunkX - 1, chunkZ);
        this.chunks[2] = neighbours.get(chunkX + 1, chunkZ);
        this.chunks[3] = neighbours.get(chunkX, chunkZ - 1);
        this.chunks[4] = neighbours.get(chunkX, chunkZ + 1);
    }

    public static ColumnChunk encode(World level, Chunk chunk, NeighbourLookup neighbours, ColumnRegion region) {
        return ColumnEncoder.encode(new LevelChunkColumnSource(level, chunk, neighbours, region.palette()), region.palette(), dimension(level));
    }

    public static ColumnDimension dimension(World level) {
        if (DimensionType.of(level.provider) == DimensionType.NETHER) {
            return ColumnDimension.NETHER;
        }
        if (DimensionType.of(level.provider) == DimensionType.THE_END) {
            return ColumnDimension.END;
        }
        return ColumnDimension.OVERWORLD;
    }

    public static String stateName(IBlockState state) {
        String key = BlockStateParser.stateString(state);
        int close = key.indexOf('}');
        String name = BlockStateParser.modernName(key.substring(key.indexOf('{') + 1, close));
        String values = key.substring(close + 1);
        if (values.length() < 2) {
            return name;
        }
        String properties = Arrays.stream(values.substring(1, values.length() - 1).split(","))
                .filter(entry -> !STRIPPED_PROPERTIES.contains(entry.substring(0, Math.max(0, entry.indexOf('=')))))
                .collect(Collectors.joining(","));
        return properties.isEmpty() ? name : name + "[" + properties + "]";
    }

    @Override
    public int minY() {
        return 0;
    }

    @Override
    public int maxY() {
        return (256 - 1);
    }

    @Override
    public int stateId(int localX, int y, int localZ) {
        Chunk chunk = this.chunks[localX < 0 ? 1 : localX > 15 ? 2 : localZ < 0 ? 3 : localZ > 15 ? 4 : 0];
        if (chunk == null) {
            return MISSING;
        }
        IBlockState state = Legacy.getBlockState(chunk, this.pos.set(this.baseX + localX, y, this.baseZ + localZ));
        Integer id = this.ids.get(state);
        if (id == null) {
            id = state.getBlock().getMaterial() == Material.air ? 0 : this.palette.idFor(stateName(state));
            this.ids.put(state, id);
            if (state.getBlock().isOpaqueCube()) {
                this.opaque.set(id);
            }
        }
        return id;
    }

    @Override
    public boolean isOpaqueFull(int stateId) {
        return stateId >= 0 && this.opaque.get(stateId);
    }

    @Override
    public int light(int localX, int y, int localZ) {
        this.pos.set(this.baseX + localX, y, this.baseZ + localZ);
        int sky = Legacy.getLight(this.level, EnumSkyBlock.Sky, this.pos);
        if (sky < 15 && this.overworld && this.level.canBlockSeeTheSky(this.pos.getX(), this.pos.getY(), this.pos.getZ())) {
            sky = 15;
        }
        int block = Legacy.getLight(this.level, EnumSkyBlock.Block, this.pos);
        return (sky & 0xF) << 4 | (block & 0xF);
    }

    @FunctionalInterface
    public interface NeighbourLookup {
        Chunk get(int chunkX, int chunkZ);
    }
}
