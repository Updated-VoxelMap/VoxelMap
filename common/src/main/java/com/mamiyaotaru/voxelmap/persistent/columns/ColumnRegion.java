package com.mamiyaotaru.voxelmap.persistent.columns;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mamiyaotaru.voxelmap.persistent.ThreadManager;
import com.mamiyaotaru.voxelmap.util.BlockStateParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ColumnRegion {
    public static final byte[] MAGIC = { 'V', 'M', '3', 'D' };
    public static final int VERSION = 2;
    private static final int MAX_HEIGHT = 4096;

    private final RegionPalette palette;
    private final ColumnChunk[] chunks = new ColumnChunk[256];
    private BlockState[] blockStates = new BlockState[0];

    public ColumnRegion() {
        this(new RegionPalette());
    }

    private ColumnRegion(RegionPalette palette) {
        this.palette = palette;
    }

    public static String fileName(int regionX, int regionZ) {
        return regionX + "," + regionZ + ".v3d";
    }

    public RegionPalette palette() {
        return this.palette;
    }

    public synchronized boolean putChunk(int chunkX, int chunkZ, ColumnChunk chunk) {
        ColumnChunk old = this.chunks[index(chunkX, chunkZ)];
        this.chunks[index(chunkX, chunkZ)] = chunk;
        return old == null || !Arrays.equals(old.payload(), chunk.payload());
    }

    public synchronized ColumnChunk getChunk(int chunkX, int chunkZ) {
        return this.chunks[index(chunkX, chunkZ)];
    }

    public synchronized BlockState blockState(int id) {
        if (id <= 0 || id >= this.palette.size()) {
            return Blocks.AIR.defaultBlockState();
        }
        if (id >= this.blockStates.length) {
            this.blockStates = Arrays.copyOf(this.blockStates, this.palette.size());
        }
        BlockState state = this.blockStates[id];
        if (state == null) {
            BiMap<BlockState, Integer> parsed = HashBiMap.create(1);
            BlockStateParser.parseLine(id + " " + this.palette.name(id), parsed);
            state = parsed.inverse().get(id);
            if (state == null) {
                state = Blocks.AIR.defaultBlockState();
            }
            this.blockStates[id] = state;
        }
        return state;
    }

    public synchronized void save(Path path) throws IOException {
        ThreadManager.writeAtomically(path, this.toBytes());
    }

    public static ColumnRegion load(Path path) throws IOException {
        return fromBytes(Files.readAllBytes(path));
    }

    synchronized byte[] toBytes() {
        ByteArrayOutputStream body = new ByteArrayOutputStream(64 * 1024);
        List<String> names = this.palette.names();
        VarInt.write(body, names.size());
        for (String name : names) {
            byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
            VarInt.write(body, bytes.length);
            body.write(bytes, 0, bytes.length);
        }
        for (ColumnChunk chunk : this.chunks) {
            if (chunk == null) {
                VarInt.write(body, 0);
            } else {
                VarInt.write(body, chunk.maxY() - chunk.minY() + 1);
                VarInt.writeSigned(body, chunk.minY());
            }
        }
        byte[] encoded = ColumnCodec.encode(this.chunks, names.size());
        body.write(encoded, 0, encoded.length);

        ByteArrayOutputStream out = new ByteArrayOutputStream(body.size() / 4 + 64);
        out.write(MAGIC, 0, MAGIC.length);
        out.write(VERSION);
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(body.toByteArray());
            deflater.finish();
            byte[] buffer = new byte[8192];
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer));
            }
        } finally {
            deflater.end();
        }
        return out.toByteArray();
    }

    static ColumnRegion fromBytes(byte[] data) throws IOException {
        if (data.length < MAGIC.length + 1 || !ByteBuffer.wrap(data, 0, MAGIC.length).equals(ByteBuffer.wrap(MAGIC))) {
            throw new IOException("Not a VM3D column region");
        }
        int version = data[MAGIC.length] & 0xFF;
        if (version != 1 && version != VERSION) {
            throw new IOException("Unsupported VM3D version " + version);
        }
        byte[] body = inflate(data, MAGIC.length + 1);
        try {
            VarInt.Reader reader = new VarInt.Reader(body, 0);
            int paletteSize = reader.read();
            List<String> names = new ArrayList<>(paletteSize);
            for (int i = 0; i < paletteSize; i++) {
                int length = reader.read();
                names.add(new String(body, reader.pos(), length, StandardCharsets.UTF_8));
                reader.skip(length);
            }
            ColumnRegion region = new ColumnRegion(new RegionPalette(names));
            if (version == VERSION) {
                int[] minYs = new int[256];
                int[] heights = new int[256];
                for (int i = 0; i < 256; i++) {
                    heights[i] = reader.read();
                    if (heights[i] > MAX_HEIGHT) {
                        throw new IOException("Corrupt VM3D chunk height " + heights[i]);
                    }
                    if (heights[i] > 0) {
                        minYs[i] = reader.readSigned();
                    }
                }
                System.arraycopy(ColumnCodec.decode(body, reader.pos(), paletteSize, minYs, heights), 0, region.chunks, 0, 256);
                return region;
            }
            int[] offsets = new int[256];
            int[] lengths = new int[256];
            for (int i = 0; i < 256; i++) {
                offsets[i] = reader.read();
                lengths[i] = reader.read();
            }
            int payloadStart = reader.pos();
            for (int i = 0; i < 256; i++) {
                if (lengths[i] > 0) {
                    int start = payloadStart + offsets[i];
                    region.chunks[i] = new ColumnChunk(Arrays.copyOfRange(body, start, start + lengths[i]));
                }
            }
            return region;
        } catch (RuntimeException e) {
            throw new IOException("Corrupt VM3D column region", e);
        }
    }

    private static byte[] inflate(byte[] data, int start) throws IOException {
        Inflater inflater = new Inflater();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(data.length * 4)) {
            inflater.setInput(data, start, data.length - start);
            byte[] buffer = new byte[8192];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new IOException("Truncated VM3D column region");
                }
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        } catch (DataFormatException e) {
            throw new IOException("Corrupt VM3D column region", e);
        } finally {
            inflater.end();
        }
    }

    private static int index(int chunkX, int chunkZ) {
        return (chunkZ & 15) * 16 + (chunkX & 15);
    }
}
