package com.mamiyaotaru.voxelmap.server.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LivePlayerTrackerTest {
    private static final class FakePlayer {
        final UUID id = UUID.randomUUID();
        final String name;
        String world = "minecraft:overworld";
        int x;
        boolean spectator;
        boolean vanished;
        boolean dead;
        boolean receives = true;
        final Set<UUID> hiddenFrom = new HashSet<>();

        FakePlayer(String name) {
            this.name = name;
        }
    }

    private final Map<UUID, List<Object>> received = new HashMap<>();
    private boolean hideSpectators = true;
    private final LivePlayerTracker.Access<FakePlayer> access = new LivePlayerTracker.Access<>() {
        public UUID id(FakePlayer p) {
            return p.id;
        }

        public String name(FakePlayer p) {
            return p.name;
        }

        public String world(FakePlayer p) {
            return p.world;
        }

        public int x(FakePlayer p) {
            return p.x;
        }

        public int y(FakePlayer p) {
            return 64;
        }

        public int z(FakePlayer p) {
            return 0;
        }

        public boolean spectator(FakePlayer p) {
            return p.spectator;
        }

        public boolean dead(FakePlayer p) {
            return p.dead;
        }

        public boolean hideSpectators(FakePlayer p) {
            return hideSpectators;
        }

        public boolean hidden(FakePlayer p) {
            return p.vanished;
        }

        public boolean canSee(FakePlayer viewer, FakePlayer target) {
            return !target.hiddenFrom.contains(viewer.id);
        }

        public boolean receives(FakePlayer viewer) {
            return viewer.receives;
        }

        public int intervalTicks(FakePlayer viewer) {
            return 20;
        }

        public void send(FakePlayer viewer, byte[] payload) {
            received.computeIfAbsent(viewer.id, id -> new ArrayList<>()).addAll(OverlayTestDecoder.decode(payload));
        }
    };

    private FakePlayer alice;
    private FakePlayer bob;
    private List<FakePlayer> online;
    private LivePlayerTracker<FakePlayer> tracker;

    @BeforeEach
    void setUp() {
        alice = new FakePlayer("alice");
        bob = new FakePlayer("bob");
        online = List.of(alice, bob);
        tracker = new LivePlayerTracker<>(access);
    }

    private List<Object> take(FakePlayer viewer) {
        List<Object> ops = received.remove(viewer.id);
        return ops == null ? List.of() : ops;
    }

    @Test
    void filterRequiresSameWorldAndVisibility() {
        assertTrue(tracker.visible(alice, bob));
        assertFalse(tracker.visible(alice, alice));
        bob.world = "minecraft:the_nether";
        assertFalse(tracker.visible(alice, bob));
        bob.world = alice.world;
        bob.spectator = true;
        assertFalse(tracker.visible(alice, bob));
        bob.spectator = false;
        bob.vanished = true;
        assertFalse(tracker.visible(alice, bob));
        bob.vanished = false;
        bob.hiddenFrom.add(alice.id);
        assertFalse(tracker.visible(alice, bob));
        assertTrue(tracker.visible(bob, alice));
    }

    @Test
    void sendsPositionsOnIntervalOnly() {
        tracker.tick(online, 0);
        assertEquals(List.of(new OverlayTestDecoder.PlayerPut(bob.id.toString(), "bob", 0, 64, 0, LivePlayerTracker.ttlMillis(20))), take(alice));
        assertEquals(1, take(bob).size());
        bob.x = 10;
        tracker.tick(online, 5);
        assertTrue(take(alice).isEmpty());
        tracker.tick(online, 20);
        assertEquals(List.of(new OverlayTestDecoder.PlayerPut(bob.id.toString(), "bob", 10, 64, 0, LivePlayerTracker.ttlMillis(20))), take(alice));
    }

    @Test
    void removesImmediatelyOnCheckTick() {
        tracker.tick(online, 0);
        take(alice);
        take(bob);
        bob.spectator = true;
        tracker.tick(online, 5);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(bob.id.toString())), take(alice));
        bob.spectator = false;
        bob.hiddenFrom.add(alice.id);
        tracker.tick(online, 20);
        assertTrue(take(alice).isEmpty());
        assertEquals(1, take(bob).size());
    }

    @Test
    void worldChangeAndQuitRemoveAtOnce() {
        tracker.tick(online, 0);
        take(alice);
        take(bob);
        tracker.remove(bob.id, online);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(bob.id.toString())), take(alice));
        tracker.remove(bob.id, online);
        assertTrue(take(alice).isEmpty());
        bob.world = "minecraft:the_end";
        tracker.clearViewer(bob);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(alice.id.toString())), take(bob));
        tracker.tick(online, 20);
        assertTrue(take(alice).isEmpty());
        assertTrue(take(bob).isEmpty());
    }

    @Test
    void disablingSendsRemovalsAndStopsUpdates() {
        tracker.tick(online, 0);
        take(alice);
        alice.receives = false;
        tracker.tick(online, 5);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(bob.id.toString())), take(alice));
        tracker.tick(online, 40);
        assertTrue(take(alice).isEmpty());
    }

    @Test
    void neverSendsOtherWorlds() {
        bob.world = "minecraft:the_nether";
        tracker.tick(online, 0);
        assertTrue(take(alice).isEmpty());
        assertTrue(take(bob).isEmpty());
    }

    @Test
    void spectatorsHiddenUnlessDisabledAndDeadAlwaysHidden() {
        bob.spectator = true;
        assertFalse(tracker.visible(alice, bob));
        hideSpectators = false;
        assertTrue(tracker.visible(alice, bob));
        bob.dead = true;
        assertFalse(tracker.visible(alice, bob));
    }

    @Test
    void apiHideRemovesAtOnceAndIsOwnerKeyed() {
        tracker.tick(online, 0);
        take(alice);
        take(bob);
        tracker.hide("pluginA", bob.id);
        tracker.remove(bob.id, online);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(bob.id.toString())), take(alice));
        tracker.hide("pluginB", bob.id);
        tracker.remove(bob.id, online);
        assertTrue(take(alice).isEmpty());
        tracker.unhide("pluginA", bob.id);
        assertTrue(tracker.isHidden(bob.id));
        tracker.tick(online, 20);
        assertTrue(take(alice).isEmpty());
        tracker.unhide("pluginB", bob.id);
        assertFalse(tracker.isHidden(bob.id));
        tracker.tick(online, 40);
        assertEquals(1, take(alice).size());
        tracker.hide("pluginA", bob.id);
        tracker.remove(bob.id, online);
        take(alice);
        tracker.clearOwner("pluginA");
        assertFalse(tracker.isHidden(bob.id));
    }

    @Test
    void filterAppliesAtOnceAndCanBeCleared() {
        tracker.tick(online, 0);
        take(alice);
        take(bob);
        tracker.setFilter("pluginA", (viewer, target) -> target != bob);
        tracker.prune(online);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(bob.id.toString())), take(alice));
        assertTrue(take(bob).isEmpty());
        tracker.setFilter("pluginB", (viewer, target) -> {
            throw new IllegalStateException();
        });
        tracker.prune(online);
        assertEquals(List.of(new OverlayTestDecoder.PlayerRemove(alice.id.toString())), take(bob));
        tracker.setFilter("pluginA", null);
        tracker.setFilter("pluginB", null);
        tracker.tick(online, 20);
        assertEquals(1, take(alice).size());
        assertEquals(1, take(bob).size());
    }
}
