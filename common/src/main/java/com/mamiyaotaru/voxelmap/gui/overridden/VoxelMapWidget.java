package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public abstract class VoxelMapWidget extends AbstractWidget {
    private Tooltip tooltip;

    public VoxelMapWidget(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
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
    public final void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, delta);
    }

    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderButton(graphics.pose(), mouseX, mouseY, delta);
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        updateWidgetNarration(output);
    }

    protected void updateWidgetNarration(NarrationElementOutput output) {
    }

    public void visitWidgets(Consumer<AbstractWidget> consumer) {
        consumer.accept(this);
    }
}
