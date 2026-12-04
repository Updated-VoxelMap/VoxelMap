package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.ITextComponent;

public class GuiMinimapControls extends GuiScreenMinimap {
    protected String screenTitle = "Controls";
    private GuiListKeys keymapList;

    public GuiMinimapControls(GuiScreen parent) {
        this.lastScreen = parent;
    }

    public void init() {
        this.addRenderableWidget(new Button.Builder(new TextComponentTranslation("gui.done"), button -> this.onClose()).bounds(this.getWidth() / 2 - 100, this.getHeight() - 26, 200, 20).build());
        this.screenTitle = I18n.format("key.category.voxelmap.controls.title");

        this.keymapList = new GuiListKeys(this);
        this.addRenderableWidget(this.keymapList);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.keymapList.keyEditing()) {
            return this.keymapList.keyPressed(keyCode, scanCode, modifiers);
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(this.getFont(), I18n.format("controls.minimap.unbind1"), this.getWidth() / 2, this.getHeight() - 62, 0xFFFFFFFF);
        graphics.drawCenteredString(this.getFont(), "§e" + I18n.format("controls.minimap.unbind2"), this.getWidth() / 2, this.getHeight() - 46, 0xFFFFFFFF);
        graphics.drawCenteredString(this.getFont(), this.screenTitle, this.getWidth() / 2, 20, 0xFFFFFFFF);
    }
}