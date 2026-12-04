package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.narration.NarrationElementOutput;

public abstract class VoxelMapSelectionList<E extends VoxelMapSelectionList.Entry<E>> extends AbstractSelectionList<E> {
    public VoxelMapSelectionList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
        super(minecraft, width, height, y, y + height, itemHeight);
        setRenderTopAndBottom(false);
        setRenderBackground(false);
    }

    @Override
    protected void renderBackground(PoseStack pose) {
        MenuStyle.listBackground(new GuiGraphics(pose), x0, y0, width, y1 - y0);
    }

    public int getX() {
        return x0;
    }

    public int getY() {
        return y0;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return y1 - y0;
    }

    public int getRight() {
        return x1;
    }

    public int getBottom() {
        return y1;
    }

    public void setX(int x) {
        setLeftPos(x);
    }

    public void setY(int y) {
        int height = getHeight();
        this.y0 = y;
        this.y1 = y + height;
    }

    public void setPosition(int x, int y) {
        setX(x);
        setY(y);
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.x1 = this.x0 + width;
        this.height = height;
        this.y1 = this.y0 + height;
    }

    protected void clampScrollAmount() {
        setScrollAmount(getScrollAmount());
    }

    @Override
    public final void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        render(new GuiGraphics(pose), mouseX, mouseY, delta);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderWidget(graphics, mouseX, mouseY, delta);
    }

    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.enableScissor(x0, y0, x1, y1);
        try {
            super.render(graphics.pose(), mouseX, mouseY, delta);
        } finally {
            graphics.disableScissor();
        }
        MenuStyle.separators(graphics, x0, y0, width, y1);
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        updateWidgetNarration(output);
    }

    protected void updateWidgetNarration(NarrationElementOutput output) {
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
        public final void render(PoseStack pose, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
            render(new GuiGraphics(pose), index, top, left, width, height, mouseX, mouseY, hovered, delta);
        }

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
