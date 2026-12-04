package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.MathHelper;

public class GameVariableAccessShim {
    public static WorldClient getWorld() {
        return Minecraft.getMinecraft().theWorld;
    }

    public static int xCoord() {
        return MathHelper.floor_double(Minecraft.getMinecraft().getRenderViewEntity().posX);
    }

    public static int zCoord() {
        return MathHelper.floor_double(Minecraft.getMinecraft().getRenderViewEntity().posZ);
    }

    public static int yCoord() {
        return MathHelper.floor_double(Minecraft.getMinecraft().getRenderViewEntity().posY);
    }

    public static double xCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posX : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosX + (VoxelConstants.getMinecraft().getRenderViewEntity().posX - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosX) * Legacy.partialTicks();
    }

    public static double zCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posZ : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosZ + (VoxelConstants.getMinecraft().getRenderViewEntity().posZ - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosZ) * Legacy.partialTicks();
    }

    public static double yCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posY : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosY + (VoxelConstants.getMinecraft().getRenderViewEntity().posY - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosY) * Legacy.partialTicks();
    }

    public static float rotationYaw() {
        return VoxelConstants.getMinecraft().getRenderViewEntity().prevRotationYaw + (VoxelConstants.getMinecraft().getRenderViewEntity().rotationYaw - VoxelConstants.getMinecraft().getRenderViewEntity().prevRotationYaw) * Legacy.partialTicks();
    }
}
