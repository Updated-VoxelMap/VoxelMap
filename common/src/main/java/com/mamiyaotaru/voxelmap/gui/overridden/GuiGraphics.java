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
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.client.config.GuiUtils;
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
        return new ScaledResolution(Minecraft.getMinecraft()).getScaledWidth();
    }

    public int guiHeight() {
        return new ScaledResolution(Minecraft.getMinecraft()).getScaledHeight();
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

    public int drawString(FontRenderer font, ITextComponent text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(FontRenderer font, ITextComponent text, int x, int y, int color, boolean shadow) {
        return drawString(font, text.getFormattedText(), x, y, color, shadow);
    }

    public void drawCenteredString(FontRenderer font, String text, int x, int y, int color) {
        drawString(font, text, x - font.getStringWidth(text) / 2, y, color);
    }

    public void drawCenteredString(FontRenderer font, ITextComponent text, int x, int y, int color) {
        drawCenteredString(font, text.getFormattedText(), x, y, color);
    }

    public void drawWordWrap(FontRenderer font, ITextComponent text, int x, int y, int width, int color) {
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
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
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
        restorePose();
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
        double scale = new ScaledResolution(minecraft).getScaleFactor();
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
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, textureWidth, textureHeight);
        restorePose();
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bindTexture(texture);
        applyPose();
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, textureWidth, textureHeight);
        restorePose();
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        bindTexture(texture);
        applyPose();
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, regionWidth, regionHeight, width, height, textureWidth, textureHeight);
        restorePose();
    }

    private static void bindTexture(ResourceLocation texture) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    }

    public void renderTooltip(FontRenderer font, List<String> lines, int x, int y) {
        if (lines.isEmpty()) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(Minecraft.getMinecraft());
        applyPose();
        GuiUtils.drawHoveringText(new ArrayList<>(lines), x, y, resolution.getScaledWidth(), resolution.getScaledHeight(), -1, font);
        restorePose();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableRescaleNormal();
    }
}
