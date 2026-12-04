package com.mamiyaotaru.voxelmap.server;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class VoxelmapServerSettings {
    public static final String RADAR_ALLOWED = "radarAllowed";
    public static final String RADAR_MOBS_ALLOWED = "radarMobsAllowed";
    public static final String RADAR_PLAYERS_ALLOWED = "radarPlayersAllowed";
    public static final String CAVES_ALLOWED = "cavesAllowed";
    public static final String MINIMAP_ALLOWED = "minimapAllowed";
    public static final String WORLDMAP_ALLOWED = "worldmapAllowed";
    public static final String WAYPOINTS_ALLOWED = "waypointsAllowed";
    public static final String DEATH_WAYPOINT_ALLOWED = "deathWaypointAllowed";
    public static final String TELEPORT_COMMAND = "teleportCommand";
    public static final String WORLD_NAME_SUFFIX = "worldNameSuffix";
    public static final String SERVER_IDENTITY = "serverIdentity";
    public static final String WORLD_DISPLAY_NAME = "worldDisplayName";
    public static final String REGIONS_ALLOWED = "regionsAllowed";
    public static final String MARKERS_ALLOWED = "markersAllowed";
    public static final String MINIMAP_CACHE_ALLOWED = "minimapCacheAllowed";
    public static final String CAVE_VIEW_ALLOWED = "caveViewAllowed";
    public static final String MAP_3D_ALLOWED = "map3dAllowed";
    public static final String NETHER_SCALE = "netherScale";
    public static final String LIVE_PLAYERS = "livePlayers";
    public static final String LIVE_PLAYERS_INTERVAL_TICKS = "livePlayersIntervalTicks";
    public static final String HIDE_SPECTATORS = "hideSpectators";
    public static final int DEFAULT_LIVE_PLAYERS_INTERVAL_TICKS = 30;

    private static final List<String> BOOLEAN_KEYS = ImmutableList.of(
            RADAR_ALLOWED,
            RADAR_MOBS_ALLOWED,
            RADAR_PLAYERS_ALLOWED,
            CAVES_ALLOWED,
            MINIMAP_ALLOWED,
            WORLDMAP_ALLOWED,
            WAYPOINTS_ALLOWED,
            DEATH_WAYPOINT_ALLOWED,
            REGIONS_ALLOWED,
            MARKERS_ALLOWED,
            MINIMAP_CACHE_ALLOWED,
            CAVE_VIEW_ALLOWED,
            MAP_3D_ALLOWED,
            LIVE_PLAYERS
    );
    private static final Set<String> KNOWN_KEYS = ImmutableSet.of(
            RADAR_ALLOWED,
            RADAR_MOBS_ALLOWED,
            RADAR_PLAYERS_ALLOWED,
            CAVES_ALLOWED,
            MINIMAP_ALLOWED,
            WORLDMAP_ALLOWED,
            WAYPOINTS_ALLOWED,
            DEATH_WAYPOINT_ALLOWED,
            REGIONS_ALLOWED,
            MARKERS_ALLOWED,
            MINIMAP_CACHE_ALLOWED,
            CAVE_VIEW_ALLOWED,
            MAP_3D_ALLOWED,
            TELEPORT_COMMAND,
            WORLD_NAME_SUFFIX,
            SERVER_IDENTITY,
            WORLD_DISPLAY_NAME,
            NETHER_SCALE,
            LIVE_PLAYERS,
            LIVE_PLAYERS_INTERVAL_TICKS,
            HIDE_SPECTATORS
    );

    private final Map<String, Boolean> booleanValues;
    private final boolean teleportCommandPresent;
    private final String teleportCommand;
    private final boolean worldNameSuffixPresent;
    private final String worldNameSuffix;
    private final boolean serverIdentityPresent;
    private final String serverIdentity;
    private final boolean worldDisplayNamePresent;
    private final String worldDisplayName;
    private final boolean netherScalePresent;
    private final Double netherScale;
    private final Integer livePlayersIntervalTicks;
    private final Boolean hideSpectators;

    private VoxelmapServerSettings(
            Map<String, Boolean> booleanValues,
            boolean teleportCommandPresent,
            String teleportCommand,
            boolean worldNameSuffixPresent,
            String worldNameSuffix,
            boolean serverIdentityPresent,
            String serverIdentity,
            boolean worldDisplayNamePresent,
            String worldDisplayName,
            boolean netherScalePresent,
            Double netherScale,
            Integer livePlayersIntervalTicks,
            Boolean hideSpectators
    ) {
        this.booleanValues = Collections.unmodifiableMap(new LinkedHashMap<>(booleanValues));
        this.teleportCommandPresent = teleportCommandPresent;
        this.teleportCommand = teleportCommand;
        this.worldNameSuffixPresent = worldNameSuffixPresent;
        this.worldNameSuffix = worldNameSuffix;
        this.serverIdentityPresent = serverIdentityPresent;
        this.serverIdentity = serverIdentity;
        this.worldDisplayNamePresent = worldDisplayNamePresent;
        this.worldDisplayName = worldDisplayName;
        this.netherScalePresent = netherScalePresent;
        this.netherScale = netherScale;
        this.livePlayersIntervalTicks = livePlayersIntervalTicks;
        this.hideSpectators = hideSpectators;
    }

    public static VoxelmapServerSettings defaults() {
        Map<String, Boolean> booleanValues = new LinkedHashMap<>();
        for (String key : BOOLEAN_KEYS) {
            booleanValues.put(key, !LIVE_PLAYERS.equals(key));
        }

        return new VoxelmapServerSettings(booleanValues, true, null, true, "", true, null, true, null, true, null, DEFAULT_LIVE_PLAYERS_INTERVAL_TICKS, true);
    }

    public static VoxelmapServerSettings fromJson(JsonObject json, String context) {
        Map<String, Boolean> booleanValues = new LinkedHashMap<>();
        boolean teleportCommandPresent = false;
        String teleportCommand = null;
        boolean worldNameSuffixPresent = false;
        String worldNameSuffix = null;
        boolean serverIdentityPresent = false;
        String serverIdentity = null;
        boolean worldDisplayNamePresent = false;
        String worldDisplayName = null;
        boolean netherScalePresent = false;
        Double netherScale = null;
        Integer livePlayersIntervalTicks = null;
        Boolean hideSpectators = null;

        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if (!KNOWN_KEYS.contains(key)) {
                throw new IllegalArgumentException("Unknown setting '" + key + "' in " + context);
            }

            if (BOOLEAN_KEYS.contains(key)) {
                booleanValues.put(key, readBoolean(value, key, context));
            } else if (TELEPORT_COMMAND.equals(key)) {
                teleportCommandPresent = true;
                teleportCommand = readNullableString(value, key, context);
            } else if (WORLD_NAME_SUFFIX.equals(key)) {
                worldNameSuffixPresent = true;
                worldNameSuffix = readString(value, key, context);
            } else if (SERVER_IDENTITY.equals(key)) {
                serverIdentityPresent = true;
                serverIdentity = readNullableString(value, key, context);
            } else if (WORLD_DISPLAY_NAME.equals(key)) {
                worldDisplayNamePresent = true;
                worldDisplayName = readNullableString(value, key, context);
            } else if (NETHER_SCALE.equals(key)) {
                netherScalePresent = true;
                netherScale = readNullablePositiveNumber(value, key, context);
            } else if (LIVE_PLAYERS_INTERVAL_TICKS.equals(key)) {
                livePlayersIntervalTicks = readInt(value, key, context, 5, 1200);
            } else if (HIDE_SPECTATORS.equals(key)) {
                hideSpectators = readBoolean(value, key, context);
            }
        }

        return new VoxelmapServerSettings(
                booleanValues,
                teleportCommandPresent,
                teleportCommand,
                worldNameSuffixPresent,
                worldNameSuffix,
                serverIdentityPresent,
                serverIdentity,
                worldDisplayNamePresent,
                worldDisplayName,
                netherScalePresent,
                netherScale,
                livePlayersIntervalTicks,
                hideSpectators
        );
    }

    public VoxelmapServerSettings merge(VoxelmapServerSettings override) {
        Map<String, Boolean> mergedBooleans = new LinkedHashMap<>(this.booleanValues);
        mergedBooleans.putAll(override.booleanValues);

        boolean mergedTeleportCommandPresent = this.teleportCommandPresent;
        String mergedTeleportCommand = this.teleportCommand;
        if (override.teleportCommandPresent) {
            mergedTeleportCommandPresent = true;
            mergedTeleportCommand = override.teleportCommand;
        }

        boolean mergedWorldNameSuffixPresent = this.worldNameSuffixPresent;
        String mergedWorldNameSuffix = this.worldNameSuffix;
        if (override.worldNameSuffixPresent) {
            mergedWorldNameSuffixPresent = true;
            mergedWorldNameSuffix = override.worldNameSuffix;
        }

        boolean mergedServerIdentityPresent = this.serverIdentityPresent;
        String mergedServerIdentity = this.serverIdentity;
        if (override.serverIdentityPresent) {
            mergedServerIdentityPresent = true;
            mergedServerIdentity = override.serverIdentity;
        }

        boolean mergedWorldDisplayNamePresent = this.worldDisplayNamePresent;
        String mergedWorldDisplayName = this.worldDisplayName;
        if (override.worldDisplayNamePresent) {
            mergedWorldDisplayNamePresent = true;
            mergedWorldDisplayName = override.worldDisplayName;
        }

        boolean mergedNetherScalePresent = this.netherScalePresent;
        Double mergedNetherScale = this.netherScale;
        if (override.netherScalePresent) {
            mergedNetherScalePresent = true;
            mergedNetherScale = override.netherScale;
        }

        return new VoxelmapServerSettings(
                mergedBooleans,
                mergedTeleportCommandPresent,
                mergedTeleportCommand,
                mergedWorldNameSuffixPresent,
                mergedWorldNameSuffix,
                mergedServerIdentityPresent,
                mergedServerIdentity,
                mergedWorldDisplayNamePresent,
                mergedWorldDisplayName,
                mergedNetherScalePresent,
                mergedNetherScale,
                override.livePlayersIntervalTicks != null ? override.livePlayersIntervalTicks : this.livePlayersIntervalTicks,
                override.hideSpectators != null ? override.hideSpectators : this.hideSpectators
        );
    }

    public JsonObject toConfigJson() {
        JsonObject json = new JsonObject();
        for (String key : BOOLEAN_KEYS) {
            if (booleanValues.containsKey(key)) {
                json.addProperty(key, booleanValues.get(key));
            }
        }

        if (teleportCommandPresent) {
            addNullableString(json, TELEPORT_COMMAND, teleportCommand);
        }

        if (worldNameSuffixPresent) {
            json.addProperty(WORLD_NAME_SUFFIX, worldNameSuffix);
        }

        if (serverIdentityPresent) {
            addNullableString(json, SERVER_IDENTITY, serverIdentity);
        }

        if (worldDisplayNamePresent) {
            addNullableString(json, WORLD_DISPLAY_NAME, worldDisplayName);
        }

        if (netherScalePresent) {
            addNullableNumber(json, NETHER_SCALE, netherScale);
        }

        if (livePlayersIntervalTicks != null) {
            json.addProperty(LIVE_PLAYERS_INTERVAL_TICKS, livePlayersIntervalTicks);
        }

        if (hideSpectators != null) {
            json.addProperty(HIDE_SPECTATORS, hideSpectators);
        }

        return json;
    }

    public JsonObject toClientSettingsJson(String worldId) {
        JsonObject json = new JsonObject();
        addNullableString(json, SERVER_IDENTITY, getServerIdentity());
        addNullableString(json, WORLD_DISPLAY_NAME, worldDisplayNamePresent ? worldDisplayName : null);
        json.addProperty("worldName", worldId + getWorldNameSuffix());
        for (String key : BOOLEAN_KEYS) {
            json.addProperty(key, getRequiredBoolean(key));
        }

        addNullableString(json, TELEPORT_COMMAND, getTeleportCommand());
        addNullableNumber(json, NETHER_SCALE, getNetherScale());
        return json;
    }

    public boolean isLivePlayersEnabled() {
        return Boolean.TRUE.equals(booleanValues.get(LIVE_PLAYERS));
    }

    public int getLivePlayersIntervalTicks() {
        return livePlayersIntervalTicks != null ? livePlayersIntervalTicks : DEFAULT_LIVE_PLAYERS_INTERVAL_TICKS;
    }

    public boolean isHideSpectators() {
        return !Boolean.FALSE.equals(hideSpectators);
    }

    private boolean getRequiredBoolean(String key) {
        Boolean value = booleanValues.get(key);
        if (value == null) {
            throw new IllegalStateException("Missing effective server setting '" + key + "'");
        }
        return value;
    }

    private String getTeleportCommand() {
        if (!teleportCommandPresent) {
            throw new IllegalStateException("Missing effective server setting '" + TELEPORT_COMMAND + "'");
        }
        return teleportCommand;
    }

    private String getServerIdentity() {
        if (!serverIdentityPresent) {
            throw new IllegalStateException("Missing effective server setting '" + SERVER_IDENTITY + "'");
        }
        return serverIdentity;
    }

    private Double getNetherScale() {
        if (!netherScalePresent) {
            throw new IllegalStateException("Missing effective server setting '" + NETHER_SCALE + "'");
        }
        return netherScale;
    }

    private String getWorldNameSuffix() {
        if (!worldNameSuffixPresent) {
            throw new IllegalStateException("Missing effective server setting '" + WORLD_NAME_SUFFIX + "'");
        }
        return worldNameSuffix;
    }

    private static boolean readBoolean(JsonElement value, String key, String context) {
        if (!value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a boolean");
        }

        JsonPrimitive primitive = value.getAsJsonPrimitive();
        if (!primitive.isBoolean()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a boolean");
        }

        return primitive.getAsBoolean();
    }

    private static int readInt(JsonElement value, String key, String context, int min, int max) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a whole number");
        }

        double number = value.getAsDouble();
        if (number != Math.rint(number) || number < min || number > max) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a whole number from " + min + " to " + max);
        }

        return (int) number;
    }

    private static Double readNullablePositiveNumber(JsonElement value, String key, String context) {
        if (value.isJsonNull()) {
            return null;
        }

        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a number or null");
        }

        double number = value.getAsDouble();
        if (!(number > 0) || Double.isInfinite(number)) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be positive");
        }

        return number;
    }

    private static String readNullableString(JsonElement value, String key, String context) {
        if (value.isJsonNull()) {
            return null;
        }

        return readString(value, key, context);
    }

    private static String readString(JsonElement value, String key, String context) {
        if (!value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a string");
        }

        JsonPrimitive primitive = value.getAsJsonPrimitive();
        if (!primitive.isString()) {
            throw new IllegalArgumentException("Setting '" + key + "' in " + context + " must be a string");
        }

        return primitive.getAsString();
    }

    private static void addNullableString(JsonObject json, String key, String value) {
        if (value == null) {
            json.add(key, JsonNull.INSTANCE);
        } else {
            json.addProperty(key, value);
        }
    }

    private static void addNullableNumber(JsonObject json, String key, Double value) {
        if (value == null) {
            json.add(key, JsonNull.INSTANCE);
        } else {
            json.addProperty(key, value);
        }
    }
}
