package com.mamiyaotaru.voxelmap.gui.overridden;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class MenuStyle {
    private static final int PANEL_SHADE = 0xC0000000;
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int PANEL_HIGHLIGHT = 0x30FFFFFF;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int LABEL_SHADE = 0xB0000000;
    private static final int LIST_SHADE = 0x70000000;
    private static final int BAR_SHADE = 0x40000000;
    private static final int SEPARATOR_LIGHT = 0x33FFFFFF;
    private static final int SEPARATOR_DARK = 0xBF000000;

    private MenuStyle() {
    }

    public static void headerAndFooter(GuiGraphics graphics, int width, int height, int top, int bottom) {
        if (Minecraft.getInstance().level == null) {
            bar(graphics, 0, 0, width, top);
            bar(graphics, 0, bottom, width, height - bottom);
        }
        separators(graphics, 0, top, width, bottom);
    }

    public static void separators(GuiGraphics graphics, int x, int top, int width, int bottom) {
        graphics.fill(x, top - 2, x + width, top - 1, SEPARATOR_LIGHT);
        graphics.fill(x, top - 1, x + width, top, SEPARATOR_DARK);
        graphics.fill(x, bottom, x + width, bottom + 1, SEPARATOR_DARK);
        graphics.fill(x, bottom + 1, x + width, bottom + 2, SEPARATOR_LIGHT);
    }

    public static void listBackground(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, LIST_SHADE);
    }

    public static void bar(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, BAR_SHADE);
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, PANEL_SHADE);
        graphics.renderOutline(x - 1, y - 1, width + 2, height + 2, PANEL_BORDER);
        graphics.renderOutline(x, y, width, height, PANEL_HIGHLIGHT);
    }

    public static void label(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 2 || height <= 2) {
            return;
        }
        graphics.fill(x + 1, y, x + width - 1, y + 1, LABEL_SHADE);
        graphics.fill(x, y + 1, x + width, y + height - 1, LABEL_SHADE);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, LABEL_SHADE);
    }

    public static void hoverRow(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, ROW_HOVER);
    }
}
