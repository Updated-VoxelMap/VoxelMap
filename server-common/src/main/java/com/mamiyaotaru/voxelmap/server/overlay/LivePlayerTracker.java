package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableList;
import com.github.bsideup.jabel.Desugar;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

public final class LivePlayerTracker<P> {
    public static final int CHECK_PERIOD_TICKS = 5;

    @Desugar
    public record Position(UUID id, String name, int x, int y, int z) {
    }

    public interface Access<P> {
        UUID id(P player);

        String name(P player);

        String world(P player);

        int x(P player);

        int y(P player);

        int z(P player);

        boolean spectator(P player);

        boolean dead(P player);

        boolean hideSpectators(P player);

        boolean hidden(P player);

        boolean canSee(P viewer, P target);

        boolean receives(P viewer);

        int intervalTicks(P viewer);

        void send(P viewer, byte[] payload);
    }

    private final Access<P> access;
    private final Map<UUID, Set<UUID>> sent = new HashMap<>();
    private final Map<UUID, Long> nextPut = new HashMap<>();
    private final Map<String, Set<UUID>> hiddenByOwner = new ConcurrentHashMap<>();
    private final Map<String, BiPredicate<P, P>> filters = new ConcurrentHashMap<>();

    public LivePlayerTracker(Access<P> access) {
        this.access = access;
    }

    public boolean visible(P viewer, P target) {
        if (access.id(viewer).equals(access.id(target))
                || !access.world(viewer).equals(access.world(target))
                || access.dead(target)
                || access.spectator(target) && access.hideSpectators(target)
                || isHidden(access.id(target))
                || access.hidden(target)
                || !access.canSee(viewer, target)) {
            return false;
        }
        for (BiPredicate<P, P> filter : filters.values()) {
            try {
                if (!filter.test(viewer, target)) {
                    return false;
                }
            } catch (RuntimeException e) {
                return false;
            }
        }
        return true;
    }

    public void hide(String owner, UUID target) {
        Objects.requireNonNull(target, "target");
        hiddenByOwner.compute(Objects.requireNonNull(owner, "owner"), (key, ids) -> {
            Set<UUID> next = ids == null ? ConcurrentHashMap.newKeySet() : ids;
            next.add(target);
            return next;
        });
    }

    public void unhide(String owner, UUID target) {
        hiddenByOwner.computeIfPresent(Objects.requireNonNull(owner, "owner"), (key, ids) -> ids.remove(target) && ids.isEmpty() ? null : ids);
    }

    public boolean isHidden(UUID target) {
        for (Set<UUID> ids : hiddenByOwner.values()) {
            if (ids.contains(target)) {
                return true;
            }
        }
        return false;
    }

    public void setFilter(String owner, BiPredicate<P, P> filter) {
        if (filter == null) {
            filters.remove(Objects.requireNonNull(owner, "owner"));
        } else {
            filters.put(Objects.requireNonNull(owner, "owner"), filter);
        }
    }

    public void prune(Collection<? extends P> online) {
        update(online, 0, false);
    }

    public void clearOwner(String owner) {
        hiddenByOwner.remove(owner);
        filters.remove(owner);
    }

    public static int ttlMillis(int intervalTicks) {
        return intervalTicks * 50 * 2 + 1000;
    }

    public void tick(Collection<? extends P> online, long tick) {
        update(online, tick, true);
    }

    private void update(Collection<? extends P> online, long tick, boolean allowPut) {
        Set<UUID> onlineIds = new HashSet<>();
        for (P viewer : online) {
            UUID viewerId = access.id(viewer);
            onlineIds.add(viewerId);
            Set<UUID> known = sent.getOrDefault(viewerId, ImmutableSet.of());
            if (!access.receives(viewer)) {
                if (!known.isEmpty()) {
                    send(viewer, ImmutableList.of(), known, 0);
                }
                sent.remove(viewerId);
                nextPut.remove(viewerId);
                continue;
            }

            boolean put = allowPut && tick >= nextPut.getOrDefault(viewerId, Long.MIN_VALUE);
            Set<UUID> visible = new HashSet<>();
            List<Position> puts = new ArrayList<>();
            for (P target : online) {
                if (visible(viewer, target)) {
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
                send(viewer, ImmutableList.of(), ImmutableList.of(targetId), 0);
            }
        }
    }

    public void clearViewer(P viewer) {
        Set<UUID> known = sent.get(access.id(viewer));
        if (known != null && !known.isEmpty()) {
            send(viewer, ImmutableList.of(), known, 0);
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
