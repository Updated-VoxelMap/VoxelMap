package com.mamiyaotaru.voxelmap.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

public final class Window {
	private static final Window INSTANCE = new Window();

	private Window() {
	}

	public static Window get() {
		return INSTANCE;
	}

	public int getWidth() {
		return Minecraft.getMinecraft().displayWidth;
	}

	public int getHeight() {
		return Minecraft.getMinecraft().displayHeight;
	}

	public int getScreenWidth() {
		return this.getWidth();
	}

	public int getScreenHeight() {
		return this.getHeight();
	}

	public double getGuiScale() {
		return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaleFactor();
	}

	public int getGuiScaledWidth() {
		return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaledWidth();
	}

	public int getGuiScaledHeight() {
		return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaledHeight();
	}
}
