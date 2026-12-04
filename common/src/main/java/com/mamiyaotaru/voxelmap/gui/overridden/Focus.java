package com.mamiyaotaru.voxelmap.gui.overridden;


public final class Focus {
    private Focus() {
    }

    public static void set(GuiEventListener listener, boolean focused) {
        if (listener instanceof EditBox editBox) {
            editBox.setFocus(focused);
        } else if (listener instanceof AbstractWidget widget) {
            if (widget.isFocused() != focused) {
                boolean active = widget.active;
                widget.active = true;
                widget.changeFocus(true);
                widget.active = active;
            }
        } else if (listener instanceof ContainerEventHandler container && !focused) {
            GuiEventListener child = container.getFocused();
            if (child != null) {
                set(child, false);
            }
            container.setFocused(null);
        }
    }
}
