package com.mamiyaotaru.voxelmap.gui.overridden;

public abstract class AbstractContainerEventHandler implements ContainerEventHandler {
    private GuiEventListener focused;
    private boolean isDragging;

    @Override
    public final boolean isDragging() {
        return this.isDragging;
    }

    @Override
    public final void setDragging(boolean dragging) {
        this.isDragging = dragging;
    }

    @Override
    public GuiEventListener getFocused() {
        return this.focused;
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        this.focused = listener;
    }
}
