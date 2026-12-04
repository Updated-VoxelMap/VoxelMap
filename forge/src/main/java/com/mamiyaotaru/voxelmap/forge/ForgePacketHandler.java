package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;

public class ForgePacketHandler {
    private ForgePacketHandler() {
    }

    private static Channel<CustomPacketPayload> settingsChannel;
    private static Channel<CustomPacketPayload> worldIdChannel;
    private static Channel<CustomPacketPayload> overlayChannel;
    private static Channel<CustomPacketPayload> iconRequestChannel;

    public static void register() {
        settingsChannel = ChannelBuilder
                .named(VoxelMapSettingsPayload.PACKET_ID.id())
                .networkProtocolVersion(1)
                .clientAcceptedVersions((status, version) -> true)
                .serverAcceptedVersions((status, version) -> true)
                .payloadChannel()
                    .any()
                        .bidirectional()
                            .addMain(VoxelMapSettingsPayload.PACKET_ID, VoxelMapSettingsPayload.PACKET_CODEC, (payload, ignored) -> VoxelMapSettingsPayload.parse(payload))
                .build();

        worldIdChannel = ChannelBuilder
                .named(VoxelMapWorldIdPayload.PACKET_ID.id())
                .networkProtocolVersion(1)
                .clientAcceptedVersions((status, version) -> true)
                .serverAcceptedVersions((status, version) -> true)
                .payloadChannel()
                    .any()
                        .bidirectional()
                            .addMain(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC, (payload, ignored) -> VoxelMapWorldIdPayload.parse(payload))
                .build();

        overlayChannel = ChannelBuilder
                .named(VoxelMapOverlayPayload.PACKET_ID.id())
                .networkProtocolVersion(1)
                .clientAcceptedVersions((status, version) -> true)
                .serverAcceptedVersions((status, version) -> true)
                .payloadChannel()
                    .any()
                        .clientbound()
                            .addMain(VoxelMapOverlayPayload.PACKET_ID, VoxelMapOverlayPayload.PACKET_CODEC, (payload, ignored) -> OverlayManager.receive(payload.data()))
                .build();

        iconRequestChannel = ChannelBuilder
                .named(VoxelMapIconRequestPayload.PACKET_ID.id())
                .networkProtocolVersion(1)
                .clientAcceptedVersions((status, version) -> true)
                .serverAcceptedVersions((status, version) -> true)
                .payloadChannel()
                    .any()
                        .serverbound()
                            .addMain(VoxelMapIconRequestPayload.PACKET_ID, VoxelMapIconRequestPayload.PACKET_CODEC, (ignored, ignored2) -> {
                            })
                .build();
    }

    public static Channel<CustomPacketPayload> settingsChannel() {
        return settingsChannel;
    }

    public static Channel<CustomPacketPayload> worldIdChannel() {
        return worldIdChannel;
    }

    public static Channel<CustomPacketPayload> iconRequestChannel() {
        return iconRequestChannel;
    }
}
