package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

public abstract class AbstractSelectionList<E extends AbstractSelectionList.Entry<E>> extends AbstractContainerEventHandler implements Widget {
    protected final Minecraft minecraft;
    protected final int itemHeight;
    private final List<E> children = new TrackedList();
    protected int width;
    protected int height;
    protected int y0;
    protected int y1;
    protected int x1;
    protected int x0;
    protected boolean centerListVertically = true;
    private double scrollAmount;
    private boolean renderSelection = true;
    private boolean renderHeader;
    protected int headerHeight;
    private boolean scrolling;
    private E selected;

    public AbstractSelectionList(Minecraft minecraft, int width, int height, int y0, int y1, int itemHeight) {
        this.minecraft = minecraft;
        this.width = width;
        this.height = height;
        this.y0 = y0;
        this.y1 = y1;
        this.itemHeight = itemHeight;
        this.x0 = 0;
        this.x1 = width;
    }

    public void setRenderSelection(boolean renderSelection) {
        this.renderSelection = renderSelection;
    }

    protected void setRenderHeader(boolean renderHeader, int headerHeight) {
        this.renderHeader = renderHeader;
        this.headerHeight = renderHeader ? headerHeight : 0;
    }

    public int getRowWidth() {
        return 220;
    }

    public E getSelected() {
        return this.selected;
    }

    public void setSelected(E entry) {
        this.selected = entry;
    }

    public void setRenderBackground(boolean renderBackground) {
    }

    public void setRenderTopAndBottom(boolean renderTopAndBottom) {
    }

    @SuppressWarnings("unchecked")
    @Override
    public E getFocused() {
        return (E) super.getFocused();
    }

    @Override
    public final List<E> children() {
        return this.children;
    }

    protected final void clearEntries() {
        this.children.clear();
    }

    protected void replaceEntries(Collection<E> entries) {
        this.children.clear();
        this.children.addAll(entries);
    }

    protected E getEntry(int index) {
        return this.children().get(index);
    }

    protected int addEntry(E entry) {
        this.children.add(entry);
        return this.children.size() - 1;
    }

    protected int getItemCount() {
        return this.children().size();
    }

    protected boolean isSelectedItem(int index) {
        return Objects.equals(this.getSelected(), this.children().get(index));
    }

    protected final E getEntryAtPosition(double mouseX, double mouseY) {
        int halfRow = this.getRowWidth() / 2;
        int center = this.x0 + this.width / 2;
        int left = center - halfRow;
        int right = center + halfRow;
        int relY = MathHelper.floor_double(mouseY - this.y0) - this.headerHeight + (int) this.getScrollAmount() - 4;
        int index = relY / this.itemHeight;
        return mouseX < this.getScrollbarPosition() && mouseX >= left && mouseX <= right && index >= 0 && relY >= 0 && index < this.getItemCount() ? this.children().get(index) : null;
    }

    public void updateSize(int width, int height, int y0, int y1) {
        this.width = width;
        this.height = height;
        this.y0 = y0;
        this.y1 = y1;
        this.x0 = 0;
        this.x1 = width;
    }

    public void setLeftPos(int x) {
        this.x0 = x;
        this.x1 = x + this.width;
    }

    protected int getMaxPosition() {
        return this.getItemCount() * this.itemHeight + this.headerHeight;
    }

    protected void clickedHeader(int x, int y) {
    }

    protected void renderHeader(PoseStack pose, int x, int y) {
    }

    protected void renderBackground(PoseStack pose) {
    }

    protected void renderDecorations(PoseStack pose, int mouseX, int mouseY) {
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        this.renderBackground(pose);
        int scrollLeft = this.getScrollbarPosition();
        int scrollRight = scrollLeft + 6;
        int rowLeft = this.getRowLeft();
        int top = this.y0 + 4 - (int) this.getScrollAmount();
        if (this.renderHeader) {
            this.renderHeader(pose, rowLeft, top);
        }

        this.renderList(pose, rowLeft, top, mouseX, mouseY, delta);

        int maxScroll = this.getMaxScroll();
        if (maxScroll > 0) {
            GuiGraphics graphics = new GuiGraphics(pose);
            int barHeight = (int) ((float) ((this.y1 - this.y0) * (this.y1 - this.y0)) / this.getMaxPosition());
            barHeight = MathHelper.clamp_int(barHeight, 32, this.y1 - this.y0 - 8);
            int barTop = (int) this.getScrollAmount() * (this.y1 - this.y0 - barHeight) / maxScroll + this.y0;
            if (barTop < this.y0) {
                barTop = this.y0;
            }
            graphics.fill(scrollLeft, this.y0, scrollRight, this.y1, 0xFF000000);
            graphics.fill(scrollLeft, barTop, scrollRight, barTop + barHeight, 0xFF808080);
            graphics.fill(scrollLeft, barTop, scrollRight - 1, barTop + barHeight - 1, 0xFFC0C0C0);
        }

        this.renderDecorations(pose, mouseX, mouseY);
    }

    protected void centerScrollOn(E entry) {
        this.setScrollAmount(this.children().indexOf(entry) * this.itemHeight + this.itemHeight / 2 - (this.y1 - this.y0) / 2);
    }

    protected void ensureVisible(E entry) {
        int rowTop = this.getRowTop(this.children().indexOf(entry));
        int above = rowTop - this.y0 - 4 - this.itemHeight;
        if (above < 0) {
            this.scroll(above);
        }
        int below = this.y1 - rowTop - this.itemHeight - this.itemHeight;
        if (below < 0) {
            this.scroll(-below);
        }
    }

    private void scroll(int amount) {
        this.setScrollAmount(this.getScrollAmount() + amount);
    }

    public double getScrollAmount() {
        return this.scrollAmount;
    }

    public void setScrollAmount(double amount) {
        this.scrollAmount = MathHelper.clamp_double(amount, 0.0, this.getMaxScroll());
    }

    public int getMaxScroll() {
        return Math.max(0, this.getMaxPosition() - (this.y1 - this.y0 - 4));
    }

    protected void updateScrollingState(double mouseX, double mouseY, int button) {
        this.scrolling = button == 0 && mouseX >= this.getScrollbarPosition() && mouseX < this.getScrollbarPosition() + 6;
    }

    protected int getScrollbarPosition() {
        return this.width / 2 + 124;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.updateScrollingState(mouseX, mouseY, button);
        if (!this.isMouseOver(mouseX, mouseY)) {
            return false;
        }
        E entry = this.getEntryAtPosition(mouseX, mouseY);
        if (entry != null) {
            if (entry.mouseClicked(mouseX, mouseY, button)) {
                this.setFocused(entry);
                this.setDragging(true);
                return true;
            }
        } else if (button == 0) {
            this.clickedHeader((int) (mouseX - (this.x0 + this.width / 2 - this.getRowWidth() / 2)), (int) (mouseY - this.y0) + (int) this.getScrollAmount() - 4);
            return true;
        }
        return this.scrolling;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.getFocused() != null) {
            this.getFocused().mouseReleased(mouseX, mouseY, button);
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (super.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (button == 0 && this.scrolling) {
            if (mouseY < this.y0) {
                this.setScrollAmount(0.0);
            } else if (mouseY > this.y1) {
                this.setScrollAmount(this.getMaxScroll());
            } else {
                double max = Math.max(1, this.getMaxScroll());
                int span = this.y1 - this.y0;
                int bar = MathHelper.clamp_int((int) ((float) (span * span) / this.getMaxPosition()), 32, span - 8);
                double factor = Math.max(1.0, max / (span - bar));
                this.setScrollAmount(this.getScrollAmount() + dragY * factor);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        this.setScrollAmount(this.getScrollAmount() - amount * this.itemHeight / 2.0);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        } else if (keyCode == org.lwjgl.input.Keyboard.KEY_DOWN) {
            this.moveSelection(SelectionDirection.DOWN);
            return true;
        } else if (keyCode == org.lwjgl.input.Keyboard.KEY_UP) {
            this.moveSelection(SelectionDirection.UP);
            return true;
        }
        return false;
    }

    protected void moveSelection(SelectionDirection direction) {
        this.moveSelection(direction, entry -> true);
    }

    protected void refreshSelection() {
        E entry = this.getSelected();
        if (entry != null) {
            this.setSelected(entry);
            this.ensureVisible(entry);
        }
    }

    protected void moveSelection(SelectionDirection direction, Predicate<E> predicate) {
        int step = direction == SelectionDirection.UP ? -1 : 1;
        if (!this.children().isEmpty()) {
            int index = this.children().indexOf(this.getSelected());
            while (true) {
                int next = MathHelper.clamp_int(index + step, 0, this.getItemCount() - 1);
                if (index == next) {
                    break;
                }
                E entry = this.children().get(next);
                if (predicate.test(entry)) {
                    this.setSelected(entry);
                    this.ensureVisible(entry);
                    break;
                }
                index = next;
            }
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseY >= this.y0 && mouseY <= this.y1 && mouseX >= this.x0 && mouseX <= this.x1;
    }

    protected void renderList(PoseStack pose, int x, int y, int mouseX, int mouseY, float delta) {
        int count = this.getItemCount();
        GuiGraphics graphics = new GuiGraphics(pose);
        for (int index = 0; index < count; index++) {
            int rowTop = this.getRowTop(index);
            int rowBottom = this.getRowBottom(index);
            if (rowBottom >= this.y0 && rowTop <= this.y1) {
                int top = y + index * this.itemHeight + this.headerHeight;
                int contentHeight = this.itemHeight - 4;
                E entry = this.getEntry(index);
                int rowWidth = this.getRowWidth();
                if (this.renderSelection && this.isSelectedItem(index)) {
                    int left = this.x0 + this.width / 2 - rowWidth / 2;
                    int right = this.x0 + this.width / 2 + rowWidth / 2;
                    graphics.fill(left, top - 2, right, top + contentHeight + 2, this.isFocused() ? 0xFFFFFFFF : 0xFF808080);
                    graphics.fill(left + 1, top - 1, right - 1, top + contentHeight + 1, 0xFF000000);
                }
                int rowLeft = this.getRowLeft();
                entry.render(pose, index, rowTop, rowLeft, rowWidth, contentHeight, mouseX, mouseY, this.isMouseOver(mouseX, mouseY) && Objects.equals(this.getEntryAtPosition(mouseX, mouseY), entry), delta);
            }
        }
    }

    public int getRowLeft() {
        return this.x0 + this.width / 2 - this.getRowWidth() / 2 + 2;
    }

    public int getRowRight() {
        return this.getRowLeft() + this.getRowWidth();
    }

    protected int getRowTop(int index) {
        return this.y0 + 4 - (int) this.getScrollAmount() + index * this.itemHeight + this.headerHeight;
    }

    private int getRowBottom(int index) {
        return this.getRowTop(index) + this.itemHeight;
    }

    protected boolean isFocused() {
        return false;
    }

    protected E remove(int index) {
        E entry = this.children.get(index);
        return this.removeEntry(entry) ? entry : null;
    }

    protected boolean removeEntry(E entry) {
        boolean removed = this.children.remove(entry);
        if (removed && entry == this.getSelected()) {
            this.setSelected(null);
        }
        return removed;
    }

    private void bindEntryToSelf(Entry<E> entry) {
        entry.list = this;
    }

    public abstract static class Entry<E extends Entry<E>> implements GuiEventListener {
        private AbstractSelectionList<E> list;

        public abstract void render(PoseStack pose, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta);

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return Objects.equals(this.list.getEntryAtPosition(mouseX, mouseY), this);
        }
    }

    public enum SelectionDirection {
        UP,
        DOWN
    }

    private class TrackedList extends AbstractList<E> {
        private final List<E> delegate = new ArrayList<>();

        @Override
        public E get(int index) {
            return this.delegate.get(index);
        }

        @Override
        public int size() {
            return this.delegate.size();
        }

        @Override
        public E set(int index, E entry) {
            E previous = this.delegate.set(index, entry);
            AbstractSelectionList.this.bindEntryToSelf(entry);
            return previous;
        }

        @Override
        public void add(int index, E entry) {
            this.delegate.add(index, entry);
            AbstractSelectionList.this.bindEntryToSelf(entry);
        }

        @Override
        public E remove(int index) {
            return this.delegate.remove(index);
        }
    }
}
