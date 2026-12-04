package com.mamiyaotaru.voxelmap.gui.overridden;

import net.minecraft.util.text.ITextComponent;

public class PopupGuiButton extends Button {
    final IPopupGuiScreen parentScreen;

    public PopupGuiButton(int x, int y, int width, int height, ITextComponent message, OnPress onPress, IPopupGuiScreen parentScreen) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.parentScreen = parentScreen;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        boolean canHover = this.parentScreen.overPopup(mouseX, mouseY);
        if (!canHover) {
            mouseX = 0;
            mouseY = 0;
        }
        super.renderWidget(graphics, mouseX, mouseY, delta);
    }
}
