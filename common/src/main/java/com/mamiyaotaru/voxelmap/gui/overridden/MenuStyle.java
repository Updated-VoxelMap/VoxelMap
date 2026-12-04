package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

public final class MenuStyle {
    private static final int PANEL_SHADE = 0xC0000000;
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int PANEL_HIGHLIGHT = 0x30FFFFFF;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int LABEL_SHADE = 0xB0000000;
    private static final ResourceLocation MENU_LIST_BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/menu_list_background.png");

    private MenuStyle() {
    }

    public static void headerAndFooter(GuiGraphics graphics, int width, int height, int top, int bottom) {
        boolean inWorld = Minecraft.getInstance().level != null;
        if (!inWorld) {
            bar(graphics, 0, 0, width, top);
            bar(graphics, 0, bottom, width, height - bottom);
        }
        VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, inWorld ? Screen.INWORLD_HEADER_SEPARATOR : Screen.HEADER_SEPARATOR, 0, top - 2, 0.0F, 0.0F, width, 2, 32, 2);
        VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, inWorld ? Screen.INWORLD_FOOTER_SEPARATOR : Screen.FOOTER_SEPARATOR, 0, bottom, 0.0F, 0.0F, width, 2, 32, 2);
    }

    public static void bar(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        Screen.renderMenuBackgroundTexture(graphics, Screen.MENU_BACKGROUND, x, y, x, y, width, height);
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, PANEL_SHADE);
        VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, MENU_LIST_BACKGROUND, x, y, x, y, width, height, 32, 32);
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
