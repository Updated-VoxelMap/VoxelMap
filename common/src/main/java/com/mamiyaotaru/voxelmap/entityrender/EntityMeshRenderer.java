package com.mamiyaotaru.voxelmap.entityrender;

import com.mamiyaotaru.voxelmap.rendering.ByteBufferBuilder;
import com.mamiyaotaru.voxelmap.rendering.CachedProjectionMatrixBuffer;
import com.mamiyaotaru.voxelmap.rendering.MeshData;
import com.mamiyaotaru.voxelmap.rendering.GuiPoseStack;
import com.mamiyaotaru.voxelmap.rendering.JomlMath;
import com.mamiyaotaru.voxelmap.rendering.ProjectionType;
import com.mamiyaotaru.voxelmap.rendering.RenderPipeline;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTarget;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mamiyaotaru.voxelmap.util.ImageUtils;
import com.mamiyaotaru.voxelmap.legacy.RenderSystem;
import com.mamiyaotaru.voxelmap.legacy.BufferBuilder;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.legacy.VertexBuffer;
import com.mamiyaotaru.voxelmap.legacy.VertexConsumer;
import com.mamiyaotaru.voxelmap.rendering.Axis;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import com.mamiyaotaru.voxelmap.legacy.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

public class EntityMeshRenderer {
    private static final Matrix4f IDENTITY = new Matrix4f();
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final GuiPoseStack poseStack = new GuiPoseStack();
    private final Vector3f light0;
    private final Vector3f light1;
    private final ByteBufferBuilder byteBufferBuilder;
    private final CachedProjectionMatrixBuffer projection;
    private final int[] scissorState = new int[4];
    private final VoxelMapRenderTarget renderTarget;

    private boolean isBatching = false;
    private RenderPipeline pipeline;
    private VariantDataHolder variant;
    private BufferBuilder bufferBuilder;
    private VertexConsumer vertexBuffer;

    static {
        IDENTITY.setIdentity();
    }

    public EntityMeshRenderer() {
        light0 = new Vector3f(1.0F, -1.0F, 1.0F).normalize();
        light1 = new Vector3f(-1.0F, -1.0F, 1.0F).normalize();

        byteBufferBuilder = new ByteBufferBuilder(4096);
        projection = CachedProjectionMatrixBuffer.orthographic("VoxelMap Entity Projection", 1000.0F, 21000.0F, true);

        final int fboTextureSize = 512;
        renderTarget = new VoxelMapRenderTarget("VoxelMap Entity Target", true);
        renderTarget.createBuffers(fboTextureSize, fboTextureSize);
    }

    public void setupMatrix(float baseScale, Properties iconConfig) {
        poseStack.setIdentity();
        poseStack.translate(256.0F, 256.0F, -3000.0F);
        poseStack.scale(64.0F, 64.0F, -64.0F);

        float scale = baseScale * Float.parseFloat(iconConfig.getProperty("scale", "1.0"));
        poseStack.scale(scale, scale, scale);

        String rotation = iconConfig.getProperty("rotation", "");
        parseDoubleArray(rotation, (key, value) -> {
            float f = value.floatValue();
            switch (key.toLowerCase(Locale.ROOT)) {
                case "x" -> poseStack.mulPose(Axis.XP.rotationDegrees(f));
                case "y" -> poseStack.mulPose(Axis.YP.rotationDegrees(f));
                case "z" -> poseStack.mulPose(Axis.ZP.rotationDegrees(f));
            }
        });

        String trim = iconConfig.getProperty("trim", "");
        int[] trimRect = new int[]{0, 0, 512, 512};
        parseDoubleArray(trim, (key, value) -> {
            int i = value.intValue();
            switch (key.toLowerCase(Locale.ROOT)) {
                case "x0" -> trimRect[0] = i;
                case "y0" -> trimRect[1] = i;
                case "x1" -> trimRect[2] = i;
                case "y1" -> trimRect[3] = i;
            }
        });
        setupScissorArea(scale, trimRect[0], trimRect[1], trimRect[2], trimRect[3]);
    }

    private void parseDoubleArray(String array, BiConsumer<String, Double> consumer) {
        if (array.startsWith("{") && array.endsWith("}")) {
            for (String entry : array.substring(1, array.length() - 1).split(",")) {
                String[] kv = entry.split(":", 2);
                if (kv.length < 2) continue;

                consumer.accept(kv[0].trim(), Double.parseDouble(kv[1].trim()));
            }
        }
    }

    private void setupScissorArea(float scale, int x0, int y0, int x1, int y1) {
        x0 = (int) ((x0 - 256) * scale) + 256;
        x1 = (int) ((x1 - 256) * scale) + 256;
        y0 = 256 - (int) ((y0 - 256) * scale);
        y1 = 256 - (int) ((y1 - 256) * scale);

        int x = Math.max(0, Math.min(511, x0));
        int y = Math.max(0, Math.min(511, y1));
        int w = Math.max(1, Math.min(512 - x, x1 - x0));
        int h = Math.max(1, Math.min(512 - y, y0 - y1));

        scissorState[0] = x;
        scissorState[1] = y;
        scissorState[2] = w;
        scissorState[3] = h;
    }

    public void beginBatch(RenderPipeline pipeline, VariantDataHolder variant) {
        if (isBatching) {
            throw new IllegalStateException("Cannot begin batch! Call endBatch() first.");
        }
        isBatching = true;

        this.pipeline = pipeline;
        this.variant = variant;
        bufferBuilder = byteBufferBuilder.begin(pipeline.getVertexFormatMode(), pipeline.getVertexFormat());
        vertexBuffer = bufferBuilder;
    }

    public PoseStack matrix() {
        return poseStack;
    }

    public VertexConsumer vertexBuffer() {
        return vertexBuffer;
    }

    public void endBatch(Consumer<BufferedImage> resultConsumer) {
        if (!isBatching) {
            throw new IllegalStateException("Cannot end batch! Call beginBatch() first.");
        }
        isBatching = false;

        MeshData meshInfo = MeshData.of(bufferBuilder);
        RenderUtils.setupProjectionMatrix(projection.getBuffer(512.0F, 512.0F), ProjectionType.ORTHOGRAPHIC);
        try {
            RenderSystem.setupLevelDiffuseLighting(JomlMath.toMojang(light0), JomlMath.toMojang(light1), IDENTITY);
            renderTarget.begin(0, 1.0, true);
            try {
                if (meshInfo != null) {
                    VertexBuffer vertexBuffer = new VertexBuffer(pipeline.getVertexFormat());
                    try {
                        vertexBuffer.bind();
                        vertexBuffer.upload(meshInfo.buffer());
                        RenderSystem.enableScissor(scissorState[0], scissorState[1], scissorState[2], scissorState[3]);
                        drawLayer(vertexBuffer, variant.tex0(), variant.col0());
                        drawLayer(vertexBuffer, variant.tex1(), variant.col1());
                        drawLayer(vertexBuffer, variant.tex2(), variant.col2());
                        drawLayer(vertexBuffer, variant.tex3(), variant.col3());
                    } finally {
                        RenderSystem.disableScissor();
                        VertexBuffer.unbind();
                        vertexBuffer.close();
                    }
                }
            } finally {
                if (meshInfo != null) {
                    meshInfo.close();
                }
                renderTarget.end();
            }
            RenderUtils.flushCmds();
        } finally {
            RenderUtils.restoreProjectionMatrix();
            pipeline = null;
            variant = null;
        }
        bufferBuilder = null;
        vertexBuffer = null;

        RenderUtils.readTextureContentsToBufferedImage(renderTarget, (image) -> {
            resultConsumer.accept(RenderUtils.hasFlippedV() ? ImageUtils.flipVertical(image) : image);
        });
    }

    private void drawLayer(VertexBuffer buffer, ResourceLocation texture, int color) {
        if (texture == null || RenderUtils.getTexture(texture) == null) {
            return;
        }
        pipeline.setup(texture);
        try {
            buffer.bind();
            pipeline.getVertexFormat().setupBufferState(0L);
            GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
            RenderSystem.clearCurrentColor();
            RenderSystem.color4f(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), ARGB.alphaFloat(color));
            buffer.draw(IDENTITY, pipeline.getVertexFormatMode());
        } finally {
            pipeline.getVertexFormat().clearBufferState();
            RenderSystem.clearCurrentColor();
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            pipeline.clear();
        }
    }
}
