package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.input.Keyboard;

public class Button extends AbstractWidget {
    public static final CreateNarration DEFAULT_NARRATION = Supplier::get;
    private Tooltip tooltip;
    protected final OnPress onPress;

    public Button(int x, int y, int width, int height, ITextComponent message, OnPress onPress, CreateNarration createNarration) {
        super(x, y, width, height, message);
        this.onPress = onPress;
    }

    public void onPress() {
        this.onPress.onPress(this);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        this.onPress();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.active || !this.visible) {
            return false;
        } else if (keyCode != Keyboard.KEY_RETURN && keyCode != Keyboard.KEY_SPACE && keyCode != Keyboard.KEY_NUMPADENTER) {
            return false;
        }
        this.playDownSound(Minecraft.getMinecraft().getSoundHandler());
        this.onPress();
        return true;
    }

    public static Builder builder(ITextComponent message, OnPress onPress) {
        return new Builder(message, onPress);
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

    public void setHeight(int height) {
        this.height = height;
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public void setRectangle(int width, int height, int x, int y) {
        setSize(width, height);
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

    public boolean isHoveredOrFocused() {
        return isHovered || isFocused();
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
    }

    public void setTooltip(Tooltip tooltip) {
        this.tooltip = tooltip;
    }

    public Tooltip getTooltip() {
        return tooltip;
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
        Minecraft minecraft = Minecraft.getMinecraft();
        GlStateManager.color(1.0F, 1.0F, 1.0F, this.alpha);
        int image = this.getYImage(this.isHoveredOrFocused());
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        graphics.blit(WIDGETS_LOCATION, this.x, this.y, 0, 46 + image * 20, this.width / 2, this.height, 256, 256);
        graphics.blit(WIDGETS_LOCATION, this.x + this.width / 2, this.y, 200 - this.width / 2, 46 + image * 20, this.width / 2, this.height, 256, 256);
        this.renderBg(graphics.pose(), minecraft, mouseX, mouseY);
        int color = this.active ? 0xFFFFFF : 0xA0A0A0;
        this.renderString(graphics, minecraft.fontRenderer, color | MathHelper.ceil(this.alpha * 255.0F) << 24);
    }

    public void renderString(GuiGraphics graphics, FontRenderer font, int color) {
        graphics.drawCenteredString(font, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2, color);
    }

    public interface OnPress {
        void onPress(Button button);
    }

    public interface CreateNarration {
        ITextComponent createNarrationMessage(Supplier<ITextComponent> defaultNarration);
    }

    public static class Builder {
        private final ITextComponent message;
        private final OnPress onPress;
        private Tooltip tooltip;
        private int x;
        private int y;
        private int width = 150;
        private int height = 20;
        private CreateNarration createNarration = DEFAULT_NARRATION;

        public Builder(ITextComponent message, OnPress onPress) {
            this.message = message;
            this.onPress = onPress;
        }

        public Builder pos(int x, int y) {
            this.x = x;
            this.y = y;
            return this;
        }

        public Builder width(int width) {
            this.width = width;
            return this;
        }

        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder bounds(int x, int y, int width, int height) {
            return pos(x, y).size(width, height);
        }

        public Builder tooltip(Tooltip tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public Builder createNarration(CreateNarration createNarration) {
            this.createNarration = createNarration;
            return this;
        }

        public Button build() {
            Button button = new Button(x, y, width, height, message, onPress, createNarration);
            button.setTooltip(tooltip);
            return button;
        }
    }
}
