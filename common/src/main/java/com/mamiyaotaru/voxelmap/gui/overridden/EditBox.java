package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

public class EditBox extends net.minecraft.client.gui.components.EditBox {
    private final Font font;
    private Component hint;
    private Tooltip tooltip;
    private boolean bordered = true;

    public EditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        this.font = font;
    }

    public EditBox(Font font, int x, int y, int width, int height, net.minecraft.client.gui.components.EditBox previous, Component message) {
        super(font, x, y, width, height, previous, message);
        this.font = font;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void setPosition(int x, int y) {
        setX(x);
        this.y = y;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void setRectangle(int width, int height, int x, int y) {
        setWidth(width);
        this.height = height;
        setPosition(x, y);
    }

    public int getRight() {
        return x + width;
    }

    public int getBottom() {
        return y + height;
    }

    public boolean isHovered() {
        return isHovered;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
    }

    @Override
    public void setBordered(boolean bordered) {
        super.setBordered(bordered);
        this.bordered = bordered;
    }

    public void setHint(Component hint) {
        this.hint = hint;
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

    @Override
    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        super.renderButton(pose, mouseX, mouseY, delta);
        if (hint != null && isVisible() && getValue().isEmpty() && !isFocused()) {
            int textX = bordered ? x + 4 : x;
            int textY = bordered ? y + (height - 8) / 2 : y;
            font.drawShadow(pose, hint, textX, textY, 0xE0E0E0);
        }
    }
}
