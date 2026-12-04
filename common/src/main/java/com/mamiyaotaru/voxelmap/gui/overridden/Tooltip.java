package com.mamiyaotaru.voxelmap.gui.overridden;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.IChatComponent;

public final class Tooltip {
    private static final int MAX_WIDTH = 170;
    private static Tooltip pending;
    private final IChatComponent message;
    private List<String> cachedLines;

    private Tooltip(IChatComponent message) {
        this.message = message;
    }

    public static Tooltip create(IChatComponent message) {
        return new Tooltip(message);
    }

    public List<String> toCharSequence(Minecraft minecraft) {
        if (cachedLines == null) {
            cachedLines = minecraft.fontRendererObj.listFormattedStringToWidth(message.getFormattedText(), MAX_WIDTH);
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
            graphics.renderTooltip(Minecraft.getMinecraft().fontRendererObj, tooltip.toCharSequence(Minecraft.getMinecraft()), mouseX, mouseY);
        }
    }

    public static void set(AbstractWidget widget, Tooltip tooltip) {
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

    static void update(Tooltip tooltip, AbstractWidget widget, int mouseX, int mouseY) {
        if (tooltip != null && widget.visible && mouseX >= widget.x && mouseY >= widget.y && mouseX < widget.x + widget.getWidth() && mouseY < widget.y + widget.getHeight()) {
            queue(tooltip);
        }
    }
}
