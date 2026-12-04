package com.mamiyaotaru.voxelmap.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LivePlayersTest {
    private final UUID id = UUID.randomUUID();

    @AfterEach
    void tearDown() {
        LivePlayers.clear();
    }

    @Test
    void expiresWhenNotRefreshed() {
        LivePlayers.put(id, "bob", 0, 64, 0, 3000, 1000);
        assertEquals(1, LivePlayers.current(3999).size());
        assertTrue(LivePlayers.current(4000).isEmpty());
    }

    @Test
    void refreshExtendsAndInterpolates() {
        LivePlayers.put(id, "bob", 0, 64, 0, 3000, 1000);
        LivePlayers.put(id, "bob", 100, 64, 0, 3000, 2500);
        LivePlayers.Entry entry = LivePlayers.current(3000).getFirst();
        assertEquals(100.0 / 3.0, entry.x(3000), 1e-9);
        assertEquals(100.0, entry.x(4000), 1e-9);
        assertEquals(1, LivePlayers.current(5400).size());
        assertTrue(LivePlayers.current(5500).isEmpty());
    }

    @Test
    void removeAndClearDropEntries() {
        LivePlayers.put(id, "bob", 0, 64, 0, 3000, 0);
        LivePlayers.remove(id);
        assertTrue(LivePlayers.current(1).isEmpty());
        LivePlayers.put(id, "bob", 0, 64, 0, 3000, 0);
        LivePlayers.clear();
        assertTrue(LivePlayers.current(1).isEmpty());
    }
}
