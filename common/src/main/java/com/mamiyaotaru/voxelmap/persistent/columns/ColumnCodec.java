package com.mamiyaotaru.voxelmap.persistent.columns;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

final class ColumnCodec {
    private static final int UP = 0;
    private static final int LEFT = 1;
    private static final int[] WEIGHTS = { 2, 2, 1, 1 };
    private static final int MAX_ID_CANDIDATES = 16;
    private static final int LOOKAHEAD = 8;
    private static final int TREE_CONTEXTS = 16;
    private static final int BANDS = 4;

    private final RangeCoder coder;
    private final int paletteSize;
    private final int idBits;
    private final short[] copyProbabilities = RangeCoder.probabilities(1024);
    private final short[] idProbabilities = RangeCoder.probabilities(64);
    private final short[] treeProbabilities;
    private final short[] bottomProbabilities = RangeCoder.probabilities(2560);
    private final short[] lengthProbabilities = RangeCoder.probabilities(256);
    private final short[] lightProbabilities = RangeCoder.probabilities(64);
    private final short[] lightTreeProbabilities = RangeCoder.probabilities(2048);
    private final boolean[] transparent;
    private final Column[][] rows = new Column[2][258];
    private final Column[] neighbours = new Column[4];
    private final int[] pointers = new int[4];
    private final int[] merge = new int[4];
    private final int[] candidateIds = new int[MAX_ID_CANDIDATES];
    private final int[] candidateVotes = new int[MAX_ID_CANDIDATES];

    private ColumnCodec(RangeCoder coder, int paletteSize) {
        this.coder = coder;
        this.paletteSize = paletteSize;
        this.idBits = 32 - Integer.numberOfLeadingZeros(Math.max(paletteSize - 1, 0));
        this.treeProbabilities = RangeCoder.probabilities(TREE_CONTEXTS << this.idBits);
        this.transparent = new boolean[paletteSize];
        for (Column[] row : this.rows) {
            for (int i = 0; i < row.length; i++) {
                row[i] = new Column();
            }
        }
    }

    static byte[] encode(ColumnChunk[] chunks, int paletteSize) {
        int[] minYs = new int[256];
        int[] heights = new int[256];
        for (int i = 0; i < 256; i++) {
            if (chunks[i] != null) {
                minYs[i] = chunks[i].minY();
                heights[i] = chunks[i].maxY() - chunks[i].minY() + 1;
            }
        }
        byte[][] bands = new byte[BANDS][];
        IntStream.range(0, BANDS).parallel().forEach(band -> {
            ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
            RangeCoder encoder = RangeCoder.encoder(out);
            new ColumnCodec(encoder, paletteSize).process(minYs, heights, chunks, null, band);
            encoder.finish();
            bands[band] = out.toByteArray();
        });
        ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
        for (byte[] band : bands) {
            VarInt.write(out, band.length);
        }
        for (byte[] band : bands) {
            out.write(band, 0, band.length);
        }
        return out.toByteArray();
    }

    static ColumnChunk[] decode(byte[] data, int pos, int paletteSize, int[] minYs, int[] heights) {
        VarInt.Reader reader = new VarInt.Reader(data, pos);
        int[] starts = new int[BANDS];
        for (int band = 0, length = 0; band < BANDS; band++) {
            starts[band] = length;
            length += reader.read();
        }
        ColumnChunk[] chunks = new ColumnChunk[256];
        IntStream.range(0, BANDS).parallel().forEach(band ->
                new ColumnCodec(RangeCoder.decoder(data, reader.pos() + starts[band]), paletteSize).process(minYs, heights, null, chunks, band));
        return chunks;
    }

    private void process(int[] minYs, int[] heights, ColumnChunk[] source, ColumnChunk[] target, int band) {
        Column input = new Column();
        byte[][] payloads = new byte[16][];
        int[] lengths = new int[16];
        int[][] offsets = new int[16][];
        int bandRows = 256 / BANDS;
        for (int z = band * bandRows; z < (band + 1) * bandRows; z++) {
            Column[] row = this.rows[z & 1];
            Column[] above = this.rows[(z + 1) & 1];
            for (int x = 0; x < 256; x++) {
                int chunk = (z >> 4) * 16 + (x >> 4);
                Column column = row[x + 1];
                column.count = 0;
                if (heights[chunk] <= 0) {
                    continue;
                }
                if (source != null) {
                    input.load(source[chunk].runs(x & 15, z & 15));
                }
                this.neighbours[UP] = above[x + 1];
                this.neighbours[LEFT] = row[x];
                this.neighbours[2] = above[x];
                this.neighbours[3] = above[x + 2];
                this.code(source != null ? input : null, column, minYs[chunk], minYs[chunk] + heights[chunk] - 1);
                column.index(minYs[chunk], heights[chunk]);
                if (target != null) {
                    int slot = x >> 4;
                    int local = (z & 15) * 16 + (x & 15);
                    if (local == 0) {
                        payloads[slot] = new byte[16384];
                        lengths[slot] = 0;
                        offsets[slot] = new int[256];
                    }
                    offsets[slot][local] = lengths[slot];
                    int needed = lengths[slot] + 5 + column.count * 11;
                    if (payloads[slot].length < needed) {
                        payloads[slot] = Arrays.copyOf(payloads[slot], Math.max(payloads[slot].length * 2, needed));
                    }
                    lengths[slot] = column.write(payloads[slot], lengths[slot]);
                    if (local == 255) {
                        target[chunk] = ColumnEncoder.assemble(minYs[chunk], heights[chunk], payloads[slot], lengths[slot], offsets[slot]);
                        payloads[slot] = null;
                    }
                }
            }
        }
    }

    private void code(Column input, Column out, int minY, int maxY) {
        Column[] neighbours = this.neighbours;
        Column up = neighbours[UP];
        Column left = neighbours[LEFT];
        int[] pointers = this.pointers;
        int prevId = -1;
        int prevLight = 0;
        int prevCopy = 0;
        boolean prevHit = true;
        boolean prevAir = false;
        int top = maxY;
        for (int index = 0; top >= minY; index++) {
            int id = input == null ? -1 : input.ids[index];
            int bottom = input == null ? Integer.MIN_VALUE : input.bottoms[index];
            int light = input == null ? -1 : input.lights[index];
            for (int q = 0; q < 4; q++) {
                pointers[q] = neighbours[q].runIndex(top);
            }

            int upIndex = pointers[UP];
            int leftIndex = pointers[LEFT];
            boolean upRun = upIndex >= 0;
            boolean leftRun = leftIndex >= 0;
            int upId = upRun ? up.ids[upIndex] : -1;
            int upBottom = upRun ? up.bottoms[upIndex] : Integer.MIN_VALUE;
            int leftId = leftRun ? left.ids[leftIndex] : -1;
            int leftBottom = leftRun ? left.bottoms[leftIndex] : Integer.MIN_VALUE;
            boolean agree = upRun && leftRun && upId == leftId && upBottom == leftBottom;
            boolean upCopy = upRun && upId != prevId && upBottom >= minY;
            boolean leftCopy = leftRun && leftId != prevId && leftBottom >= minY && !(upCopy && agree);
            int support = 0;
            int distance = 0;
            if (upRun) {
                for (int q = 1; q < 4; q++) {
                    if (neighbours[q].hasBoundary(upBottom)) {
                        support++;
                    }
                }
                distance = Math.min(32 - Integer.numberOfLeadingZeros(top - upBottom), 3);
            }
            int copyContext = ((((prevCopy * 2 + (agree ? 1 : 0)) * 2 + (upId == 0 ? 1 : 0)) * 16) + support * 4 + distance) * 2;
            int copy = 0;
            if (upCopy && this.coder.bit(this.copyProbabilities, copyContext, id == upId && bottom == upBottom ? 1 : 0) == 1) {
                copy = 1;
                id = upId;
                bottom = upBottom;
            } else if (leftCopy && this.coder.bit(this.copyProbabilities, copyContext + 1, id == leftId && bottom == leftBottom ? 1 : 0) == 1) {
                copy = 2;
                id = leftId;
                bottom = leftBottom;
            }

            boolean hit = copy != 0;
            if (!hit) {
                int candidates = this.idCandidates(top, prevId);
                for (int k = 0; k < candidates; k++) {
                    int context = (Math.min(k, 3) * 8 + Math.min(this.candidateVotes[k], 6)) * 2 + (prevHit ? 1 : 0);
                    if (this.coder.bit(this.idProbabilities, context, id == this.candidateIds[k] ? 1 : 0) == 1) {
                        id = this.candidateIds[k];
                        hit = true;
                        break;
                    }
                }
                if (!hit) {
                    id = this.coder.tree(this.treeProbabilities, Math.min(prevId + 1, TREE_CONTEXTS - 1) << this.idBits, this.idBits, id);
                    if (id >= this.paletteSize) {
                        throw new IllegalArgumentException("Palette index out of range");
                    }
                }
                bottom = this.codeBottom(top, minY, id, hit, bottom);
            }

            int neighbourLight = -1;
            if (upRun && up.tops[upIndex] == top) {
                neighbourLight = up.lights[upIndex];
            } else if (leftRun && left.tops[leftIndex] == top) {
                neighbourLight = left.lights[leftIndex];
            }
            int source = prevId < 0 ? 2 : prevAir ? 3 : 0;
            int ruleLight = prevId < 0 ? 0xF0 : prevAir ? prevLight : 0;
            int predicted = neighbourLight >= 0 ? neighbourLight : ruleLight;
            int lightContext = ((id == 0 ? 1 : 0) | (source << 1) | (neighbourLight < 0 ? 0 : neighbourLight == ruleLight ? 8 : 16)) * 2;
            if (this.coder.bit(this.lightProbabilities, lightContext, light == predicted ? 1 : 0) == 1) {
                light = predicted;
            } else if (neighbourLight >= 0 && neighbourLight != ruleLight
                    && this.coder.bit(this.lightProbabilities, lightContext + 1, light == ruleLight ? 1 : 0) == 1) {
                light = ruleLight;
            } else {
                int sky = this.coder.tree(this.lightTreeProbabilities, (predicted >> 4) * 32, 4, light >> 4);
                int block = this.coder.tree(this.lightTreeProbabilities, 1024 + (predicted & 15) * 32 + (sky == predicted >> 4 ? 16 : 0), 4, light & 15);
                light = sky << 4 | block;
            }

            if (prevId >= 0 && prevLight != 0) {
                if (light == prevLight) {
                    this.transparent[prevId] = true;
                } else if (light == 0) {
                    this.transparent[prevId] = false;
                }
            }
            out.add(id, top, bottom, light);
            prevAir = id == 0 || this.transparent[id];
            prevLight = light;
            prevCopy = copy;
            prevHit = hit;
            prevId = id;
            top = bottom - 1;
        }
    }

    private int codeBottom(int top, int minY, int id, boolean hit, int bottom) {
        Column[] neighbours = this.neighbours;
        int[] merge = this.merge;
        System.arraycopy(this.pointers, 0, merge, 0, 4);
        int bottomContext = (hit ? 1 : 0) | (id == 0 ? 2 : 0);
        for (int k = 0; ; k++) {
            int candidate = Integer.MIN_VALUE;
            for (int q = 0; q < 4; q++) {
                if (merge[q] >= 0 && merge[q] < neighbours[q].count) {
                    candidate = Math.max(candidate, neighbours[q].bottoms[merge[q]]);
                }
            }
            if (candidate < minY) {
                break;
            }
            int votes = 0;
            int same = 0;
            for (int q = 0; q < 4; q++) {
                Column neighbour = neighbours[q];
                int p = merge[q];
                if (p >= 0 && p < neighbour.count && neighbour.bottoms[p] == candidate) {
                    votes += WEIGHTS[q];
                    if (neighbour.ids[p] == id) {
                        same = 1;
                    }
                    merge[q]++;
                }
            }
            int distance = Math.min(32 - Integer.numberOfLeadingZeros(top - candidate), 4);
            int context = ((((distance * 4 + bottomContext) * 4 + Math.min(k, 3)) * 8 + Math.min(votes, 7)) * 2 + same) * 2;
            if (this.coder.bit(this.bottomProbabilities, context, bottom == candidate ? 1 : 0) == 1) {
                return candidate;
            }
            if (this.coder.bit(this.bottomProbabilities, context + 1, bottom > candidate ? 1 : 0) == 1) {
                break;
            }
        }
        int result = top - this.coder.gamma(this.lengthProbabilities, (id == 0 ? 64 : 0) + (hit ? 128 : 0), top - bottom + 1) + 1;
        if (result < minY) {
            throw new IllegalArgumentException("Column run below chunk");
        }
        return result;
    }

    private int idCandidates(int top, int prevId) {
        int count = 0;
        for (int q = 0; q < 4; q++) {
            Column neighbour = this.neighbours[q];
            int p = this.pointers[q];
            if (p >= 0 && neighbour.ids[p] != prevId) {
                count = this.addCandidate(count, neighbour.ids[p], WEIGHTS[q]);
            }
        }
        for (int q = 0; q < 2; q++) {
            Column neighbour = this.neighbours[q];
            if (this.pointers[q] < 0) {
                continue;
            }
            for (int p = this.pointers[q] + 1; p < neighbour.count && neighbour.tops[p] >= top - LOOKAHEAD; p++) {
                if (neighbour.ids[p] != prevId) {
                    count = this.addCandidate(count, neighbour.ids[p], 0);
                }
            }
        }
        for (int i = 1; i < count; i++) {
            for (int j = i; j > 0 && this.candidateVotes[j] > this.candidateVotes[j - 1]; j--) {
                int votes = this.candidateVotes[j];
                this.candidateVotes[j] = this.candidateVotes[j - 1];
                this.candidateVotes[j - 1] = votes;
                int id = this.candidateIds[j];
                this.candidateIds[j] = this.candidateIds[j - 1];
                this.candidateIds[j - 1] = id;
            }
        }
        return count;
    }

    private int addCandidate(int count, int id, int votes) {
        for (int i = 0; i < count; i++) {
            if (this.candidateIds[i] == id) {
                this.candidateVotes[i] += votes;
                return count;
            }
        }
        if (count == MAX_ID_CANDIDATES) {
            return count;
        }
        this.candidateIds[count] = id;
        this.candidateVotes[count] = votes;
        return count + 1;
    }

    private static final class Column {
        private int count;
        private int minY;
        private int height;
        private short[] runAt = new short[0];
        private int[] ids = new int[32];
        private int[] tops = new int[32];
        private int[] bottoms = new int[32];
        private int[] lights = new int[32];

        void load(List<ColumnRun> runs) {
            this.count = 0;
            for (ColumnRun run : runs) {
                this.add(run.paletteIndex(), run.topY(), run.bottomY(), run.light());
            }
        }

        void add(int id, int top, int bottom, int light) {
            if (this.count == this.ids.length) {
                int size = this.count * 2;
                this.ids = Arrays.copyOf(this.ids, size);
                this.tops = Arrays.copyOf(this.tops, size);
                this.bottoms = Arrays.copyOf(this.bottoms, size);
                this.lights = Arrays.copyOf(this.lights, size);
            }
            this.ids[this.count] = id;
            this.tops[this.count] = top;
            this.bottoms[this.count] = bottom;
            this.lights[this.count] = light;
            this.count++;
        }

        void index(int minY, int height) {
            this.minY = minY;
            this.height = height;
            if (this.runAt.length < height) {
                this.runAt = new short[height];
            }
            for (int i = 0; i < this.count; i++) {
                Arrays.fill(this.runAt, this.bottoms[i] - minY, this.tops[i] - minY + 1, (short) i);
            }
        }

        int runIndex(int y) {
            int offset = y - this.minY;
            return this.count == 0 || offset < 0 || offset >= this.height ? -1 : this.runAt[offset];
        }

        boolean hasBoundary(int y) {
            int index = this.runIndex(y);
            return index >= 0 && this.bottoms[index] == y;
        }

        int write(byte[] out, int pos) {
            pos = VarInt.write(out, pos, this.count);
            for (int i = 0; i < this.count; i++) {
                pos = VarInt.write(out, pos, this.ids[i]);
                pos = VarInt.write(out, pos, this.tops[i] - this.bottoms[i] + 1);
                out[pos++] = (byte) this.lights[i];
            }
            return pos;
        }
    }
}
