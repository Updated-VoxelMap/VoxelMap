package com.mamiyaotaru.voxelmap.gui.overridden;

import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiButtonText extends Button {
    private boolean editing;
    private final EditBox textField;

    public GuiButtonText(FontRenderer fontRenderer, int x, int y, int width, int height, ITextComponent message, OnPress onPress) {
        super (x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.textField = new EditBox(fontRenderer, x + 1, y + 1, width - 2, height - 2, new TextComponentString(""));
    }


    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (editing) {
            textField.render(graphics, mouseX, mouseY, delta);
            return;
        }
        super.renderWidget(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean pressed = super.mouseClicked(mouseX, mouseY, button);
        this.setEditing(pressed);
        return pressed;
    }

    public void setEditing(boolean editing) {
        this.editing = editing;
        if (editing) {
            this.setFocused(true);
        }

        textField.setFocused(editing);

        textField.setX(this.getX() + 1);
        textField.setY(this.getY() + 1);
        textField.setWidth(this.getWidth() - 2);
        textField.height = this.getHeight() - 2;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!(editing)) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode != Keyboard.KEY_RETURN && keyCode != Keyboard.KEY_NUMPADENTER && keyCode != Keyboard.KEY_TAB) {
            return textField.keyPressed(keyCode, scanCode, modifiers);
        }

        setEditing(false);
        return false;
    }


    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!(editing)) {
            return super.charTyped(codePoint, modifiers);
        }
        if (codePoint != '\r') {
            return textField.charTyped(codePoint, modifiers);
        }

        setEditing(false);
        return false;
    }

    public boolean isEditing() { return editing; }

    public void setText(String text) { textField.setValue(text); }

    public String getText() { return textField.getValue(); }
}
