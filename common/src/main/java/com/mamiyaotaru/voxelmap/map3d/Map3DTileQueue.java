package com.mamiyaotaru.voxelmap.map3d;

import com.google.common.collect.ImmutableList;
import com.github.bsideup.jabel.Desugar;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

final class Map3DTileQueue {
    private final Map<Long, Job> fine = new HashMap<>();
    private final Map<Long, Job> coarse = new HashMap<>();
    private final int tileSize;
    private volatile double focusX;
    private volatile double focusZ;

    @Desugar
    record Job(long key, boolean coarse, BooleanSupplier cancelled, Runnable work) {
    }

    Map3DTileQueue(int tileSize) {
        this.tileSize = tileSize;
    }

    void focus(double x, double z) {
        this.focusX = x;
        this.focusZ = z;
    }

    synchronized boolean add(Job job) {
        return (job.coarse ? this.coarse : this.fine).put(job.key, job) == null;
    }

    synchronized int size() {
        return this.fine.size() + this.coarse.size();
    }

    synchronized void clear() {
        this.fine.clear();
        this.coarse.clear();
    }

    synchronized List<Job> dropCancelled() {
        List<Job> dropped = new ArrayList<>();
        for (Map<Long, Job> jobs : ImmutableList.of(this.coarse, this.fine)) {
            Iterator<Job> iterator = jobs.values().iterator();
            while (iterator.hasNext()) {
                Job job = iterator.next();
                if (job.cancelled.getAsBoolean()) {
                    iterator.remove();
                    dropped.add(job);
                }
            }
        }
        return dropped;
    }

    synchronized Job take() {
        Job best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Map<Long, Job> jobs : ImmutableList.of(this.coarse, this.fine)) {
            for (Job job : jobs.values()) {
                double score = this.score(job);
                if (score < bestScore) {
                    best = job;
                    bestScore = score;
                }
            }
        }
        if (best != null) {
            (best.coarse ? this.coarse : this.fine).remove(best.key);
        }
        return best;
    }

    private double score(Job job) {
        if (job.cancelled.getAsBoolean()) {
            return -1.0;
        }
        double dx = (int) (job.key >> 32) * (double) this.tileSize + this.tileSize / 2.0 - this.focusX;
        double dz = (int) job.key * (double) this.tileSize + this.tileSize / 2.0 - this.focusZ;
        return (job.coarse ? 0.0 : 1.0E15) + dx * dx + dz * dz;
    }
}
