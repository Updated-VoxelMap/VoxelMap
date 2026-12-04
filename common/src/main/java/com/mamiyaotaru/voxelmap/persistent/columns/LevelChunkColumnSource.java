package com.mamiyaotaru.voxelmap.persistent.columns;

import com.mamiyaotaru.voxelmap.util.BlockStateParser;
import net.minecraft.world.level.EmptyBlockGetter;

import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;

public final class LevelChunkColumnSource implements ColumnSource {
    public static final Set<String> STRIPPED_PROPERTIES = Set.of("distance", "persistent", "power", "snowy", "note", "instrument", "powered");

    private final Level level;
    private final LevelChunk[] chunks = new LevelChunk[5];
    private final int baseX;
    private final int baseZ;
    private final RegionPalette palette;
    private final Map<BlockState, Integer> ids = new IdentityHashMap<>();
    private final BitSet opaque = new BitSet();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LevelChunkColumnSource(Level level, LevelChunk chunk, NeighbourLookup neighbours, RegionPalette palette) {
        this.level = level;
        this.palette = palette;
        this.baseX = chunk.getPos().getMinBlockX();
        this.baseZ = chunk.getPos().getMinBlockZ();
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        this.chunks[0] = chunk;
        this.chunks[1] = neighbours.get(chunkX - 1, chunkZ);
        this.chunks[2] = neighbours.get(chunkX + 1, chunkZ);
        this.chunks[3] = neighbours.get(chunkX, chunkZ - 1);
        this.chunks[4] = neighbours.get(chunkX, chunkZ + 1);
    }

    public static ColumnChunk encode(Level level, LevelChunk chunk, NeighbourLookup neighbours, ColumnRegion region) {
        return ColumnEncoder.encode(new LevelChunkColumnSource(level, chunk, neighbours, region.palette()), region.palette(), dimension(level));
    }

    public static ColumnDimension dimension(Level level) {
        if (level.dimension() == Level.NETHER) {
            return ColumnDimension.NETHER;
        }
        if (level.dimension() == Level.END) {
            return ColumnDimension.END;
        }
        return ColumnDimension.OVERWORLD;
    }

    public static String stateName(BlockState state) {
        String name = BlockStateParser.modernName(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        String properties = state.getValues().entrySet().stream()
                .filter(entry -> !STRIPPED_PROPERTIES.contains(entry.getKey().getName()))
                .map(entry -> entry.getKey().getName() + "=" + valueName(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(","));
        return properties.isEmpty() ? name : name + "[" + properties + "]";
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String valueName(Property<T> property, Comparable<?> value) {
        return property.getName((T) value);
    }

    @Override
    public int minY() {
        return this.level.getMinBuildHeight();
    }

    @Override
    public int maxY() {
        return (this.level.getMaxBuildHeight() - 1);
    }

    @Override
    public int stateId(int localX, int y, int localZ) {
        LevelChunk chunk = this.chunks[localX < 0 ? 1 : localX > 15 ? 2 : localZ < 0 ? 3 : localZ > 15 ? 4 : 0];
        if (chunk == null) {
            return MISSING;
        }
        BlockState state = chunk.getBlockState(this.pos.set(this.baseX + localX, y, this.baseZ + localZ));
        Integer id = this.ids.get(state);
        if (id == null) {
            id = state.isAir() ? 0 : this.palette.idFor(stateName(state));
            this.ids.put(state, id);
            if (state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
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
        int sky = this.level.getBrightness(LightLayer.SKY, this.pos);
        int block = this.level.getBrightness(LightLayer.BLOCK, this.pos);
        return (sky & 0xF) << 4 | (block & 0xF);
    }

    @FunctionalInterface
    public interface NeighbourLookup {
        LevelChunk get(int chunkX, int chunkZ);
    }
}
