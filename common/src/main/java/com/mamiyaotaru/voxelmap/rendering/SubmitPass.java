package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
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
    private record TextSubmit(com.mojang.math.Matrix4f pose, float x, float y, FormattedCharSequence text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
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
        submitCenteredText(matrix, Component.nullToEmpty(text), x, y, z, color, shadow);
    }

    public void submitCenteredText(Matrix4f matrix, Component text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, text, x - Minecraft.getInstance().font.width(text) / 2.0F, y, z, color, shadow);
    }

    public void submitText(Matrix4f matrix, String text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, Component.nullToEmpty(text), x, y, z, color, shadow);
    }

    public void submitText(Matrix4f matrix, Component text, float x, float y, float z, int color, boolean shadow) {
        submitText(matrix, x, y, z, text, shadow, DisplayMode.NORMAL, LightTexture.pack(15, 15), color, 0x00000000, 0x00000000);
    }

    public void submitText(Matrix4f matrix, float x, float y, float z, String text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
        submitText(matrix, x, y, z, Component.nullToEmpty(text), shadow, displayMode, light, color, backgroundColor, outlineColor);
    }

    public void submitText(Matrix4f matrix, float x, float y, float z, Component text, boolean shadow, DisplayMode displayMode, int light, int color, int backgroundColor, int outlineColor) {
        com.mojang.math.Matrix4f pose = asPoseStack(matrix, x, y, z).last().pose().copy();
        getSubmit().texts.add(new TextSubmit(pose, 0.0F, 0.0F, text.getVisualOrderText(), shadow, displayMode, light, color, backgroundColor, outlineColor));
    }

    private static void drawInBatch8xOutline(Font font, TextSubmit text) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    font.drawInBatch(text.text(), text.x() + dx, text.y() + dy, text.outlineColor(), false, text.pose(), BUFFER_SOURCE, false, 0, text.light());
                }
            }
        }
        com.mojang.math.Matrix4f front = text.pose().copy();
        front.multiply(com.mojang.math.Matrix4f.createTranslateMatrix(0.0F, 0.0F, 0.03F));
        font.drawInBatch(text.text(), text.x(), text.y(), text.color(), false, front, BUFFER_SOURCE, false, 0, text.light());
    }

    public void flush() {
        if (!submitsPerOrder.isEmpty()) {
            Font font = Minecraft.getInstance().font;
            int[] previousTarget = RenderUtils.beginTarget(target, null, 1.0);
            try {
                for (Collection collection : submitsPerOrder.values()) {
                    for (TextSubmit text : collection.texts) {
                        if (text.outlineColor() == 0) {
                            font.drawInBatch(text.text(), text.x(), text.y(), text.color(), text.shadow(), text.pose(), BUFFER_SOURCE, text.displayMode() == DisplayMode.SEE_THROUGH, text.backgroundColor(), text.light());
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
