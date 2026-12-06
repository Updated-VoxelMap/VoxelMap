package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.jetbrains.annotations.NotNull;

public final class ThreadManager {
    private static volatile int concurrentThreads = resolveThreads(0, availableCores());
    static final LinkedBlockingQueue<Runnable> queue = new LinkedBlockingQueue<>();
    public static final ThreadPoolExecutor executorService = new ThreadPoolExecutor(concurrentThreads, concurrentThreads, 60L, TimeUnit.SECONDS, queue);
    public static ThreadPoolExecutor saveExecutorService = new ThreadPoolExecutor(0, concurrentThreads, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<>());

    private static final String SAVER_THREAD = "Voxelmap WorldMap Saver Thread";
    private static final Map<Path, FutureTask<Void>> pendingSaves = new ConcurrentHashMap<>();

    private ThreadManager() {}

    public static int availableCores() {
        return Math.max(1, Runtime.getRuntime().availableProcessors());
    }

    static int autoThreads(int cores) {
        return Math.min(4, Math.max(1, (cores - 1) / 2));
    }

    static int resolveThreads(int configured, int cores) {
        return configured <= 0 ? autoThreads(cores) : Math.min(configured, Math.max(1, cores));
    }

    public static int resolvedThreads(int configured) {
        return resolveThreads(configured, availableCores());
    }

    public static synchronized void setThreads(int configured) {
        int threads = resolvedThreads(configured);
        if (threads == concurrentThreads) {
            return;
        }
        concurrentThreads = threads;
        resize(executorService, threads, threads);
        resize(saveExecutorService, 0, threads);
        VoxelConstants.getLogger().info("World map threads: " + threads);
    }

    private static void resize(ThreadPoolExecutor pool, int core, int max) {
        if (max >= pool.getMaximumPoolSize()) {
            pool.setMaximumPoolSize(max);
            pool.setCorePoolSize(core);
        } else {
            pool.setCorePoolSize(core);
            pool.setMaximumPoolSize(max);
        }
    }

    public static void submitSave(Path file, Runnable task) {
        Path key = file.toAbsolutePath().normalize();
        FutureTask<Void> future = new FutureTask<>(task, null);
        pendingSaves.put(key, future);
        try {
            saveExecutorService.execute(() -> {
                try {
                    future.run();
                } finally {
                    pendingSaves.remove(key, future);
                }
            });
        } catch (RejectedExecutionException e) {
            pendingSaves.remove(key, future);
            throw e;
        }
    }

    public static void awaitSave(Path file) {
        FutureTask<Void> future = pendingSaves.get(file.toAbsolutePath().normalize());
        if (future == null || Thread.currentThread().getName().startsWith(SAVER_THREAD)) {
            return;
        }
        try {
            future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException ignored) {
        }
    }

    public static void writeAtomically(Path path, byte[] bytes) throws IOException {
        Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), path.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, bytes);
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static void emptyQueue() {
        for (Runnable runnable : queue) {
            if (runnable instanceof FutureTask) {
                ((FutureTask<?>) runnable).cancel(false);
            }
        }

        executorService.purge();
    }

    public static void flushSaveQueue() {
        saveExecutorService.shutdown();
        try {
            while (!saveExecutorService.awaitTermination(240, TimeUnit.SECONDS)) {
                VoxelConstants.getLogger().info("Waiting for map save... (" + saveExecutorService.getQueue().size() + ")");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (ThreadManager.class) {
            saveExecutorService = new ThreadPoolExecutor(0, concurrentThreads, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
            saveExecutorService.setThreadFactory(new NamedThreadFactory(SAVER_THREAD, false));
        }
        VoxelConstants.getLogger().info("Save queue flushed!");
    }

    public static void shutdownCalculationQueue() {
        emptyQueue();
        executorService.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardPolicy());
        executorService.shutdown();

        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();

                if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                    VoxelConstants.getLogger().warn("Voxelmap WorldMap Calculation Thread pool did not stop within shutdown timeout");
                }
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static {
        executorService.setThreadFactory(new NamedThreadFactory("Voxelmap WorldMap Calculation Thread", true));
        executorService.allowCoreThreadTimeOut(true);
        saveExecutorService.setThreadFactory(new NamedThreadFactory(SAVER_THREAD, false));
    }

    private static final class NamedThreadFactory implements ThreadFactory {
        private final String name;
        private final AtomicInteger threadCount = new AtomicInteger(1);
        private final boolean daemon;

        private NamedThreadFactory(String name, boolean daemon) {
            this.name = name;
            this.daemon = daemon;
        }

        @Override
        public Thread newThread(@NotNull Runnable r) {
            Thread thread = new Thread(r, this.name + " " + this.threadCount.getAndIncrement());
            thread.setDaemon(this.daemon);
            return thread;
        }
    }
}
