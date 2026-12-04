package com.mamiyaotaru.voxelmap.gui.overridden;

import java.util.List;
import java.util.ListIterator;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public interface ContainerEventHandler extends GuiEventListener {
    List<? extends GuiEventListener> children();

    default Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
        for (GuiEventListener listener : this.children()) {
            if (listener.isMouseOver(mouseX, mouseY)) {
                return Optional.of(listener);
            }
        }
        return Optional.empty();
    }

    @Override
    default boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (GuiEventListener listener : this.children()) {
            if (listener.mouseClicked(mouseX, mouseY, button)) {
                this.setFocused(listener);
                if (button == 0) {
                    this.setDragging(true);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    default boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.setDragging(false);
        return this.getChildAt(mouseX, mouseY).filter(listener -> listener.mouseReleased(mouseX, mouseY, button)).isPresent();
    }

    @Override
    default boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return this.getFocused() != null && this.isDragging() && button == 0 && this.getFocused().mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    boolean isDragging();

    void setDragging(boolean dragging);

    @Override
    default boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return this.getChildAt(mouseX, mouseY).filter(listener -> listener.mouseScrolled(mouseX, mouseY, amount)).isPresent();
    }

    @Override
    default boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return this.getFocused() != null && this.getFocused().keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    default boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return this.getFocused() != null && this.getFocused().keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    default boolean charTyped(char codePoint, int modifiers) {
        return this.getFocused() != null && this.getFocused().charTyped(codePoint, modifiers);
    }

    GuiEventListener getFocused();

    void setFocused(GuiEventListener listener);

    default void setInitialFocus(GuiEventListener listener) {
        this.setFocused(listener);
        listener.changeFocus(true);
    }

    default void magicalSpecialHackyFocus(GuiEventListener listener) {
        this.setFocused(listener);
    }

    @Override
    default boolean changeFocus(boolean forward) {
        GuiEventListener focused = this.getFocused();
        boolean hasFocused = focused != null;
        if (hasFocused && focused.changeFocus(forward)) {
            return true;
        }
        List<? extends GuiEventListener> list = this.children();
        int index = list.indexOf(focused);
        int start;
        if (hasFocused && index >= 0) {
            start = index + (forward ? 1 : 0);
        } else if (forward) {
            start = 0;
        } else {
            start = list.size();
        }
        ListIterator<? extends GuiEventListener> iterator = list.listIterator(start);
        BooleanSupplier hasMore = forward ? iterator::hasNext : iterator::hasPrevious;
        Supplier<? extends GuiEventListener> next = forward ? iterator::next : iterator::previous;
        while (hasMore.getAsBoolean()) {
            GuiEventListener listener = next.get();
            if (listener.changeFocus(forward)) {
                this.setFocused(listener);
                return true;
            }
        }
        this.setFocused(null);
        return false;
    }
}
