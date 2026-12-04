package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.rendering.GuiPoseStack;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import com.mamiyaotaru.voxelmap.legacy.WorldRenderer;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import com.mamiyaotaru.voxelmap.legacy.Tessellator;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IChatComponent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public class GuiGraphics {
    private static final Deque<int[]> SCISSOR_STACK = new ArrayDeque<>();
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private final GuiPoseStack pose;

    public GuiGraphics(PoseStack pose) {
        this.pose = GuiPoseStack.of(pose);
    }

    public GuiPoseStack pose() {
        return pose;
    }

    public void flush() {
    }

    public int guiWidth() {
        return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaledWidth();
    }

    public int guiHeight() {
        return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaledHeight();
    }

    public void applyPose() {
        GlStateManager.pushMatrix();
        pose.last().pose().store(MATRIX);
        MATRIX.rewind();
        GlStateManager.multMatrix(MATRIX);
    }

    public void restorePose() {
        GlStateManager.popMatrix();
    }

    public int drawString(FontRenderer font, String text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(FontRenderer font, String text, int x, int y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }
        applyPose();
        try {
            return font.drawString(text, x, y, color, shadow);
        } finally {
            restorePose();
        }
    }

    public int drawString(FontRenderer font, IChatComponent text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(FontRenderer font, IChatComponent text, int x, int y, int color, boolean shadow) {
        return drawString(font, text.getFormattedText(), x, y, color, shadow);
    }

    public void drawCenteredString(FontRenderer font, String text, int x, int y, int color) {
        drawString(font, text, x - font.getStringWidth(text) / 2, y, color);
    }

    public void drawCenteredString(FontRenderer font, IChatComponent text, int x, int y, int color) {
        drawCenteredString(font, text.getFormattedText(), x, y, color);
    }

    public void drawWordWrap(FontRenderer font, IChatComponent text, int x, int y, int width, int color) {
        for (String line : font.listFormattedStringToWidth(text.getFormattedText(), width)) {
            drawString(font, line, x, y, color, false);
            y += 9;
        }
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        applyPose();
        Gui.drawRect(x0, y0, x1, y1, color);
        restorePose();
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int colorFrom, int colorTo) {
        applyPose();
        gradient(x0, y0, x1, y1, colorFrom, colorTo);
        restorePose();
    }

    private static void gradient(int x0, int y0, int x1, int y1, int colorFrom, int colorTo) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buffer.pos(x1, y0, 0.0).color(colorFrom >> 16 & 0xFF, colorFrom >> 8 & 0xFF, colorFrom & 0xFF, colorFrom >>> 24).endVertex();
        buffer.pos(x0, y0, 0.0).color(colorFrom >> 16 & 0xFF, colorFrom >> 8 & 0xFF, colorFrom & 0xFF, colorFrom >>> 24).endVertex();
        buffer.pos(x0, y1, 0.0).color(colorTo >> 16 & 0xFF, colorTo >> 8 & 0xFF, colorTo & 0xFF, colorTo >>> 24).endVertex();
        buffer.pos(x1, y1, 0.0).color(colorTo >> 16 & 0xFF, colorTo >> 8 & 0xFF, colorTo & 0xFF, colorTo >>> 24).endVertex();
        tessellator.draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    public void renderOutline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public void enableScissor(int x0, int y0, int x1, int y1) {
        int[] rect = {x0, y0, x1, y1};
        int[] parent = SCISSOR_STACK.peek();
        if (parent != null) {
            rect[0] = Math.max(rect[0], parent[0]);
            rect[1] = Math.max(rect[1], parent[1]);
            rect[2] = Math.max(rect[0], Math.min(rect[2], parent[2]));
            rect[3] = Math.max(rect[1], Math.min(rect[3], parent[3]));
        }
        SCISSOR_STACK.push(rect);
        applyScissor(rect[0], rect[1], rect[2], rect[3]);
    }

    public void disableScissor() {
        SCISSOR_STACK.poll();
        int[] parent = SCISSOR_STACK.peek();
        if (parent == null) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            applyScissor(parent[0], parent[1], parent[2], parent[3]);
        }
    }

    private static void applyScissor(int x0, int y0, int x1, int y1) {
        Minecraft minecraft = Minecraft.getMinecraft();
        double scale = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x0 * scale), (int) (minecraft.displayHeight - y1 * scale), Math.max(0, (int) ((x1 - x0) * scale)), Math.max(0, (int) ((y1 - y0) * scale)));
    }

    public void setColor(float red, float green, float blue, float alpha) {
        GlStateManager.color(red, green, blue, alpha);
    }

    public void blit(ResourceLocation texture, int x, int y, int blitOffset, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bindTexture(texture);
        applyPose();
        GlStateManager.translate(0.0F, 0.0F, blitOffset);
        Gui.func_146110_a(x, y, u, v, width, height, textureWidth, textureHeight);
        restorePose();
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bindTexture(texture);
        applyPose();
        Gui.func_146110_a(x, y, u, v, width, height, textureWidth, textureHeight);
        restorePose();
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        bindTexture(texture);
        applyPose();
        Gui.func_152125_a(x, y, u, v, regionWidth, regionHeight, width, height, textureWidth, textureHeight);
        restorePose();
    }

    private static void bindTexture(ResourceLocation texture) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    }

    private static void drawHoveringText(List<String> lines, int mouseX, int mouseY, int screenWidth, int screenHeight, FontRenderer font) {
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, font.getStringWidth(line));
        }
        int x = mouseX + 12;
        int y = mouseY - 12;
        int height = 8 + (lines.size() > 1 ? 2 + (lines.size() - 1) * 10 : 0);
        if (x + width + 4 > screenWidth) {
            x = mouseX - 16 - width;
            if (x < 4) {
                x = mouseX > screenWidth / 2 ? mouseX - 12 - width : mouseX + 12;
            }
        }
        if (y + height + 6 > screenHeight) {
            y = screenHeight - height - 6;
        }
        if (y < 4) {
            y = 4;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 300.0F);
        int background = 0xF0100010;
        int borderStart = 0x505000FF;
        int borderEnd = (borderStart & 0xFEFEFE) >> 1 | borderStart & 0xFF000000;
        gradient(x - 3, y - 4, x + width + 3, y - 3, background, background);
        gradient(x - 3, y + height + 3, x + width + 3, y + height + 4, background, background);
        gradient(x - 3, y - 3, x + width + 3, y + height + 3, background, background);
        gradient(x - 4, y - 3, x - 3, y + height + 3, background, background);
        gradient(x + width + 3, y - 3, x + width + 4, y + height + 3, background, background);
        gradient(x - 3, y - 2, x - 2, y + height + 2, borderStart, borderEnd);
        gradient(x + width + 2, y - 2, x + width + 3, y + height + 2, borderStart, borderEnd);
        gradient(x - 3, y - 3, x + width + 3, y - 2, borderStart, borderStart);
        gradient(x - 3, y + height + 2, x + width + 3, y + height + 3, borderEnd, borderEnd);
        for (int i = 0; i < lines.size(); i++) {
            font.drawStringWithShadow(lines.get(i), x, y, -1);
            y += i == 0 ? 12 : 10;
        }
        GlStateManager.popMatrix();
        GlStateManager.enableDepth();
    }

    public void renderTooltip(FontRenderer font, List<String> lines, int x, int y) {
        if (lines.isEmpty()) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight);
        applyPose();
        drawHoveringText(lines, x, y, resolution.getScaledWidth(), resolution.getScaledHeight(), font);
        restorePose();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableRescaleNormal();
    }
}
