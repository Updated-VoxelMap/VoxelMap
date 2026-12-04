package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;

public class GuiScreenMinimap extends Screen {
    protected GuiScreenMinimap() { this (new TextComponent("")); }

    protected GuiScreenMinimap(Component title) {
        super (title);
    }

    @Override
    public void removed() { MapSettingsManager.instance.saveAll(); }

    public void added() {
    }

    @Override
    public final void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        GuiGraphics graphics = new GuiGraphics(pose);
        CursorTypes.beginFrame();
        Tooltip.clearPending();
        renderScreenBackground(graphics, mouseX, mouseY, delta);
        render(graphics, mouseX, mouseY, delta);
        Tooltip.renderPending(graphics, mouseX, mouseY);
        CursorTypes.endFrame();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics.pose(), mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(PoseStack pose) {
    }

    public void renderBackground(GuiGraphics graphics) {
    }

    public void renderScreenBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBlurredBackground(delta);
        renderMenuBackground(graphics);
    }

    protected void renderBlurredBackground(float partialTick) {
    }

    public void renderMenuBackground(GuiGraphics graphics) {
        super.renderBackground(graphics.pose());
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

    @Override
    public void setFocused(GuiEventListener listener) {
        GuiEventListener previous = getFocused();
        if (previous != listener && previous instanceof net.minecraft.client.gui.components.EditBox) {
            Focus.set(previous, false);
        }
        if (listener instanceof net.minecraft.client.gui.components.EditBox) {
            Focus.set(listener, true);
        }
        super.setFocused(listener);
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
