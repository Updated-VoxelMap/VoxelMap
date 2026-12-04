package com.mamiyaotaru.voxelmap.gui.overridden;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class Tooltip {
    private static final int MAX_WIDTH = 170;
    private static Tooltip pending;
    private final Component message;
    private List<FormattedCharSequence> cachedLines;

    private Tooltip(Component message) {
        this.message = message;
    }

    public static Tooltip create(Component message) {
        return new Tooltip(message);
    }

    public List<FormattedCharSequence> toCharSequence(Minecraft minecraft) {
        if (cachedLines == null) {
            cachedLines = minecraft.font.split(message, MAX_WIDTH);
        }
        return cachedLines;
    }

    static void queue(Tooltip tooltip) {
        if (pending == null) {
            pending = tooltip;
        }
    }

    static void clearPending() {
        pending = null;
    }

    static void renderPending(GuiGraphics graphics, int mouseX, int mouseY) {
        Tooltip tooltip = pending;
        pending = null;
        if (tooltip != null) {
            graphics.renderTooltip(Minecraft.getInstance().font, tooltip.toCharSequence(Minecraft.getInstance()), mouseX, mouseY);
        }
    }

    public static void set(net.minecraft.client.gui.components.AbstractWidget widget, Tooltip tooltip) {
        if (widget instanceof Button button) {
            button.setTooltip(tooltip);
        } else if (widget instanceof EditBox editBox) {
            editBox.setTooltip(tooltip);
        } else if (widget instanceof AbstractSliderButton slider) {
            slider.setTooltip(tooltip);
        } else if (widget instanceof VoxelMapWidget voxelMapWidget) {
            voxelMapWidget.setTooltip(tooltip);
        }
    }

    static void update(Tooltip tooltip, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY) {
        if (tooltip != null && widget.visible && mouseX >= widget.x && mouseY >= widget.y && mouseX < widget.x + widget.getWidth() && mouseY < widget.y + widget.getHeight()) {
            queue(tooltip);
        }
    }
}
