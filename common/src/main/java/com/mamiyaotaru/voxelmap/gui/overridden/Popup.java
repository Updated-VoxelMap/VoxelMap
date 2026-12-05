package com.mamiyaotaru.voxelmap.gui.overridden;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.ArrayList;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class Popup {
    private final Font fontRendererObj;
    private int x;
    private int y;
    private final PopupEntry[] entries;
    private int w;
    private final int h;
    private final int clickedDirectX;
    private final int clickedDirectY;
    private boolean shouldClose;
    private final PopupGuiScreen parentGui;
    private final int padding = 6;

    public Popup(int x, int y, int directX, int directY, int minWidth, ArrayList<PopupEntry> entries, PopupGuiScreen parentGui) {
        this.fontRendererObj = VoxelConstants.getMinecraft().font;
        this.parentGui = parentGui;
        this.clickedDirectX = directX;
        this.clickedDirectY = directY;
        this.x = x - 1;
        this.y = y - 1;
        this.entries = new PopupEntry[entries.size()];
        entries.toArray(this.entries);
        this.w = minWidth;
        this.h = this.entries.length * 20;

        for (PopupEntry entry : this.entries) {
            int entryWidth = this.fontRendererObj.width(entry.name);
            if (entryWidth > this.w) {
                this.w = entryWidth;
            }
        }

        this.w += this.padding * 2;
        if (x + this.w > parentGui.width) {
            this.x = x - this.w + 2;
        }

        if (y + this.h > parentGui.height) {
            this.y = y - this.h + 2;
        }

    }

    public int getClickedDirectX() {
        return clickedDirectX;
    }

    public int getClickedDirectY() {
        return clickedDirectY;
    }

    public boolean clickedMe(double mouseX, double mouseY) {
        boolean clicked = mouseX > this.x && mouseX < (this.x + this.w) && mouseY > this.y && mouseY < (this.y + this.h);
        if (clicked) {
            for (int t = 0; t < this.entries.length; ++t) {
                if (this.entries[t].enabled) {
                    boolean entryClicked = mouseX >= this.x && mouseX <= (this.x + this.w) && mouseY >= (this.y + t * 20) && mouseY < (this.y + (t + 1) * 20);
                    if (entryClicked) {
                        this.shouldClose = this.entries[t].causesClose;
                        this.parentGui.popupAction(this, this.entries[t].action);
                    }
                }
            }
        }

        return clicked;
    }

    public boolean overMe(int x, int y) {
        return x > this.x && x < this.x + this.w && y > this.y && y < this.y + this.h;
    }

    public boolean shouldClose() {
        return this.shouldClose;
    }

    public void drawPopup(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        graphics.pose().pushPose();
        MenuStyle.panel(graphics, this.x, this.y, this.w, this.h);

        for (int t = 0; t < this.entries.length; ++t) {
            boolean hover = mouseX >= this.x && mouseX <= this.x + this.w && mouseY >= this.y + t * 20 && mouseY < this.y + (t + 1) * 20;
            if (hover && this.entries[t].enabled) {
                MenuStyle.hoverRow(graphics, this.x + 1, this.y + t * 20 + 1, this.w - 2, 18);
            }
            if (hover) {
                CursorTypes.request(CursorTypes.POINTING_HAND);
            }
            int color = !this.entries[t].enabled ? 0xFFA0A0A0 : (hover ? 0xFFFFFFA0 : 0xFFE0E0E0);
            graphics.drawString(this.fontRendererObj, this.entries[t].name, (this.x + this.padding), (this.y + this.padding + t * 20), color);
        }
        graphics.pose().popPose();
    }

    public static class PopupEntry {
        protected final String name;
        protected final int action;
        protected final boolean causesClose;
        protected final boolean enabled;

        public PopupEntry(String name, int action, boolean causesClose, boolean enabled) {
            this.name = name;
            this.action = action;
            this.causesClose = causesClose;
            this.enabled = enabled;
        }
    }
}
