package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class OverlayConfigLoader {
    private OverlayConfigLoader() {
    }

    public static OverlayStore load(Path configFile, Path iconDir) throws IOException {
        OverlayStore store = new OverlayStore();
        loadInto(store, configFile, iconDir);
        return store;
    }

    public static OverlayStore reload(OverlayStore live, OverlayStore previous, Path configFile, Path iconDir) throws IOException {
        OverlayStore next = load(configFile, iconDir);
        live.replace(previous, next);
        return next;
    }

    private static void loadInto(OverlayStore store, Path configFile, Path iconDir) throws IOException {
        Map<String, String> iconsByName = new HashMap<>();
        if (Files.isDirectory(iconDir)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(iconDir, "*.png")) {
                for (Path file : files) {
                    String name = file.getFileName().toString();
                    name = name.substring(0, name.length() - 4).toLowerCase(Locale.ROOT);
                    iconsByName.put(name, store.putIcon(new OverlayIcon(Files.readAllBytes(file))));
                }
            }
        }
        if (!Files.isRegularFile(configFile)) {
            return;
        }
        JsonObject root;
        try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            root = new JsonParser().parse(reader).getAsJsonObject();
        }
        for (JsonElement element : array(root, "categories")) {
            JsonObject json = element.getAsJsonObject();
            store.putCategory(new OverlayCategory(string(json, "id", null), string(json, "name", string(json, "id", null)), color(json, "color", 0xFFFFFFFF),
                    !json.has("defaultVisible") || json.get("defaultVisible").getAsBoolean(), json.has("sortOrder") ? json.get("sortOrder").getAsInt() : 0));
        }
        JsonObject worlds = root.has("worlds") ? root.getAsJsonObject("worlds") : new JsonObject();
        for (Map.Entry<String, JsonElement> world : worlds.entrySet()) {
            JsonObject worldJson = world.getValue().getAsJsonObject();
            for (JsonElement element : array(worldJson, "regions")) {
                store.putRegion(world.getKey(), region(element.getAsJsonObject()));
            }
            for (JsonElement element : array(worldJson, "markers")) {
                JsonObject json = element.getAsJsonObject();
                String icon = string(json, "icon", "");
                String hash = icon.isEmpty() ? "" : iconsByName.getOrDefault(icon.toLowerCase(Locale.ROOT), "");
                if (!icon.isEmpty() && hash.isEmpty()) {
                    throw new IllegalArgumentException("Unknown icon '" + icon + "' in marker " + string(json, "id", null));
                }
                store.putMarker(world.getKey(), new OverlayMarker(string(json, "id", null), string(json, "category", ""), string(json, "label", ""), string(json, "tooltip", ""),
                        json.get("x").getAsInt(), json.has("y") ? json.get("y").getAsInt() : 64, json.get("z").getAsInt(), hash, color(json, "color", 0xFFFFFFFF)));
            }
        }
    }

    private static OverlayRegion region(JsonObject json) {
        OverlayRegion.Shape shape;
        if (json.has("rect")) {
            JsonArray a = json.getAsJsonArray("rect");
            shape = new OverlayRegion.Rectangle(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt());
        } else if (json.has("circle")) {
            JsonArray a = json.getAsJsonArray("circle");
            shape = new OverlayRegion.Circle(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
        } else if (json.has("polygon")) {
            List<OverlayRegion.Point> points = new ArrayList<>();
            for (JsonElement point : json.getAsJsonArray("polygon")) {
                JsonArray p = point.getAsJsonArray();
                points.add(new OverlayRegion.Point(p.get(0).getAsInt(), p.get(1).getAsInt()));
            }
            shape = new OverlayRegion.Polygon(points);
        } else {
            throw new IllegalArgumentException("Region " + string(json, "id", null) + " needs rect, circle or polygon");
        }
        OverlayRegion.YRange yRange = null;
        if (json.has("minY") && json.has("maxY")) {
            yRange = new OverlayRegion.YRange(json.get("minY").getAsInt(), json.get("maxY").getAsInt());
        } else if (json.has("y")) {
            yRange = new OverlayRegion.YRange(json.get("y").getAsInt(), json.get("y").getAsInt());
        }
        return new OverlayRegion(string(json, "id", null), string(json, "category", ""), string(json, "label", ""), string(json, "tooltip", ""),
                color(json, "fill", 0x4000FF00), color(json, "stroke", 0xFF00FF00), shape, yRange);
    }

    private static JsonArray array(JsonObject json, String key) {
        return json.has(key) ? json.getAsJsonArray(key) : new JsonArray();
    }

    private static String string(JsonObject json, String key, String fallback) {
        if (!json.has(key)) {
            if (fallback == null) {
                throw new IllegalArgumentException("Missing '" + key + "' in " + json);
            }
            return fallback;
        }
        return json.get(key).getAsString();
    }

    private static int color(JsonObject json, String key, int fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        String value = json.get(key).getAsString().trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        long parsed = Long.parseLong(value, 16);
        return value.length() <= 6 ? (int) (parsed | 0xFF000000L) : (int) parsed;
    }
}
