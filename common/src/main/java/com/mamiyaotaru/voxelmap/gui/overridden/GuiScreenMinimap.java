package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Widget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class GuiScreenMinimap extends Screen {
    private static final ResourceLocation BLUR = new ResourceLocation("voxelmap", "shaders/post/menu_blur.json");
    private static PostChain blur;
    private static boolean blurFailed;
    private static int blurWidth;
    private static int blurHeight;
    private final List<Widget> renderables = new ArrayList<>();

    protected GuiScreenMinimap() { this (new TextComponent("")); }

    protected GuiScreenMinimap(Component title) {
        super (title);
    }

    @Override
    public void removed() { MapSettingsManager.instance.saveAll(); }

    public void added() {
    }

    @Override
    public void init(Minecraft minecraft, int width, int height) {
        renderables.clear();
        super.init(minecraft, width, height);
    }

    protected <T extends GuiEventListener & Widget> T addRenderableWidget(T widget) {
        renderables.add(widget);
        children.add(widget);
        return widget;
    }

    protected <T extends Widget> T addRenderableOnly(T widget) {
        renderables.add(widget);
        return widget;
    }

    protected void clearWidgets() {
        renderables.clear();
        buttons.clear();
        children.clear();
    }

    protected void removeWidget(GuiEventListener listener) {
        renderables.remove(listener);
        buttons.remove(listener);
        children.remove(listener);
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
        for (Widget renderable : renderables) {
            renderable.render(graphics.pose(), mouseX, mouseY, delta);
        }
        super.render(graphics.pose(), mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(PoseStack pose) {
    }

    public void renderBackground(GuiGraphics graphics) {
    }

    public void renderScreenBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            graphics.fillGradient(0, 0, this.width, this.height, 0xFF1C2129, 0xFF0B0D11);
        }
        renderBlurredBackground(delta);
        renderMenuBackground(graphics);
    }

    protected void renderBlurredBackground(float partialTick) {
        RenderTarget target = this.minecraft.getMainRenderTarget();
        if (blurFailed) {
            return;
        }
        try {
            if (blur == null) {
                blur = new PostChain(this.minecraft.getTextureManager(), this.minecraft.getResourceManager(), target, BLUR);
            }
            if (blurWidth != target.width || blurHeight != target.height) {
                blur.resize(target.width, target.height);
                blurWidth = target.width;
                blurHeight = target.height;
            }
        } catch (Exception e) {
            blurFailed = true;
            target.bindWrite(false);
            VoxelConstants.getLogger().warn("Menu blur unavailable", e);
            return;
        }
        blur.process(partialTick);
        target.bindWrite(false);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    public void renderMenuBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0x40000000);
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
