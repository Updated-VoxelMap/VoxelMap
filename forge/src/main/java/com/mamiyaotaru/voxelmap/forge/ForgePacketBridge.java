package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.multiloader.PacketBridge;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public class ForgePacketBridge implements PacketBridge {
    @Override
    public void sendWorldIDPacket(String worldId) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            ForgePacketHandler.sendToServer(ForgePacketHandler.worldIdChannel(), connection.getConnection(), VoxelMapWorldIdPayload.PACKET_ID.id(), VoxelMapWorldIdPayload.PACKET_CODEC, new VoxelMapWorldIdPayload(worldId));
        }
    }

    @Override
    public void sendIconRequest(byte[] data) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            ForgePacketHandler.sendToServer(ForgePacketHandler.iconRequestChannel(), connection.getConnection(), VoxelMapIconRequestPayload.PACKET_ID.id(), VoxelMapIconRequestPayload.PACKET_CODEC, new VoxelMapIconRequestPayload(data));
        }
    }
}
