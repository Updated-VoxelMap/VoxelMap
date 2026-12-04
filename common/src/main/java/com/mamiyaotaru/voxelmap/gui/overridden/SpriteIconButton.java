package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.rendering.GuiSprites;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class SpriteIconButton extends Button {
    private final ResourceLocation sprite;
    private final int spriteWidth;
    private final int spriteHeight;

    private SpriteIconButton(int width, int height, Component message, OnPress onPress, ResourceLocation sprite, int spriteWidth, int spriteHeight) {
        super(0, 0, width, height, message, onPress, DEFAULT_NARRATION);
        this.sprite = sprite;
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
    }

    public static Builder builder(Component message, OnPress onPress, boolean iconOnly) {
        return new Builder(message, onPress);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        GuiSprites.Region region = GuiSprites.region(this.sprite);
        if (region != null && region.hoverOffset() > 0) {
            boolean hovered = this.isHoveredOrFocused();
            VoxelMapGuiGraphics.blitFloat(graphics, RenderPipelines.GUI_TEXTURED, region.texture(), getX(), getY(), getWidth(), getHeight(), region.u(0.0F), region.u(1.0F), region.v(0.0F, hovered), region.v(1.0F, hovered), this.active ? 0xFFFFFFFF : 0xFFA0A0A0);
            return;
        }
        super.renderWidget(graphics, mouseX, mouseY, delta);
        int x = getX() + (getWidth() - this.spriteWidth) / 2;
        int y = getY() + (getHeight() - this.spriteHeight) / 2;
        ResourceLocation texture = region != null ? this.sprite : GuiSprites.spriteTexture(this.sprite);
        VoxelMapGuiGraphics.blitFloat(graphics, RenderPipelines.GUI_TEXTURED, texture, x, y, this.spriteWidth, this.spriteHeight, 0.0F, 1.0F, 0.0F, 1.0F, this.active ? 0xFFFFFFFF : 0xFFA0A0A0);
    }

    @Override
    public void renderString(GuiGraphics graphics, Font font, int color) {
    }

    public static class Builder {
        private final Component message;
        private final OnPress onPress;
        private ResourceLocation sprite;
        private int spriteWidth;
        private int spriteHeight;
        private int width = 150;
        private int height = 20;

        private Builder(Component message, OnPress onPress) {
            this.message = message;
            this.onPress = onPress;
        }

        public Builder sprite(ResourceLocation sprite, int width, int height) {
            this.sprite = sprite;
            this.spriteWidth = width;
            this.spriteHeight = height;
            return this;
        }

        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public SpriteIconButton build() {
            return new SpriteIconButton(this.width, this.height, this.message, this.onPress, this.sprite, this.spriteWidth, this.spriteHeight);
        }
    }
}
