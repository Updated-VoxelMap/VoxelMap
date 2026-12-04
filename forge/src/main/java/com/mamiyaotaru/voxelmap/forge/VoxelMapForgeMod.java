package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;

@Mod(modid = VoxelConstants.MOD_ID, name = "VoxelMap", useMetadata = true, acceptedMinecraftVersions = "[1.7.10]", acceptableRemoteVersions = "*", guiFactory = "com.mamiyaotaru.voxelmap.forge.VoxelMapGuiFactory")
public class VoxelMapForgeMod {
    private VoxelMapForgeServerMod serverMod;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ForgePacketHandler.register();

        if (event.getSide().isClient()) {
            VoxelMapForgeClientMod.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide().isClient()) {
            VoxelMapForgeClientMod.postInit();
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        if (event.getServer().isDedicatedServer()) {
            if (serverMod == null) {
                serverMod = new VoxelMapForgeServerMod();
                serverMod.init();
            }
            serverMod.onServerStarting(event);
        }
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        if (serverMod != null) {
            serverMod.onServerStopped();
        }
    }
}
