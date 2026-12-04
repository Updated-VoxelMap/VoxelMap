package com.mamiyaotaru.voxelmap.fabric;

import com.mamiyaotaru.voxelmap.multiloader.PacketBridge;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class FabricPacketBridge implements PacketBridge {
    @Override
    public void sendWorldIDPacket(String worldId) {
        if (ClientPlayNetworking.canSend(VoxelMapWorldIdPayload.PACKET_ID.id())) {
            ClientPlayNetworking.send(VoxelMapWorldIdPayload.PACKET_ID.id(), FabricPacketHandler.encode(VoxelMapWorldIdPayload.PACKET_CODEC, new VoxelMapWorldIdPayload(worldId)));
        }
    }

    @Override
    public void sendIconRequest(byte[] data) {
        if (ClientPlayNetworking.canSend(VoxelMapIconRequestPayload.PACKET_ID.id())) {
            ClientPlayNetworking.send(VoxelMapIconRequestPayload.PACKET_ID.id(), FabricPacketHandler.encode(VoxelMapIconRequestPayload.PACKET_CODEC, new VoxelMapIconRequestPayload(data)));
        }
    }
}
