package com.mamiyaotaru.voxelmap.fabric;

import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class FabricPacketHandler {
    private FabricPacketHandler() {
    }

    private static void initCommon() {
        // Register Settings
        PayloadTypeRegistry.playS2C().register(VoxelMapSettingsPayload.PACKET_ID, VoxelMapSettingsPayload.PACKET_CODEC);
        PayloadTypeRegistry.configurationS2C().register(VoxelMapSettingsPayload.PACKET_ID, VoxelMapSettingsPayload.PACKET_CODEC);

        // Register World ID
        PayloadTypeRegistry.playS2C().register(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC);
        PayloadTypeRegistry.configurationS2C().register(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC);
        PayloadTypeRegistry.playC2S().register(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC);
        PayloadTypeRegistry.configurationC2S().register(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC);

        PayloadTypeRegistry.playS2C().register(VoxelMapOverlayPayload.PACKET_ID, VoxelMapOverlayPayload.PACKET_CODEC);
        PayloadTypeRegistry.playC2S().register(VoxelMapIconRequestPayload.PACKET_ID, VoxelMapIconRequestPayload.PACKET_CODEC);
    }

    public static void initClient() {
        initCommon();

        // Receive Settings
        ClientPlayNetworking.registerGlobalReceiver(VoxelMapSettingsPayload.PACKET_ID, (payload, ignored) -> VoxelMapSettingsPayload.parse(payload));
        ClientConfigurationNetworking.registerGlobalReceiver(VoxelMapSettingsPayload.PACKET_ID, (payload, ignored) -> VoxelMapSettingsPayload.parse(payload));

        // Receive WorldID
        ClientPlayNetworking.registerGlobalReceiver(VoxelMapWorldIdPayload.PACKET_ID, (payload, ignored) -> VoxelMapWorldIdPayload.parse(payload));
        ClientConfigurationNetworking.registerGlobalReceiver(VoxelMapWorldIdPayload.PACKET_ID, (payload, ignored) -> VoxelMapWorldIdPayload.parse(payload));

        ClientPlayNetworking.registerGlobalReceiver(VoxelMapOverlayPayload.PACKET_ID, (payload, ignored) -> OverlayManager.receive(payload.data()));
    }

    public static void initServer() {
        initCommon();
    }
}
