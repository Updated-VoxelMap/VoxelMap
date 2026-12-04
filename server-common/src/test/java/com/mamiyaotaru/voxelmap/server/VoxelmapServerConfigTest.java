package com.mamiyaotaru.voxelmap.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class VoxelmapServerConfigTest {
    private static final Gson GSON = new Gson();

    @Test
    void defaultConfigCreatesCompleteClientJson() {
        JsonObject settings = VoxelmapServerConfig.defaults().createClientSettingsJson("minecraft:overworld");

        assertEquals("minecraft:overworld", settings.get("worldName").getAsString());
        assertTrue(settings.get("radarAllowed").getAsBoolean());
        assertTrue(settings.get("radarMobsAllowed").getAsBoolean());
        assertTrue(settings.get("radarPlayersAllowed").getAsBoolean());
        assertTrue(settings.get("cavesAllowed").getAsBoolean());
        assertTrue(settings.get("minimapAllowed").getAsBoolean());
        assertTrue(settings.get("worldmapAllowed").getAsBoolean());
        assertTrue(settings.get("waypointsAllowed").getAsBoolean());
        assertTrue(settings.get("deathWaypointAllowed").getAsBoolean());
        assertTrue(settings.get("regionsAllowed").getAsBoolean());
        assertTrue(settings.get("markersAllowed").getAsBoolean());
        assertTrue(settings.get("minimapCacheAllowed").getAsBoolean());
        assertTrue(settings.get("caveViewAllowed").getAsBoolean());
        assertTrue(settings.get("map3dAllowed").getAsBoolean());
        assertTrue(settings.has("netherScale"));
        assertTrue(settings.get("netherScale").isJsonNull());
        assertTrue(settings.has("teleportCommand"));
        assertTrue(settings.get("teleportCommand").isJsonNull());
        assertTrue(settings.has("serverIdentity"));
        assertTrue(settings.get("serverIdentity").isJsonNull());
        assertTrue(settings.get("worldDisplayName").isJsonNull());
        assertFalse(settings.has("worldNameSuffix"));
    }

    @Test
    void serverIdentityIsSentToClients() {
        VoxelmapServerConfig config = parseConfig("""
                {
                  "defaultConfig": {
                    "serverIdentity": "example-network"
                  },
                  "worldOverrides": [
                    {
                      "worlds": ["minecraft:the_nether"],
                      "settings": {
                        "serverIdentity": "example-nether"
                      }
                    }
                  ]
                }
                """);

        assertEquals("example-network", config.createClientSettingsJson("minecraft:overworld").get("serverIdentity").getAsString());
        assertEquals("example-nether", config.createClientSettingsJson("minecraft:the_nether").get("serverIdentity").getAsString());
    }

    @Test
    void worldDisplayNameIsSentToClients() {
        VoxelmapServerConfig config = parseConfig("""
                {
                  "defaultConfig": {
                    "worldDisplayName": "Emrion Vanilla"
                  },
                  "worldOverrides": [
                    {
                      "worlds": ["minecraft:the_nether"],
                      "settings": {
                        "worldDisplayName": "Emrion Nether"
                      }
                    }
                  ]
                }
                """);

        assertEquals("Emrion Vanilla", config.createClientSettingsJson("minecraft:overworld").get("worldDisplayName").getAsString());
        assertEquals("Emrion Nether", config.createClientSettingsJson("minecraft:the_nether").get("worldDisplayName").getAsString());
        assertTrue(config.toJson().getAsJsonObject("defaultConfig").has("worldDisplayName"));
    }

    @Test
    void overrideMergesOnlyConfiguredValues() {
        VoxelmapServerConfig config = parseConfig("""
                {
                  "defaultConfig": {
                    "radarAllowed": true,
                    "radarMobsAllowed": true,
                    "radarPlayersAllowed": true,
                    "cavesAllowed": true,
                    "minimapAllowed": true,
                    "worldmapAllowed": true,
                    "waypointsAllowed": true,
                    "deathWaypointAllowed": true,
                    "teleportCommand": null,
                    "worldNameSuffix": ""
                  },
                  "worldOverrides": [
                    {
                      "worlds": ["minecraft:overworld"],
                      "settings": {
                        "radarAllowed": false,
                        "worldNameSuffix": "_custom"
                      }
                    }
                  ]
                }
                """);

        JsonObject settings = config.createClientSettingsJson("minecraft:overworld");

        assertEquals("minecraft:overworld_custom", settings.get("worldName").getAsString());
        assertFalse(settings.get("radarAllowed").getAsBoolean());
        assertTrue(settings.get("radarMobsAllowed").getAsBoolean());
        assertTrue(settings.get("teleportCommand").isJsonNull());
    }

    @Test
    void duplicateWorldOverridesFail() {
        JsonObject root = GSON.fromJson("""
                {
                  "defaultConfig": {},
                  "worldOverrides": [
                    {
                      "worlds": ["minecraft:overworld"],
                      "settings": {
                        "radarAllowed": false
                      }
                    },
                    {
                      "worlds": ["minecraft:overworld"],
                      "settings": {
                        "cavesAllowed": false
                      }
                    }
                  ]
                }
                """, JsonObject.class);

        assertThrows(IllegalArgumentException.class, () -> VoxelmapServerConfig.fromJson(root));
    }

    @Test
    void newFeatureSettingsAndNetherScaleAreSentToClients() {
        VoxelmapServerConfig config = parseConfig("""
                {
                  "defaultConfig": {
                    "regionsAllowed": false,
                    "map3dAllowed": false,
                    "netherScale": 8
                  },
                  "worldOverrides": [
                    {
                      "worlds": ["minecraft:the_nether"],
                      "settings": {
                        "markersAllowed": false,
                        "netherScale": null
                      }
                    }
                  ]
                }
                """);

        JsonObject overworld = config.createClientSettingsJson("minecraft:overworld");
        assertFalse(overworld.get("regionsAllowed").getAsBoolean());
        assertFalse(overworld.get("map3dAllowed").getAsBoolean());
        assertTrue(overworld.get("markersAllowed").getAsBoolean());
        assertTrue(overworld.get("caveViewAllowed").getAsBoolean());
        assertEquals(8.0, overworld.get("netherScale").getAsDouble());

        JsonObject nether = config.createClientSettingsJson("minecraft:the_nether");
        assertFalse(nether.get("markersAllowed").getAsBoolean());
        assertTrue(nether.get("netherScale").isJsonNull());
    }

    @Test
    void defaultConfigFileContainsNewKeys() {
        JsonObject defaults = VoxelmapServerConfig.defaults().toJson().getAsJsonObject("defaultConfig");

        assertTrue(defaults.get("minimapCacheAllowed").getAsBoolean());
        assertTrue(defaults.has("netherScale"));
        assertTrue(defaults.get("netherScale").isJsonNull());
        assertEquals(VoxelmapServerConfig.defaults().toJson(), VoxelmapServerConfig.fromJson(VoxelmapServerConfig.defaults().toJson()).toJson());
    }

    @Test
    void invalidNetherScaleFails() {
        for (String value : new String[]{"0", "-1", "\"8\"", "true"}) {
            JsonObject root = GSON.fromJson("{\"defaultConfig\": {\"netherScale\": " + value + "}}", JsonObject.class);
            assertThrows(IllegalArgumentException.class, () -> VoxelmapServerConfig.fromJson(root), value);
        }
    }

    @Test
    void livePlayersDefaultOffAndOverridablePerWorld() {
        assertFalse(VoxelmapServerConfig.defaults().effectiveSettings("minecraft:overworld").isLivePlayersEnabled());
        assertFalse(VoxelmapServerConfig.defaults().createClientSettingsJson("minecraft:overworld").get("livePlayers").getAsBoolean());
        VoxelmapServerConfig config = parseConfig("""
                {
                  "defaultConfig": { "livePlayers": true, "livePlayersIntervalTicks": 40 },
                  "worldOverrides": [ { "worlds": ["minecraft:the_end"], "settings": { "livePlayers": false, "hideSpectators": false } } ]
                }
                """);
        assertTrue(config.effectiveSettings("minecraft:overworld").isLivePlayersEnabled());
        assertEquals(40, config.effectiveSettings("minecraft:overworld").getLivePlayersIntervalTicks());
        assertFalse(config.effectiveSettings("minecraft:the_end").isLivePlayersEnabled());
        assertEquals(40, config.effectiveSettings("minecraft:the_end").getLivePlayersIntervalTicks());
        assertTrue(VoxelmapServerConfig.defaults().effectiveSettings("minecraft:overworld").isHideSpectators());
        assertTrue(config.effectiveSettings("minecraft:overworld").isHideSpectators());
        assertFalse(config.effectiveSettings("minecraft:the_end").isHideSpectators());
        assertFalse(config.createClientSettingsJson("minecraft:overworld").has("hideSpectators"));
        assertEquals(config.toJson(), VoxelmapServerConfig.fromJson(config.toJson()).toJson());
        JsonObject bad = GSON.fromJson("{\"defaultConfig\": {\"livePlayersIntervalTicks\": 2}}", JsonObject.class);
        assertThrows(IllegalArgumentException.class, () -> VoxelmapServerConfig.fromJson(bad));
    }

    @Test
    void payloadEncoderWritesHeaderVarIntAndUtf8() {
        byte[] payload = VoxelmapSettingsPayloadEncoder.encode("{\"worldName\":\"minecraft:overworld\"}");
        byte[] jsonBytes = "{\"worldName\":\"minecraft:overworld\"}".getBytes(StandardCharsets.UTF_8);
        byte[] expected = new byte[2 + jsonBytes.length];
        expected[0] = 0;
        expected[1] = (byte) jsonBytes.length;
        System.arraycopy(jsonBytes, 0, expected, 2, jsonBytes.length);

        assertArrayEquals(expected, payload);
    }

    private static VoxelmapServerConfig parseConfig(String json) {
        return VoxelmapServerConfig.fromJson(GSON.fromJson(json, JsonObject.class));
    }
}
