package com.mamiyaotaru.voxelmap.map3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class Map3DTileQueueTest {
    private static Map3DTileQueue.Job job(long key, boolean coarse, boolean cancelled) {
        return new Map3DTileQueue.Job(key, coarse, () -> cancelled, () -> {});
    }

    @Test
    void keepsOnePendingJobPerTileAndPass() {
        Map3DTileQueue queue = new Map3DTileQueue(64);
        assertTrue(queue.add(job(1, false, false)));
        Map3DTileQueue.Job newer = job(1, false, false);
        assertFalse(queue.add(newer));
        assertTrue(queue.add(job(1, true, false)));
        assertEquals(2, queue.size());
        assertTrue(queue.take().coarse());
        assertSame(newer, queue.take());
        assertNull(queue.take());
    }

    @Test
    void dropsCancelledJobs() {
        Map3DTileQueue queue = new Map3DTileQueue(64);
        queue.add(job(1, false, true));
        queue.add(job(2, true, true));
        queue.add(job(3, false, false));
        List<Map3DTileQueue.Job> dropped = queue.dropCancelled();
        assertEquals(2, dropped.size());
        assertEquals(1, queue.size());
        assertEquals(3, queue.take().key());
    }
}
