package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

public class Button extends net.minecraft.client.gui.components.Button {
    public static final CreateNarration DEFAULT_NARRATION = Supplier::get;
    private Tooltip tooltip;

    public Button(int x, int y, int width, int height, Component message, OnPress onPress, CreateNarration createNarration) {
        super(x, y, width, height, message, button -> onPress.onPress((Button) button));
    }

    public static Builder builder(Component message, OnPress onPress) {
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
        Minecraft minecraft = Minecraft.getInstance();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, WIDGETS_LOCATION);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
        int image = this.getYImage(this.isHoveredOrFocused());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        this.blit(graphics.pose(), this.x, this.y, 0, 46 + image * 20, this.width / 2, this.height);
        this.blit(graphics.pose(), this.x + this.width / 2, this.y, 200 - this.width / 2, 46 + image * 20, this.width / 2, this.height);
        this.renderBg(graphics.pose(), minecraft, mouseX, mouseY);
        int color = this.active ? 0xFFFFFF : 0xA0A0A0;
        this.renderString(graphics, minecraft.font, color | Mth.ceil(this.alpha * 255.0F) << 24);
    }

    public void renderString(GuiGraphics graphics, Font font, int color) {
        graphics.drawCenteredString(font, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2, color);
    }

    public interface OnPress {
        void onPress(Button button);
    }

    public interface CreateNarration {
        MutableComponent createNarrationMessage(Supplier<MutableComponent> defaultNarration);
    }

    public static class Builder {
        private final Component message;
        private final OnPress onPress;
        private Tooltip tooltip;
        private int x;
        private int y;
        private int width = 150;
        private int height = 20;
        private CreateNarration createNarration = DEFAULT_NARRATION;

        public Builder(Component message, OnPress onPress) {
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
