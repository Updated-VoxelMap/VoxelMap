package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;

@Mod(modid = VoxelConstants.MOD_ID, name = "VoxelMap", useMetadata = true, acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*", guiFactory = "com.mamiyaotaru.voxelmap.forge.VoxelMapGuiFactory")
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
