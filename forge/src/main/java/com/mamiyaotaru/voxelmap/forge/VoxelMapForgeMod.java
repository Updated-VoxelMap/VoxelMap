package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(VoxelConstants.MOD_ID)
public class VoxelMapForgeMod {
    private static IEventBus modBusGroup;

    public VoxelMapForgeMod() {
        FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
        VoxelMapForgeMod.modBusGroup = context.getModEventBus();
        ForgePacketHandler.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            VoxelMapForgeClientMod.init(context);
        }
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            new VoxelMapForgeServerMod().init();
        }
    }

    public static IEventBus getModBusGroup() {
        return modBusGroup;
    }
}
