package com.mamiyaotaru.voxelmap.gui.overridden;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;

public abstract class VoxelMapSelectionList<E extends VoxelMapSelectionList.Entry<E>> extends AbstractSelectionList<E> {
    public VoxelMapSelectionList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
        super(minecraft, width, height, y, itemHeight);
    }

    protected int addEntry(E entry, int height) {
        entry.preferredHeight = height;
        return addEntry(entry);
    }

    public void updateSizeAndPosition(int width, int height, int x, int y) {
        setSize(width, height);
        setPosition(x, y);
        clampScrollAmount();
    }

    protected void scrollToEntry(E entry) {
        ensureVisible(entry);
    }

    protected int scrollBarX() {
        return getRowRight() + 6;
    }

    @Override
    protected int getScrollbarPosition() {
        return scrollBarX();
    }

    protected boolean entriesCanBeSelected() {
        return true;
    }

    @Override
    protected boolean isSelectedItem(int index) {
        return entriesCanBeSelected() && super.isSelectedItem(index);
    }

    public abstract static class Entry<E extends Entry<E>> extends AbstractSelectionList.Entry<E> {
        private int x;
        private int y;
        private int width;
        private int height;
        protected int preferredHeight = -1;

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
            this.x = left - 2;
            this.y = top - 2;
            this.width = width;
            this.height = preferredHeight > 0 ? preferredHeight : height + 4;
            renderContent(graphics, mouseX, mouseY, hovered, delta);
        }

        public abstract void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta);

        public void visitWidgets(Consumer<AbstractWidget> consumer) {
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }

        public int getX() {
            return x;
        }

        public int getY() {
            return y;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        public int getRight() {
            return x + width;
        }

        public int getBottom() {
            return y + height;
        }

        public int getContentX() {
            return x + 2;
        }

        public int getContentY() {
            return y + 2;
        }

        public int getContentWidth() {
            return width - 4;
        }

        public int getContentHeight() {
            return height - 4;
        }

        public int getContentRight() {
            return getContentX() + getContentWidth();
        }

        public int getContentBottom() {
            return getContentY() + getContentHeight();
        }

        public int getContentXMiddle() {
            return getContentX() + getContentWidth() / 2;
        }

        public int getContentYMiddle() {
            return getContentY() + getContentHeight() / 2;
        }
    }
}
