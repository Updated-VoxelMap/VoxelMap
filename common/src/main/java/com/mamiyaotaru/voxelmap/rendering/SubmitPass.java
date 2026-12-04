package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.legacy.RenderTarget;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import com.mamiyaotaru.voxelmap.legacy.DefaultVertexFormat;
import com.mamiyaotaru.voxelmap.legacy.LightTexture;
import com.mamiyaotaru.voxelmap.legacy.MultiBufferSource;
import com.mamiyaotaru.voxelmap.legacy.RenderType;
import com.mamiyaotaru.voxelmap.legacy.Tesselator;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatComponentText;
import org.lwjgl.opengl.GL11;
import org.joml.Matrix4f;
import org.joml.Vector4fc;

public class SubmitPass implements AutoCloseable {
    private static final MultiBufferSource.BufferSource BUFFER_SOURCE = MultiBufferSource.immediate(new BufferBuilder(786432));
    private static final GuiPoseStack POSE_CACHE = new GuiPoseStack();
    private final RenderTarget target;
    private final String name;
    private final TreeMap<Integer, Collection> submitsPerOrder = new TreeMap<>();

    private int submitOrder;
    private RenderType currentRenderType;

    public SubmitPass(String passName, RenderTarget target, Vector4fc colorClear, double depthClear) {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);

        this.target = target;
        this.name = passName;
        if (colorClear != null) {
            RenderUtils.endTarget(RenderUtils.beginTarget(target, RenderUtils.toArgb(colorClear), depthClear));
        }
    }

    public enum DisplayMode {
        NORMAL,
        SEE_THROUGH,
        POLYGON_OFFSET
    }

    public interface GeometryRenderer {
        void render(PoseStack.Pose pose, VertexConsumer buffer);
    }

    @Desugar
    private record GeometrySubmit(PoseStack.Pose pose, GeometryRenderer renderer) {
    }

    @Desugar
    private record TextSubmit(com.mamiyaotaru.voxelmap.legacy.Matrix4f pose, float x, float y, String text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
    }

    private static final class Collection {
        private final List<TextSubmit> texts = new ArrayList<>();
        private final Map<RenderType, List<GeometrySubmit>> geometry = new LinkedHashMap<>();
    }

    private Collection getSubmit() {
        return submitsPerOrder.computeIfAbsent(submitOrder, order -> new Collection());
    }

    public void nextDraw() {
        submitOrder++;
    }

    public void setOrder(int i) {
        submitOrder = i;
    }

    public void setRenderType(RenderType renderType) {
        currentRenderType = renderType;
    }

    private PoseStack asPoseStack(Matrix4f matrix) {
        return asPoseStack(matrix, 0.0F, 0.0F, 0.0F);
    }

    private PoseStack asPoseStack(Matrix4f matrix, float xo, float yo, float zo) {
        POSE_CACHE.setIdentity();
        JomlMath.load(POSE_CACHE.last().pose(), JomlMath.toMojang(matrix));
        POSE_CACHE.translate(xo, yo, zo);
        return POSE_CACHE;
    }

    private static PoseStack.Pose copyPose(PoseStack.Pose pose) {
        PoseStack stack = new PoseStack();
        JomlMath.load(stack.last().pose(), pose.pose());
        stack.last().normal().load(pose.normal());
        return stack.last();
    }

    public void submitGeometry(Matrix4f matrix, GeometryRenderer renderer) {
        if (currentRenderType == null) {
            throw new IllegalStateException("Set RenderType before submitting geometry!");
        }
        getSubmit().geometry.computeIfAbsent(currentRenderType, type -> new ArrayList<>()).add(new GeometrySubmit(copyPose(asPoseStack(matrix).last()), renderer));
    }

    public void submitBlit(Matrix4f matrix, float x, float y, float z, float width, float height, int color) {
        float v0 = RenderUtils.hasFlippedV() ? 1.0F : 0.0F;
        float v1 = RenderUtils.hasFlippedV() ? 0.0F : 1.0F;
        submitQuad(matrix, x, y, z, width, height, 0.0F, 1.0F, v0, v1, color);
    }

    public void submitQuad(Matrix4f matrix, Sprite sprite, float x, float y, float z, float width, float height, int color) {
        submitQuad(matrix, x, y, z, width, height, sprite.getMinU(), sprite.getMaxU(), sprite.getMinV(), sprite.getMaxV(), color);
    }

    public void submitQuad(Matrix4f matrix, float x, float y, float z, float width, float height, int color) {
        submitQuad(matrix, x, y, z, width, height, 0.0F, 1.0F, 0.0F, 1.0F, color);
    }

    public void submitQuad(Matrix4f matrix, float x, float y, float z, float width, float height, float u0, float u1, float v0, float v1, int color) {
        submitGeometry(matrix, (pose, buffer) -> {
            buffer.vertex(pose.pose(), x + 0.0F, y + 0.0F, z).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).uv(u0, v0).endVertex();
            buffer.vertex(pose.pose(), x + 0.0F, y + height, z).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).uv(u0, v1).endVertex();
            buffer.vertex(pose.pose(), x + width, y + height, z).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).uv(u1, v1).endVertex();
            buffer.vertex(pose.pose(), x + width, y + 0.0F, z).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).uv(u1, v0).endVertex();
        });
    }

    public void submitCenteredText(Matrix4f matrix, String text, float x, float y, float z, int color, boolean shadow) {
        submitCenteredText(matrix, new ChatComponentText(text == null ? "" : text), x, y, z, color, shadow);
    }

    public void submitCenteredText(Matrix4f matrix, IChatComponent text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, text, x - Minecraft.getMinecraft().fontRenderer.getStringWidth(text.getFormattedText()) / 2.0F, y, z, color, shadow);
    }

    public void submitText(Matrix4f matrix, String text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, new ChatComponentText(text == null ? "" : text), x, y, z, color, shadow);
    }

    public void submitText(Matrix4f matrix, IChatComponent text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, x, y, z, text, shadow, DisplayMode.NORMAL, LightTexture.pack(15, 15), color, 0x00000000, 0x00000000);
    }

    public void submitText(Matrix4f matrix, float x, float y, float z, String text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
        submitText(matrix, x, y, z, new ChatComponentText(text == null ? "" : text), shadow, displayMode, light, color, backgroundColor, outlineColor);
    }

    public void submitText(Matrix4f matrix, float x, float y, float z, IChatComponent text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
        com.mamiyaotaru.voxelmap.legacy.Matrix4f pose = asPoseStack(matrix, x, y, z).last().pose().copy();
        getSubmit().texts.add(new TextSubmit(pose, 0.0F, 0.0F, text.getFormattedText(), shadow, displayMode, light, color, backgroundColor, outlineColor));
    }

    private static void drawInBatch(FontRenderer font, String text, float x, float y, int color, boolean shadow, com.mamiyaotaru.voxelmap.legacy.Matrix4f pose, boolean seeThrough, int backgroundColor, int light) {
        BUFFER_SOURCE.endBatch();
        RenderSystem.pushMatrix();
        RenderSystem.multMatrix(pose);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, LightTexture.block(light) & 0xFFFF, light >> 16 & 0xFFFF);
        RenderSystem.disableLighting();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (seeThrough) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
        } else {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
        }
        if (backgroundColor >>> 24 != 0) {
            RenderSystem.disableTexture();
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
            float x1 = x + font.getStringWidth(text) + 1.0F;
            int r = ARGB.red(backgroundColor);
            int g = ARGB.green(backgroundColor);
            int b = ARGB.blue(backgroundColor);
            int a = ARGB.alpha(backgroundColor);
            builder.vertex(x - 1.0F, y + 9.0F, 0.01F).color(r, g, b, a).endVertex();
            builder.vertex(x1, y + 9.0F, 0.01F).color(r, g, b, a).endVertex();
            builder.vertex(x1, y - 1.0F, 0.01F).color(r, g, b, a).endVertex();
            builder.vertex(x - 1.0F, y - 1.0F, 0.01F).color(r, g, b, a).endVertex();
            Tesselator.getInstance().end();
            RenderSystem.enableTexture();
        }
        Legacy.drawString(font, text, x, y, color, shadow);
        if (seeThrough) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
        RenderSystem.clearCurrentColor();
        RenderSystem.popMatrix();
    }

    private static void drawInBatch8xOutline(FontRenderer font, TextSubmit text) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    drawInBatch(font, text.text(), text.x() + dx, text.y() + dy, text.outlineColor(), false, text.pose(), false, 0, text.light());
                }
            }
        }
        com.mamiyaotaru.voxelmap.legacy.Matrix4f front = text.pose().copy();
        front.multiply(com.mamiyaotaru.voxelmap.legacy.Matrix4f.createTranslateMatrix(0.0F, 0.0F, 0.03F));
        drawInBatch(font, text.text(), text.x(), text.y(), text.color(), false, front, false, 0, text.light());
    }

    public void flush() {
        if (!submitsPerOrder.isEmpty()) {
            FontRenderer font = Minecraft.getMinecraft().fontRenderer;
            int[] previousTarget = RenderUtils.beginTarget(target, null, 1.0);
            try {
                for (Collection collection : submitsPerOrder.values()) {
                    for (TextSubmit text : collection.texts) {
                        if (text.outlineColor() == 0) {
                            drawInBatch(font, text.text(), text.x(), text.y(), text.color(), text.shadow(), text.pose(), text.displayMode() == DisplayMode.SEE_THROUGH, text.backgroundColor(), text.light());
                        } else {
                            drawInBatch8xOutline(font, text);
                        }
                    }
                    for (Map.Entry<RenderType, List<GeometrySubmit>> entry : collection.geometry.entrySet()) {
                        VertexConsumer buffer = BUFFER_SOURCE.getBuffer(entry.getKey());
                        for (GeometrySubmit submit : entry.getValue()) {
                            submit.renderer().render(submit.pose(), buffer);
                        }
                    }
                }
                BUFFER_SOURCE.endBatch();
            } finally {
                RenderUtils.endTarget(previousTarget);
            }
            submitsPerOrder.clear();
        }
        submitOrder = 0;
        currentRenderType = null;
    }

    @Override
    public void close() {
        flush();
    }
}
