package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;

public final class VoxelMapForgeClientMod {
    private static ForgeEvents events;

    private VoxelMapForgeClientMod() {
    }

    public static void init() {
        ForgePacketHandler.registerClient();
        MultiLoaderManager.setModApiBride(new ForgeModApiBridge());
        MultiLoaderManager.setPacketBridge(new ForgePacketBridge());
        MultiLoaderManager.setPackRegistrar(new ForgePackRegistrar());
        events = new ForgeEvents();
        MultiLoaderManager.setEvents(events);
    }

    public static void postInit() {
        events.postInit();
    }
}
