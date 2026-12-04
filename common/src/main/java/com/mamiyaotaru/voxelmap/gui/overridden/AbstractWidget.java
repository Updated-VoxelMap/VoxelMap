package com.mamiyaotaru.voxelmap.gui.overridden;

import org.lwjgl.opengl.GL11;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.IChatComponent;

public abstract class AbstractWidget implements Widget, GuiEventListener {
    public static final ResourceLocation WIDGETS_LOCATION = new ResourceLocation("textures/gui/widgets.png");
    protected int width;
    protected int height;
    public int x;
    public int y;
    private IChatComponent message;
    protected boolean isHovered;
    public boolean active = true;
    public boolean visible = true;
    protected float alpha = 1.0F;
    private boolean focused;

    public AbstractWidget(int x, int y, int width, int height, IChatComponent message) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.message = message;
    }

    public int getHeight() {
        return this.height;
    }

    protected int getYImage(boolean hovered) {
        int image = 1;
        if (!this.active) {
            image = 0;
        } else if (hovered) {
            image = 2;
        }
        return image;
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        if (this.visible) {
            this.isHovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            this.renderButton(pose, mouseX, mouseY, delta);
        }
    }

    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        Minecraft minecraft = Minecraft.getMinecraft();
        GuiGraphics graphics = new GuiGraphics(pose);
        GlStateManager.color(1.0F, 1.0F, 1.0F, this.alpha);
        int image = this.getYImage(this.isHovered());
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        graphics.blit(WIDGETS_LOCATION, this.x, this.y, 0, 46 + image * 20, this.width / 2, this.height, 256, 256);
        graphics.blit(WIDGETS_LOCATION, this.x + this.width / 2, this.y, 200 - this.width / 2, 46 + image * 20, this.width / 2, this.height, 256, 256);
        this.renderBg(pose, minecraft, mouseX, mouseY);
        int color = this.active ? 0xFFFFFF : 0xA0A0A0;
        graphics.drawCenteredString(minecraft.fontRenderer, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2, color | MathHelper.ceiling_float_int(this.alpha * 255.0F) << 24);
    }

    protected void renderBg(PoseStack pose, Minecraft minecraft, int mouseX, int mouseY) {
    }

    public void onClick(double mouseX, double mouseY) {
    }

    public void onRelease(double mouseX, double mouseY) {
    }

    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.active && this.visible && this.isValidClickButton(button) && this.clicked(mouseX, mouseY)) {
            this.playDownSound(Minecraft.getMinecraft().getSoundHandler());
            this.onClick(mouseX, mouseY);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.isValidClickButton(button)) {
            this.onRelease(mouseX, mouseY);
            return true;
        }
        return false;
    }

    protected boolean isValidClickButton(int button) {
        return button == 0;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.isValidClickButton(button)) {
            this.onDrag(mouseX, mouseY, dragX, dragY);
            return true;
        }
        return false;
    }

    protected boolean clicked(double mouseX, double mouseY) {
        return this.active && this.visible && mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
    }

    public boolean isHovered() {
        return this.isHovered || this.focused;
    }

    @Override
    public boolean changeFocus(boolean forward) {
        if (this.active && this.visible) {
            this.focused = !this.focused;
            this.onFocusedChanged(this.focused);
            return this.focused;
        }
        return false;
    }

    protected void onFocusedChanged(boolean focused) {
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.active && this.visible && mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
    }

    public void playDownSound(SoundHandler soundManager) {
        soundManager.playSound(PositionedSoundRecord.func_147674_a(new net.minecraft.util.ResourceLocation("gui.button.press"), 1.0F));
    }

    public int getWidth() {
        return this.width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    public void setMessage(IChatComponent message) {
        this.message = message;
    }

    public IChatComponent getMessage() {
        return this.message;
    }

    public boolean isFocused() {
        return this.focused;
    }

    protected void setFocused(boolean focused) {
        this.focused = focused;
    }
}
