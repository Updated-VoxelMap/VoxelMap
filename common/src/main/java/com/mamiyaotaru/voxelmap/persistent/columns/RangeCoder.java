package com.mamiyaotaru.voxelmap.persistent.columns;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

final class RangeCoder {
    private static final int PROBABILITY_BITS = 12;
    private static final int ONE = 1 << PROBABILITY_BITS;
    private static final int ADAPT_SHIFT = 5;

    private final ByteArrayOutputStream out;
    private final byte[] data;
    private int pos;
    private int range = -1;
    private int code;
    private long low;
    private int cache;
    private long cacheSize = 1;

    private RangeCoder(ByteArrayOutputStream out, byte[] data, int pos) {
        this.out = out;
        this.data = data;
        this.pos = pos;
    }

    static RangeCoder encoder(ByteArrayOutputStream out) {
        return new RangeCoder(out, null, 0);
    }

    static RangeCoder decoder(byte[] data, int pos) {
        RangeCoder coder = new RangeCoder(null, data, pos);
        for (int i = 0; i < 5; i++) {
            coder.code = (coder.code << 8) | (data[coder.pos++] & 0xFF);
        }
        return coder;
    }

    static short[] probabilities(int count) {
        short[] probabilities = new short[count];
        Arrays.fill(probabilities, (short) (ONE / 2));
        return probabilities;
    }

    int bit(short[] probabilities, int index, int bit) {
        int probability = probabilities[index];
        int bound = (this.range >>> PROBABILITY_BITS) * probability;
        if (this.out == null) {
            bit = Integer.compareUnsigned(this.code, bound) < 0 ? 0 : 1;
        }
        if (bit == 0) {
            this.range = bound;
            probabilities[index] = (short) (probability + ((ONE - probability) >> ADAPT_SHIFT));
        } else {
            this.code -= bound;
            this.low += bound & 0xFFFFFFFFL;
            this.range -= bound;
            probabilities[index] = (short) (probability - (probability >> ADAPT_SHIFT));
        }
        while ((this.range & 0xFF000000) == 0) {
            this.range <<= 8;
            if (this.out == null) {
                this.code = (this.code << 8) | (this.data[this.pos++] & 0xFF);
            } else {
                this.shiftLow();
            }
        }
        return bit;
    }

    int tree(short[] probabilities, int base, int bits, int value) {
        int node = 1;
        for (int i = bits - 1; i >= 0; i--) {
            node = (node << 1) | this.bit(probabilities, base + node, (value >>> i) & 1);
        }
        return node - (1 << bits);
    }

    int gamma(short[] probabilities, int base, int value) {
        int bits = 32 - Integer.numberOfLeadingZeros(value);
        int count = 1;
        while (count < 24 && this.bit(probabilities, base + count, count < bits ? 1 : 0) == 1) {
            count++;
        }
        int result = 1;
        for (int i = count - 2; i >= 0; i--) {
            result = (result << 1) | this.bit(probabilities, base + 32 + Math.min(i, 7), (value >>> i) & 1);
        }
        return result;
    }

    void finish() {
        for (int i = 0; i < 5; i++) {
            this.shiftLow();
        }
    }

    private void shiftLow() {
        if (this.low < 0xFF000000L || this.low > 0xFFFFFFFFL) {
            int carry = (int) (this.low >>> 32);
            int temp = this.cache;
            do {
                this.out.write(temp + carry);
                temp = 0xFF;
            } while (--this.cacheSize != 0);
            this.cache = (int) (this.low >>> 24) & 0xFF;
        }
        this.cacheSize++;
        this.low = (this.low & 0x00FFFFFFL) << 8;
    }
}
