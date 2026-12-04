package com.mamiyaotaru.voxelmap.persistent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ColumnStoreTest {
    @Test
    void missingMemoExpiresIsBoundedAndInvalidates() {
        ColumnStore.MissingMemo memo = new ColumnStore.MissingMemo(100L, 2);
        memo.add("a", 0L);
        assertTrue(memo.contains("a", 99L));
        assertFalse(memo.contains("a", 100L));
        assertFalse(memo.contains("a", 0L));
        memo.add("a", 0L);
        memo.remove("a");
        assertFalse(memo.contains("a", 0L));
        memo.add("a", 0L);
        memo.add("b", 0L);
        memo.add("c", 0L);
        assertEquals(1, memo.size());
        assertTrue(memo.contains("c", 0L));
    }

    @Test
    void staleCaptureGenerationGetsNoRegion() {
        ColumnStore store = new ColumnStore();
        int stale = store.generation();
        store.newWorld(null);
        assertNull(store.captureRegion(stale, 0, 0));
    }

    @Test
    void failedSaveKeepsRegionDirtyUntilWritten(@TempDir Path temp) throws Exception {
        ColumnStore store = new ColumnStore();
        store.newWorld(null);
        store.captureRegion(store.generation(), 0, 0);
        store.dirty.add("0,0");
        Path blocked = temp.resolve("3d");
        Files.writeString(blocked, "not a directory");
        store.saveDirty(blocked);
        assertTrue(store.dirty.contains("0,0"));
        Files.delete(blocked);
        store.saveDirty(blocked);
        assertTrue(store.dirty.isEmpty());
        assertTrue(Files.isRegularFile(blocked.resolve("0,0.v3d")));
    }

    @Test
    void loadWaitsForPendingSaveOfSameFile(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("a.zip");
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        ThreadManager.submitSave(file, () -> {
            try {
                release.await();
                ThreadManager.writeAtomically(file, new byte[] {1});
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        new Thread(release::countDown).start();
        ThreadManager.awaitSave(file);
        assertTrue(Files.isRegularFile(file));
    }
}
