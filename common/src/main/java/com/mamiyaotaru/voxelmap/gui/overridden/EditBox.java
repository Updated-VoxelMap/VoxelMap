package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import com.mamiyaotaru.voxelmap.legacy.WorldRenderer;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import com.mamiyaotaru.voxelmap.legacy.Tessellator;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormats;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.MathHelper;
import net.minecraft.util.IChatComponent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class EditBox extends AbstractWidget {
    private final FontRenderer font;
    private IChatComponent hint;
    private Tooltip tooltip;
    private boolean bordered = true;
    private String value = "";
    private int maxLength = 32;
    private int frame;
    private boolean canLoseFocus = true;
    private boolean isEditable = true;
    private boolean shiftPressed;
    private int displayPos;
    private int cursorPos;
    private int highlightPos;
    private int textColor = 0xE0E0E0;
    private int textColorUneditable = 0x707070;
    private Consumer<String> responder;
    private Predicate<String> filter = Objects::nonNull;

    public EditBox(FontRenderer font, int x, int y, int width, int height, IChatComponent message) {
        this(font, x, y, width, height, null, message);
    }

    public EditBox(FontRenderer font, int x, int y, int width, int height, EditBox previous, IChatComponent message) {
        super(x, y, width, height, message);
        this.font = font;
        if (previous != null) {
            this.setValue(previous.getValue());
        }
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
        setX(x);
        this.y = y;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void setRectangle(int width, int height, int x, int y) {
        setWidth(width);
        this.height = height;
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

    public void setBordered(boolean bordered) {
        this.bordered = bordered;
    }

    public void setHint(IChatComponent hint) {
        this.hint = hint;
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

    public void setResponder(Consumer<String> responder) {
        this.responder = responder;
    }

    public void tick() {
        this.frame++;
    }

    public void setValue(String text) {
        if (this.filter.test(text)) {
            this.value = text.length() > this.maxLength ? text.substring(0, this.maxLength) : text;
            this.moveCursorToEnd();
            this.setHighlightPos(this.cursorPos);
            this.onValueChange(text);
        }
    }

    public String getValue() {
        return this.value;
    }

    public String getHighlighted() {
        int start = Math.min(this.cursorPos, this.highlightPos);
        int end = Math.max(this.cursorPos, this.highlightPos);
        return this.value.substring(start, end);
    }

    public void setFilter(Predicate<String> filter) {
        this.filter = filter;
    }

    public void insertText(String text) {
        int start = Math.min(this.cursorPos, this.highlightPos);
        int end = Math.max(this.cursorPos, this.highlightPos);
        int room = this.maxLength - this.value.length() - (start - end);
        String filtered = ChatAllowedCharacters.filerAllowedCharacters(text);
        int length = filtered.length();
        if (room < length) {
            filtered = filtered.substring(0, room);
            length = room;
        }
        String result = new StringBuilder(this.value).replace(start, end, filtered).toString();
        if (this.filter.test(result)) {
            this.value = result;
            this.setCursorPosition(start + length);
            this.setHighlightPos(this.cursorPos);
            this.onValueChange(this.value);
        }
    }

    private void onValueChange(String text) {
        if (this.responder != null) {
            this.responder.accept(text);
        }
    }

    private void deleteText(int amount) {
        if (GuiScreen.isCtrlKeyDown()) {
            this.deleteWords(amount);
        } else {
            this.deleteChars(amount);
        }
    }

    public void deleteWords(int amount) {
        if (!this.value.isEmpty()) {
            if (this.highlightPos != this.cursorPos) {
                this.insertText("");
            } else {
                this.deleteChars(this.getWordPosition(amount) - this.cursorPos);
            }
        }
    }

    public void deleteChars(int amount) {
        if (!this.value.isEmpty()) {
            if (this.highlightPos != this.cursorPos) {
                this.insertText("");
            } else {
                int target = this.getCursorPos(amount);
                int start = Math.min(target, this.cursorPos);
                int end = Math.max(target, this.cursorPos);
                if (start != end) {
                    String result = new StringBuilder(this.value).delete(start, end).toString();
                    if (this.filter.test(result)) {
                        this.value = result;
                        this.moveCursorTo(start);
                    }
                }
            }
        }
    }

    public int getWordPosition(int amount) {
        return this.getWordPosition(amount, this.getCursorPosition());
    }

    private int getWordPosition(int amount, int from) {
        int pos = from;
        boolean backwards = amount < 0;
        int count = Math.abs(amount);
        for (int i = 0; i < count; i++) {
            if (!backwards) {
                int length = this.value.length();
                pos = this.value.indexOf(32, pos);
                if (pos == -1) {
                    pos = length;
                } else {
                    while (pos < length && this.value.charAt(pos) == ' ') {
                        pos++;
                    }
                }
            } else {
                while (pos > 0 && this.value.charAt(pos - 1) == ' ') {
                    pos--;
                }
                while (pos > 0 && this.value.charAt(pos - 1) != ' ') {
                    pos--;
                }
            }
        }
        return pos;
    }

    public void moveCursor(int amount) {
        this.moveCursorTo(this.getCursorPos(amount));
    }

    private int getCursorPos(int amount) {
        return MathHelper.clamp_int(this.cursorPos + amount, 0, this.value.length());
    }

    public void moveCursorTo(int pos) {
        this.setCursorPosition(pos);
        if (!this.shiftPressed) {
            this.setHighlightPos(this.cursorPos);
        }
        this.onValueChange(this.value);
    }

    public void setCursorPosition(int pos) {
        this.cursorPos = MathHelper.clamp_int(pos, 0, this.value.length());
    }

    public void moveCursorToStart() {
        this.moveCursorTo(0);
    }

    public void moveCursorToEnd() {
        this.moveCursorTo(this.value.length());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.canConsumeInput()) {
            return false;
        }
        this.shiftPressed = GuiScreen.isShiftKeyDown();
        if (GuiScreenMinimap.isKeyComboCtrlA(keyCode)) {
            this.moveCursorToEnd();
            this.setHighlightPos(0);
            return true;
        } else if (GuiScreenMinimap.isKeyComboCtrlC(keyCode)) {
            GuiScreen.setClipboardString(this.getHighlighted());
            return true;
        } else if (GuiScreenMinimap.isKeyComboCtrlV(keyCode)) {
            if (this.isEditable) {
                this.insertText(GuiScreen.getClipboardString());
            }
            return true;
        } else if (GuiScreenMinimap.isKeyComboCtrlX(keyCode)) {
            GuiScreen.setClipboardString(this.getHighlighted());
            if (this.isEditable) {
                this.insertText("");
            }
            return true;
        }
        switch (keyCode) {
            case Keyboard.KEY_BACK:
                if (this.isEditable) {
                    this.shiftPressed = false;
                    this.deleteText(-1);
                    this.shiftPressed = GuiScreen.isShiftKeyDown();
                }
                return true;
            case Keyboard.KEY_DELETE:
                if (this.isEditable) {
                    this.shiftPressed = false;
                    this.deleteText(1);
                    this.shiftPressed = GuiScreen.isShiftKeyDown();
                }
                return true;
            case Keyboard.KEY_RIGHT:
                if (GuiScreen.isCtrlKeyDown()) {
                    this.moveCursorTo(this.getWordPosition(1));
                } else {
                    this.moveCursor(1);
                }
                return true;
            case Keyboard.KEY_LEFT:
                if (GuiScreen.isCtrlKeyDown()) {
                    this.moveCursorTo(this.getWordPosition(-1));
                } else {
                    this.moveCursor(-1);
                }
                return true;
            case Keyboard.KEY_HOME:
                this.moveCursorToStart();
                return true;
            case Keyboard.KEY_END:
                this.moveCursorToEnd();
                return true;
            default:
                return false;
        }
    }

    public boolean canConsumeInput() {
        return this.isVisible() && this.isFocused() && this.isEditable;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!this.canConsumeInput()) {
            return false;
        } else if (ChatAllowedCharacters.isAllowedCharacter(codePoint)) {
            if (this.isEditable) {
                this.insertText(Character.toString(codePoint));
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.isVisible()) {
            return false;
        }
        boolean inside = mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
        if (this.canLoseFocus) {
            this.setFocus(inside);
        }
        if (this.isFocused() && inside && button == 0) {
            int offset = MathHelper.floor_double(mouseX) - this.x;
            if (this.bordered) {
                offset -= 4;
            }
            String visible = this.font.trimStringToWidth(this.value.substring(this.displayPos), this.getInnerWidth());
            this.moveCursorTo(this.font.trimStringToWidth(visible, offset).length() + this.displayPos);
            return true;
        }
        return false;
    }

    public void setFocus(boolean focused) {
        this.setFocused(focused);
    }

    @Override
    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        if (!this.isVisible()) {
            return;
        }
        GuiGraphics graphics = new GuiGraphics(pose);
        if (this.bordered) {
            int border = this.isFocused() ? -1 : -6250336;
            graphics.fill(this.x - 1, this.y - 1, this.x + this.width + 1, this.y + this.height + 1, border);
            graphics.fill(this.x, this.y, this.x + this.width, this.y + this.height, -16777216);
        }
        int color = this.isEditable ? this.textColor : this.textColorUneditable;
        int cursor = this.cursorPos - this.displayPos;
        int highlight = this.highlightPos - this.displayPos;
        String visible = this.font.trimStringToWidth(this.value.substring(this.displayPos), this.getInnerWidth());
        boolean cursorVisible = cursor >= 0 && cursor <= visible.length();
        boolean blink = this.isFocused() && this.frame / 6 % 2 == 0 && cursorVisible;
        int textX = this.bordered ? this.x + 4 : this.x;
        int textY = this.bordered ? this.y + (this.height - 8) / 2 : this.y;
        int drawX = textX;
        if (highlight > visible.length()) {
            highlight = visible.length();
        }
        if (!visible.isEmpty()) {
            String head = cursorVisible ? visible.substring(0, cursor) : visible;
            drawX = graphics.drawString(this.font, head, textX, textY, color);
        }
        boolean insertMode = this.cursorPos < this.value.length() || this.value.length() >= this.maxLength;
        int cursorX = drawX;
        if (!cursorVisible) {
            cursorX = cursor > 0 ? textX + this.width : textX;
        } else if (insertMode) {
            cursorX = drawX - 1;
            drawX--;
        }
        if (!visible.isEmpty() && cursorVisible && cursor < visible.length()) {
            graphics.drawString(this.font, visible.substring(cursor), drawX, textY, color);
        }
        if (blink) {
            if (insertMode) {
                graphics.fill(cursorX, textY - 1, cursorX + 1, textY + 1 + 9, -3092272);
            } else {
                graphics.drawString(this.font, "_", cursorX, textY, color);
            }
        }
        if (highlight != cursor) {
            int highlightX = textX + this.font.getStringWidth(visible.substring(0, highlight));
            this.renderHighlight(graphics, cursorX, textY - 1, highlightX - 1, textY + 1 + 9);
        }
        if (hint != null && getValue().isEmpty() && !isFocused()) {
            graphics.drawString(this.font, hint, textX, textY, 0xE0E0E0);
        }
    }

    private void renderHighlight(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        if (x0 < x1) {
            int swap = x0;
            x0 = x1;
            x1 = swap;
        }
        if (y0 < y1) {
            int swap = y0;
            y0 = y1;
            y1 = swap;
        }
        if (x1 > this.x + this.width) {
            x1 = this.x + this.width;
        }
        if (x0 > this.x + this.width) {
            x0 = this.x + this.width;
        }
        graphics.applyPose();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        GlStateManager.color(0.0F, 0.0F, 255.0F, 255.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableColorLogic();
        GlStateManager.colorLogicOp(GL11.GL_OR_REVERSE);
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        buffer.pos(x0, y1, 0.0).endVertex();
        buffer.pos(x1, y1, 0.0).endVertex();
        buffer.pos(x1, y0, 0.0).endVertex();
        buffer.pos(x0, y0, 0.0).endVertex();
        tessellator.draw();
        GlStateManager.disableColorLogic();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.restorePose();
    }

    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        if (this.value.length() > maxLength) {
            this.value = this.value.substring(0, maxLength);
            this.onValueChange(this.value);
        }
    }

    public int getCursorPosition() {
        return this.cursorPos;
    }

    public void setTextColor(int color) {
        this.textColor = color;
    }

    public void setTextColorUneditable(int color) {
        this.textColorUneditable = color;
    }

    @Override
    public boolean changeFocus(boolean forward) {
        return this.visible && this.isEditable && super.changeFocus(forward);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.visible && mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
    }

    @Override
    protected void onFocusedChanged(boolean focused) {
        if (focused) {
            this.frame = 0;
        }
    }

    public void setEditable(boolean editable) {
        this.isEditable = editable;
    }

    public int getInnerWidth() {
        return this.bordered ? this.width - 8 : this.width;
    }

    public void setHighlightPos(int pos) {
        int length = this.value.length();
        this.highlightPos = MathHelper.clamp_int(pos, 0, length);
        if (this.font != null) {
            if (this.displayPos > length) {
                this.displayPos = length;
            }
            int inner = this.getInnerWidth();
            String visible = this.font.trimStringToWidth(this.value.substring(this.displayPos), inner);
            int end = visible.length() + this.displayPos;
            if (this.highlightPos == this.displayPos) {
                this.displayPos = this.displayPos - this.font.trimStringToWidth(this.value, inner, true).length();
            }
            if (this.highlightPos > end) {
                this.displayPos = this.displayPos + (this.highlightPos - end);
            } else if (this.highlightPos <= this.displayPos) {
                this.displayPos = this.displayPos - (this.displayPos - this.highlightPos);
            }
            this.displayPos = MathHelper.clamp_int(this.displayPos, 0, length);
        }
    }

    public void setCanLoseFocus(boolean canLoseFocus) {
        this.canLoseFocus = canLoseFocus;
    }

    public boolean isVisible() {
        return this.visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public int getScreenX(int pos) {
        return pos > this.value.length() ? this.x : this.x + this.font.getStringWidth(this.value.substring(0, pos));
    }
}
