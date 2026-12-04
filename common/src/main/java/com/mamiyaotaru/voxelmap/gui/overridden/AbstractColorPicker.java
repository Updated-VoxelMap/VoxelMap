package com.mamiyaotaru.voxelmap.gui.overridden;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.text.TextComponentString;

public abstract class AbstractColorPicker extends VoxelMapWidget {
    private final OnColorChange onColorChange;
    protected int color;

    public AbstractColorPicker(int x, int y, int width, int height, OnColorChange onColorChange) {
        super(x, y, width, height, new TextComponentString(""));
        this.onColorChange = onColorChange;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void setSize(int width, int height) {
        setWidth(width);
        setHeight(height);
    }

    public void setColor(int i) {
        updateColor(i);
    }

    protected void updateColor(int i) {
        if (i != color) {
            color = i;
            onColorChange.onColorChange(this);
        }
    }

    public int getColor() {
        return color;
    }

    @Override
    public void playDownSound(SoundHandler soundManager) {
    }

    public interface OnColorChange {
        void onColorChange(AbstractColorPicker picker);
    }
}
