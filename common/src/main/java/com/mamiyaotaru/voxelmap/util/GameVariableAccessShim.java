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
        return MathHelper.floor_double(Minecraft.getMinecraft().renderViewEntity.posX);
    }

    public static int zCoord() {
        return MathHelper.floor_double(Minecraft.getMinecraft().renderViewEntity.posZ);
    }

    public static int yCoord() {
        return MathHelper.floor_double(Minecraft.getMinecraft().renderViewEntity.boundingBox.minY);
    }

    public static double xCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().renderViewEntity.posX : VoxelConstants.getMinecraft().renderViewEntity.prevPosX + (VoxelConstants.getMinecraft().renderViewEntity.posX - VoxelConstants.getMinecraft().renderViewEntity.prevPosX) * Legacy.partialTicks();
    }

    public static double zCoordDouble() {
        return VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().renderViewEntity.posZ : VoxelConstants.getMinecraft().renderViewEntity.prevPosZ + (VoxelConstants.getMinecraft().renderViewEntity.posZ - VoxelConstants.getMinecraft().renderViewEntity.prevPosZ) * Legacy.partialTicks();
    }

    public static double yCoordDouble() {
        double yOffset = VoxelConstants.getMinecraft().renderViewEntity.yOffset;
        return (VoxelConstants.getMinecraft().currentScreen != null && VoxelConstants.getMinecraft().currentScreen.doesGuiPauseGame() ? VoxelConstants.getMinecraft().renderViewEntity.posY : VoxelConstants.getMinecraft().renderViewEntity.prevPosY + (VoxelConstants.getMinecraft().renderViewEntity.posY - VoxelConstants.getMinecraft().renderViewEntity.prevPosY) * Legacy.partialTicks()) - yOffset;
    }

    public static float rotationYaw() {
        return VoxelConstants.getMinecraft().renderViewEntity.prevRotationYaw + (VoxelConstants.getMinecraft().renderViewEntity.rotationYaw - VoxelConstants.getMinecraft().renderViewEntity.prevRotationYaw) * Legacy.partialTicks();
    }
}
