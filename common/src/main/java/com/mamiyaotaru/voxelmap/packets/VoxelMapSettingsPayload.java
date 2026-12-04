package com.mamiyaotaru.voxelmap.packets;

import com.github.bsideup.jabel.Desugar;
import com.google.gson.Gson;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

@Desugar
public record VoxelMapSettingsPayload(String settingsJson) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoxelMapSettingsPayload> PACKET_ID = new CustomPacketPayload.Type<>(new ResourceLocation(VoxelConstants.MOD_ID, "settings"));
    public static final StreamCodec<PacketBuffer, VoxelMapSettingsPayload> PACKET_CODEC = StreamCodec.ofMember(VoxelMapSettingsPayload::encode, VoxelMapSettingsPayload::decode);

    public static VoxelMapSettingsPayload decode(PacketBuffer buf) {
        buf.readByte();
        return new VoxelMapSettingsPayload(buf.readStringFromBuffer(32767));
    }

    public void encode(PacketBuffer buf) {
        buf.writeByte(0);
        buf.writeString(settingsJson);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

    public static void parse(VoxelMapSettingsPayload packet) {
        @SuppressWarnings("unchecked")
        Map<String, Object> settings = new Gson().fromJson(packet.settingsJson(), Map.class);
        for (Map.Entry<String, Object> entry : settings.entrySet()) {
            String setting = entry.getKey();
            Object value = entry.getValue();
            switch (setting) {
                case "serverIdentity" -> {
                    if (value == null || value instanceof String) {
                        String serverIdentity = (String) value;
                        Minecraft.getMinecraft().addScheduledTask(() -> {
                            if (serverIdentity != null && !serverIdentity.trim().isEmpty()) {
                                VoxelConstants.getLogger().info("Received server identity from settings: " + serverIdentity);
                            }

                            VoxelConstants.getVoxelMapInstance().setServerWorldIdentity(serverIdentity);
                        });
                    } else {
                        VoxelConstants.getLogger().warn("Invalid server identity: " + value);
                    }
                }
                case "worldName" -> {
                    if (value instanceof String worldName) {
                        Minecraft.getMinecraft().addScheduledTask(() -> {
                            VoxelConstants.getLogger().info("Received world name from settings: " + worldName);
                            VoxelConstants.getVoxelMapInstance().newSubWorldName(worldName, true);
                        });
                    } else {
                        VoxelConstants.getLogger().warn("Invalid world name: " + value);
                    }
                }
                case "radarAllowed" -> VoxelConstants.getVoxelMapInstance().getRadarOptions().radarAllowed = (Boolean) value;
                case "radarMobsAllowed" -> VoxelConstants.getVoxelMapInstance().getRadarOptions().radarMobsAllowed = (Boolean) value;
                case "radarPlayersAllowed" -> VoxelConstants.getVoxelMapInstance().getRadarOptions().radarPlayersAllowed = (Boolean) value;
                case "cavesAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().cavesAllowed = (Boolean) value;
                case "minimapAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().minimapAllowed = (Boolean) value;
                case "worldmapAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().worldmapAllowed = (Boolean) value;
                case "waypointsAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().waypointsAllowed = (Boolean) value;
                case "deathWaypointAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().deathWaypointAllowed = (Boolean) value;
                case "regionsAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().regionsAllowed = (Boolean) value;
                case "markersAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().markersAllowed = (Boolean) value;
                case "livePlayers" -> {
                    if (!Boolean.TRUE.equals(value)) {
                        Minecraft.getMinecraft().addScheduledTask(LivePlayers::clear);
                    }
                }
                case "minimapCacheAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().minimapCacheAllowed = (Boolean) value;
                case "caveViewAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().caveViewAllowed = (Boolean) value;
                case "map3dAllowed" -> VoxelConstants.getVoxelMapInstance().getMapOptions().map3dAllowed = (Boolean) value;
                case "netherScale" -> {
                    if (value == null) {
                        VoxelConstants.getVoxelMapInstance().getMapOptions().serverNetherScale = null;
                    } else if (value instanceof Number number && number.doubleValue() > 0.0) {
                        VoxelConstants.getVoxelMapInstance().getMapOptions().serverNetherScale = number.doubleValue();
                    } else {
                        VoxelConstants.getLogger().warn("Invalid nether scale: " + value);
                    }
                }
                case "worldDisplayName" -> {
                    if (value == null || value instanceof String) {
                        String displayName = (String) value;
                        Minecraft.getMinecraft().addScheduledTask(() -> {
                            VoxelConstants.getVoxelMapInstance().getMapOptions().serverWorldDisplayName = displayName;
                        });
                    } else {
                        VoxelConstants.getLogger().warn("Invalid world display name: " + value);
                    }
                }
                case "teleportCommand" -> VoxelConstants.getVoxelMapInstance().getMapOptions().serverTeleportCommand = (String) value;
                default -> VoxelConstants.getLogger().warn("Unknown configuration option " + setting);
            }
        }
    }
}
