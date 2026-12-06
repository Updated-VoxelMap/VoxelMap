package com.mamiyaotaru.voxelmap.gui.overridden;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

public final class MenuStyle {
    private static final int PANEL_SHADE = 0xC0000000;
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int PANEL_HIGHLIGHT = 0x30FFFFFF;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int LABEL_SHADE = 0xB0000000;
    private static final Identifier INWORLD_HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png");
    private static final Identifier INWORLD_FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");
    private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");

    private MenuStyle() {
    }

    public static void headerAndFooter(GuiGraphicsExtractor graphics, int width, int height, int top, int bottom) {
        boolean inWorld = Minecraft.getInstance().level != null;
        if (!inWorld) {
            bar(graphics, 0, 0, width, top);
            bar(graphics, 0, bottom, width, height - bottom);
        }
        graphics.blit(GuiPipeline.TEXTURED, inWorld ? INWORLD_HEADER_SEPARATOR : Screen.HEADER_SEPARATOR, 0, top - 2, 0.0F, 0.0F, width, 2, 32, 2);
        graphics.blit(GuiPipeline.TEXTURED, inWorld ? INWORLD_FOOTER_SEPARATOR : Screen.FOOTER_SEPARATOR, 0, bottom, 0.0F, 0.0F, width, 2, 32, 2);
    }

    public static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        Screen.extractMenuBackgroundTexture(graphics, Screen.MENU_BACKGROUND, x, y, x, y, width, height);
    }

    public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, PANEL_SHADE);
        graphics.blit(GuiPipeline.TEXTURED, MENU_LIST_BACKGROUND, x, y, x, y, width, height, 32, 32);
        graphics.outline(x - 1, y - 1, width + 2, height + 2, PANEL_BORDER);
        graphics.outline(x, y, width, height, PANEL_HIGHLIGHT);
    }

    public static void label(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (width <= 2 || height <= 2) {
            return;
        }
        graphics.fill(x + 1, y, x + width - 1, y + 1, LABEL_SHADE);
        graphics.fill(x, y + 1, x + width, y + height - 1, LABEL_SHADE);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, LABEL_SHADE);
    }

    public static void hoverRow(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, ROW_HOVER);
    }
}
