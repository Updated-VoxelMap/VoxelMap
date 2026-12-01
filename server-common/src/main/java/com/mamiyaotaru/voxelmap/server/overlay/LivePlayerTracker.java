package com.mamiyaotaru.voxelmap.server.overlay;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class LivePlayerTracker<P> {
    public static final int CHECK_PERIOD_TICKS = 5;

    public record Position(UUID id, String name, int x, int y, int z) {
    }

    public interface Access<P> {
        UUID id(P player);

        String name(P player);

        String world(P player);

        int x(P player);

        int y(P player);

        int z(P player);

        boolean hidden(P player);

        boolean canSee(P viewer, P target);

        boolean receives(P viewer);

        int intervalTicks(P viewer);

        void send(P viewer, byte[] payload);
    }

    private final Access<P> access;
    private final Map<UUID, Set<UUID>> sent = new HashMap<>();
    private final Map<UUID, Long> nextPut = new HashMap<>();

    public LivePlayerTracker(Access<P> access) {
        this.access = access;
    }

    public static <P> boolean visible(Access<P> access, P viewer, P target) {
        return !access.id(viewer).equals(access.id(target))
                && access.world(viewer).equals(access.world(target))
                && !access.hidden(target)
                && access.canSee(viewer, target);
    }

    public static int ttlMillis(int intervalTicks) {
        return intervalTicks * 50 * 2 + 1000;
    }

    public void tick(Collection<? extends P> online, long tick) {
        Set<UUID> onlineIds = new HashSet<>();
        for (P viewer : online) {
            UUID viewerId = access.id(viewer);
            onlineIds.add(viewerId);
            Set<UUID> known = sent.getOrDefault(viewerId, Set.of());
            if (!access.receives(viewer)) {
                if (!known.isEmpty()) {
                    send(viewer, List.of(), known, 0);
                }
                sent.remove(viewerId);
                nextPut.remove(viewerId);
                continue;
            }

            boolean put = tick >= nextPut.getOrDefault(viewerId, Long.MIN_VALUE);
            Set<UUID> visible = new HashSet<>();
            List<Position> puts = new ArrayList<>();
            for (P target : online) {
                if (visible(access, viewer, target)) {
                    UUID targetId = access.id(target);
                    visible.add(targetId);
                    if (put) {
                        puts.add(new Position(targetId, access.name(target), access.x(target), access.y(target), access.z(target)));
                    }
                }
            }

            Set<UUID> removes = new HashSet<>(known);
            removes.removeAll(visible);
            Set<UUID> next = new HashSet<>(known);
            next.removeAll(removes);
            int interval = Math.max(1, access.intervalTicks(viewer));
            if (put) {
                next = visible;
                nextPut.put(viewerId, tick + interval);
            }
            sent.put(viewerId, next);
            if (!puts.isEmpty() || !removes.isEmpty()) {
                send(viewer, puts, removes, ttlMillis(interval));
            }
        }
        sent.keySet().retainAll(onlineIds);
        nextPut.keySet().retainAll(onlineIds);
    }

    public void remove(UUID targetId, Collection<? extends P> online) {
        for (P viewer : online) {
            Set<UUID> known = sent.get(access.id(viewer));
            if (known != null && known.remove(targetId)) {
                send(viewer, List.of(), List.of(targetId), 0);
            }
        }
    }

    public void clearViewer(P viewer) {
        Set<UUID> known = sent.get(access.id(viewer));
        if (known != null && !known.isEmpty()) {
            send(viewer, List.of(), known, 0);
        }
        resetViewer(access.id(viewer));
    }

    public void resetViewer(UUID viewerId) {
        sent.remove(viewerId);
        nextPut.remove(viewerId);
    }

    private void send(P viewer, Collection<Position> puts, Collection<UUID> removes, int ttlMillis) {
        for (byte[] payload : OverlayPayloadEncoder.livePlayers(puts, removes, ttlMillis)) {
            access.send(viewer, payload);
        }
    }
}
