package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.MathHelper;

public class GameVariableAccessShim {
    public static WorldClient getWorld() {
        return Minecraft.getMinecraft().world;
    }

    public static int xCoord() {
        return MathHelper.floor(Minecraft.getMinecraft().getRenderViewEntity().posX);
    }

    public static int zCoord() {
        return MathHelper.floor(Minecraft.getMinecraft().getRenderViewEntity().posZ);
    }

    public static int yCoord() {
        return MathHelper.floor(Minecraft.getMinecraft().getRenderViewEntity().posY);
    }

    public static double xCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posX : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosX + (VoxelConstants.getMinecraft().getRenderViewEntity().posX - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosX) * VoxelConstants.getMinecraft().getRenderPartialTicks();
    }

    public static double zCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posZ : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosZ + (VoxelConstants.getMinecraft().getRenderViewEntity().posZ - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosZ) * VoxelConstants.getMinecraft().getRenderPartialTicks();
    }

    public static double yCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().getRenderViewEntity().posY : VoxelConstants.getMinecraft().getRenderViewEntity().prevPosY + (VoxelConstants.getMinecraft().getRenderViewEntity().posY - VoxelConstants.getMinecraft().getRenderViewEntity().prevPosY) * VoxelConstants.getMinecraft().getRenderPartialTicks();
    }

    public static float rotationYaw() {
        return VoxelConstants.getMinecraft().getRenderViewEntity().prevRotationYaw + (VoxelConstants.getMinecraft().getRenderViewEntity().rotationYaw - VoxelConstants.getMinecraft().getRenderViewEntity().prevRotationYaw) * VoxelConstants.getMinecraft().getRenderPartialTicks();
    }
}
