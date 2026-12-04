package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.multiloader.PacketBridge;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import net.minecraft.client.Minecraft;

public class ForgePacketBridge implements PacketBridge {
    @Override
    public void sendWorldIDPacket(String worldId) {
        if (Minecraft.getMinecraft().getNetHandler() != null) {
            ForgePacketHandler.sendToServer(ForgePacketHandler.worldIdChannel(), VoxelMapWorldIdPayload.PACKET_ID.id(), VoxelMapWorldIdPayload.PACKET_CODEC, new VoxelMapWorldIdPayload(worldId));
        }
    }

    @Override
    public void sendIconRequest(byte[] data) {
        if (Minecraft.getMinecraft().getNetHandler() != null) {
            ForgePacketHandler.sendToServer(ForgePacketHandler.iconRequestChannel(), VoxelMapIconRequestPayload.PACKET_ID.id(), VoxelMapIconRequestPayload.PACKET_CODEC, new VoxelMapIconRequestPayload(data));
        }
    }
}
