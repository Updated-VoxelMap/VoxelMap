package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;

public abstract class AbstractSliderButton extends net.minecraft.client.gui.components.AbstractSliderButton {
    private Tooltip tooltip;

    public AbstractSliderButton(int x, int y, int width, int height, Component message, double value) {
        super(x, y, width, height, message, value);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public boolean isHovered() {
        return isHovered;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
    }

    public void setTooltip(Tooltip tooltip) {
        this.tooltip = tooltip;
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        super.render(pose, mouseX, mouseY, delta);
        Tooltip.update(tooltip, this, mouseX, mouseY);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        render(graphics.pose(), mouseX, mouseY, delta);
    }
}
