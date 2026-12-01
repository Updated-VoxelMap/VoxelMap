package com.mamiyaotaru.voxelmap.persistent.columns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RegionPalette {
    public static final String AIR = "minecraft:air";

    private final List<String> names = new ArrayList<>();
    private final Map<String, Integer> ids = new HashMap<>();

    public RegionPalette() {
        this.idFor(AIR);
    }

    RegionPalette(List<String> names) {
        if (names.isEmpty() || !AIR.equals(names.get(0))) {
            throw new IllegalArgumentException("Palette index 0 must be air");
        }
        for (String name : names) {
            this.names.add(name);
            this.ids.putIfAbsent(name, this.names.size() - 1);
        }
    }

    public synchronized int idFor(String name) {
        Integer id = this.ids.get(name);
        if (id == null) {
            id = this.names.size();
            this.names.add(name);
            this.ids.put(name, id);
        }
        return id;
    }

    public synchronized String name(int id) {
        return id >= 0 && id < this.names.size() ? this.names.get(id) : AIR;
    }

    public synchronized int size() {
        return this.names.size();
    }

    synchronized List<String> names() {
        return new ArrayList<>(this.names);
    }
}
