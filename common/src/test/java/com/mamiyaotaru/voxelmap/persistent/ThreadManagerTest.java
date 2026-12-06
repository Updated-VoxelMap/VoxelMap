package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ThreadManagerTest {
    @Test
    void autoUsesHalfOfTheCoresLeftAfterOneUpToFour() {
        int[][] cases = {{1, 1}, {2, 1}, {3, 1}, {4, 1}, {5, 2}, {6, 2}, {7, 3}, {8, 3}, {9, 4}, {10, 4}, {16, 4}, {32, 4}};
        for (int[] c : cases) {
            assertEquals(c[1], ThreadManager.autoThreads(c[0]), "cores " + c[0]);
            assertEquals(c[1], ThreadManager.resolveThreads(0, c[0]), "auto cores " + c[0]);
        }
    }

    @Test
    void fixedValueClampsToCores() {
        assertEquals(1, ThreadManager.resolveThreads(1, 8));
        assertEquals(8, ThreadManager.resolveThreads(8, 8));
        assertEquals(4, ThreadManager.resolveThreads(12, 4));
        assertEquals(16, ThreadManager.resolveThreads(16, 16));
        assertEquals(3, ThreadManager.resolveThreads(-2, 8));
    }
}
