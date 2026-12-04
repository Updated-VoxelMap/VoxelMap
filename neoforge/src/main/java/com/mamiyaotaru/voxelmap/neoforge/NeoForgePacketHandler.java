package com.mamiyaotaru.voxelmap.neoforge;

import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NeoForgePacketHandler {
    private NeoForgePacketHandler() {
    }

    public static void initCommon(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.commonToClient(VoxelMapSettingsPayload.PACKET_ID, VoxelMapSettingsPayload.PACKET_CODEC, (payload, ignored) -> VoxelMapSettingsPayload.parse(payload));
        registrar.commonBidirectional(VoxelMapWorldIdPayload.PACKET_ID, VoxelMapWorldIdPayload.PACKET_CODEC, (payload, context) -> {
            if (context.flow().isClientbound()) {
                VoxelMapWorldIdPayload.parse(payload);
            }
        });
        registrar.playToClient(VoxelMapOverlayPayload.PACKET_ID, VoxelMapOverlayPayload.PACKET_CODEC, (payload, ignored) -> OverlayManager.receive(payload.data()));
        registrar.playToServer(VoxelMapIconRequestPayload.PACKET_ID, VoxelMapIconRequestPayload.PACKET_CODEC, (ignored, ignored2) -> {
        });
    }
}
