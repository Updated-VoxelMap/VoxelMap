package com.mamiyaotaru.voxelmap.persistent.columns;

import java.io.ByteArrayOutputStream;

public final class ColumnEncoder {
    private static final int SIDE = 18;

    private ColumnEncoder() {
    }

    public static ColumnChunk encode(ColumnSource source, RegionPalette palette, ColumnDimension dimension) {
        int minY = source.minY();
        int maxY = source.maxY();
        int height = maxY - minY + 1;
        int[] ids = new int[SIDE * SIDE * height];
        boolean[] opaque = new boolean[ids.length];
        for (int z = -1; z <= 16; z++) {
            for (int x = -1; x <= 16; x++) {
                boolean outsideX = x < 0 || x > 15;
                boolean outsideZ = z < 0 || z > 15;
                if (outsideX && outsideZ) {
                    continue;
                }
                int base = index(x, z, height);
                for (int y = 0; y < height; y++) {
                    int id = source.stateId(x, minY + y, z);
                    ids[base + y] = id;
                    opaque[base + y] = id != ColumnSource.MISSING && source.isOpaqueFull(id);
                }
            }
        }

        int fillerHigh = palette.idFor(dimension.filler(0));
        int fillerLow = palette.idFor(dimension.filler(-1));
        ByteArrayOutputStream columns = new ByteArrayOutputStream(4096);
        ByteArrayOutputStream runs = new ByteArrayOutputStream(256);
        int[] offsets = new int[256];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                offsets[z * 16 + x] = columns.size();
                runs.reset();
                int base = index(x, z, height);
                int runCount = 0;
                int runId = -1;
                int runTop = maxY;
                int runLength = 0;
                for (int y = height - 1; y >= 0; y--) {
                    int id = Math.max(ids[base + y], 0);
                    if (isHidden(opaque, x, y, z, height)) {
                        id = minY + y >= 0 ? fillerHigh : fillerLow;
                    }
                    if (id == runId) {
                        runLength++;
                        continue;
                    }
                    if (runLength > 0) {
                        writeRun(runs, source, x, z, runId, runTop, runLength);
                        runCount++;
                    }
                    runId = id;
                    runTop = minY + y;
                    runLength = 1;
                }
                if (runLength > 0) {
                    writeRun(runs, source, x, z, runId, runTop, runLength);
                    runCount++;
                }
                VarInt.write(columns, runCount);
                byte[] runBytes = runs.toByteArray();
                columns.write(runBytes, 0, runBytes.length);
            }
        }

        return assemble(minY, height, columns.toByteArray(), columns.size(), offsets);
    }

    static ColumnChunk assemble(int minY, int height, byte[] columns, int length, int[] offsets) {
        int offsetWidth = offsets[255] <= 0xFFFF ? 2 : 4;
        ByteArrayOutputStream out = new ByteArrayOutputStream(length + 1024);
        VarInt.writeSigned(out, minY);
        VarInt.write(out, height);
        out.write(offsetWidth);
        for (int offset : offsets) {
            for (int shift = (offsetWidth - 1) * 8; shift >= 0; shift -= 8) {
                out.write(offset >>> shift);
            }
        }
        out.write(columns, 0, length);
        return new ColumnChunk(out.toByteArray());
    }

    private static void writeRun(ByteArrayOutputStream out, ColumnSource source, int x, int z, int id, int top, int length) {
        VarInt.write(out, id);
        VarInt.write(out, length);
        out.write(source.light(x, id == 0 ? top : top + 1, z));
    }

    private static boolean isHidden(boolean[] opaque, int x, int y, int z, int height) {
        if (y == 0 || y == height - 1) {
            return false;
        }
        int base = index(x, z, height) + y;
        return opaque[base + 1] && opaque[base - 1]
                && opaque[index(x - 1, z, height) + y] && opaque[index(x + 1, z, height) + y]
                && opaque[index(x, z - 1, height) + y] && opaque[index(x, z + 1, height) + y];
    }

    private static int index(int x, int z, int height) {
        return ((z + 1) * SIDE + (x + 1)) * height;
    }
}
