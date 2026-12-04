package com.mamiyaotaru.voxelmap.multiloader;

public interface PacketBridge {
    public void sendWorldIDPacket(String worldId);

    default void sendIconRequest(byte[] data) {
    }
}
