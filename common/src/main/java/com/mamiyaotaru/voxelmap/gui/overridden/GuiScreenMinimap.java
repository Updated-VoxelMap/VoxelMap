package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GuiScreenMinimap extends Screen {
    protected GuiScreenMinimap() { this (Component.literal("")); }

    protected GuiScreenMinimap(Component title) {
        super (title);
    }

    @Override
    public void removed() { MapSettingsManager.instance.saveAll(); }

    @Override
    public void renderBackground(GuiGraphics graphics) {
    }

    public void renderScreenBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBlurredBackground(delta);
        renderMenuBackground(graphics);
    }

    protected void renderBlurredBackground(float partialTick) {
    }

    public void renderMenuBackground(GuiGraphics graphics) {
        super.renderBackground(graphics);
    }

    protected void renderTransparentBackground(GuiGraphics graphics) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
    }

    public void renderTooltip(GuiGraphics graphics, Component text, int x, int y) {
        if (!(text != null && text.getString() != null && !text.getString().isEmpty())) {
            return;
        }

        Tooltip tooltip = Tooltip.create(text);
        graphics.renderTooltip(this.getFont(), tooltip.toCharSequence(VoxelConstants.getMinecraft()), x, y);
    }

    public Font getFont() { return this.font; }

    @Override
    public List<? extends GuiEventListener> children() { return super.children(); }

    public int getWidth() { return width; }

    public int getHeight() { return height; }

    protected Screen lastScreen;

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.lastScreen);
    }
}
