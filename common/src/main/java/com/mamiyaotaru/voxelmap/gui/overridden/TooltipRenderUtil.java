package com.mamiyaotaru.voxelmap.gui.overridden;

public final class TooltipRenderUtil {
    private static final int BACKGROUND_COLOR = 0xF0100010;
    private static final int BORDER_COLOR_TOP = 0x505000FF;
    private static final int BORDER_COLOR_BOTTOM = 0x5028007F;

    private TooltipRenderUtil() {
    }

    public static void renderTooltipBackground(GuiGraphics graphics, int x, int y, int width, int height, int z) {
        int x0 = x - 3;
        int y0 = y - 3;
        int w = width + 6;
        int h = height + 6;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, z);
        graphics.fillGradient(x0, y0 - 1, x0 + w, y0, BACKGROUND_COLOR, BACKGROUND_COLOR);
        graphics.fillGradient(x0, y0 + h, x0 + w, y0 + h + 1, BACKGROUND_COLOR, BACKGROUND_COLOR);
        graphics.fillGradient(x0, y0, x0 + w, y0 + h, BACKGROUND_COLOR, BACKGROUND_COLOR);
        graphics.fillGradient(x0 - 1, y0, x0, y0 + h, BACKGROUND_COLOR, BACKGROUND_COLOR);
        graphics.fillGradient(x0 + w, y0, x0 + w + 1, y0 + h, BACKGROUND_COLOR, BACKGROUND_COLOR);
        graphics.fillGradient(x0, y0 + 1, x0 + 1, y0 + h - 1, BORDER_COLOR_TOP, BORDER_COLOR_BOTTOM);
        graphics.fillGradient(x0 + w - 1, y0 + 1, x0 + w, y0 + h - 1, BORDER_COLOR_TOP, BORDER_COLOR_BOTTOM);
        graphics.fillGradient(x0, y0, x0 + w, y0 + 1, BORDER_COLOR_TOP, BORDER_COLOR_TOP);
        graphics.fillGradient(x0, y0 + h - 1, x0 + w, y0 + h, BORDER_COLOR_BOTTOM, BORDER_COLOR_BOTTOM);
        graphics.pose().popPose();
    }
}
