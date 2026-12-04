package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.input.Keyboard;

public abstract class AbstractSliderButton extends AbstractWidget {
    private Tooltip tooltip;
    protected double value;

    public AbstractSliderButton(int x, int y, int width, int height, ITextComponent message, double value) {
        super(x, y, width, height, message);
        this.value = value;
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

    @Override
    protected int getYImage(boolean hovered) {
        return 0;
    }

    @Override
    protected void renderBg(PoseStack pose, Minecraft minecraft, int mouseX, int mouseY) {
        GuiGraphics graphics = new GuiGraphics(pose);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int v = (this.isHovered() || this.isFocused() ? 2 : 1) * 20;
        graphics.blit(WIDGETS_LOCATION, this.x + (int) (this.value * (this.width - 8)), this.y, 0, 46 + v, 4, 20, 256, 256);
        graphics.blit(WIDGETS_LOCATION, this.x + (int) (this.value * (this.width - 8)) + 4, this.y, 196, 46 + v, 4, 20, 256, 256);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        this.setValueFromMouse(mouseX);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean left = keyCode == Keyboard.KEY_LEFT;
        if (left || keyCode == Keyboard.KEY_RIGHT) {
            float direction = left ? -1.0F : 1.0F;
            this.setValue(this.value + direction / (this.width - 8));
        }
        return false;
    }

    private void setValueFromMouse(double mouseX) {
        this.setValue((mouseX - (this.x + 4)) / (this.width - 8));
    }

    private void setValue(double value) {
        double previous = this.value;
        this.value = MathHelper.clamp(value, 0.0, 1.0);
        if (previous != this.value) {
            this.applyValue();
        }
        this.updateMessage();
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        this.setValueFromMouse(mouseX);
        super.onDrag(mouseX, mouseY, dragX, dragY);
    }

    @Override
    public void playDownSound(SoundHandler soundManager) {
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        super.playDownSound(Minecraft.getMinecraft().getSoundHandler());
    }

    protected abstract void updateMessage();

    protected abstract void applyValue();
}
