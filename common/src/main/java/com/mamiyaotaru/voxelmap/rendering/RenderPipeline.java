package com.mamiyaotaru.voxelmap.rendering;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RenderPipeline {
    public enum Blend {
        NONE,
        TRANSLUCENT,
        TRANSLUCENT_PREMULTIPLIED_ALPHA,
        INVERT
    }

    public enum DepthTest {
        NONE,
        LEQUAL,
        ALWAYS
    }

    private final ResourceLocation location;
    private final VertexFormat vertexFormat;
    private final int vertexFormatMode;
    private final boolean textured;
    private final float alphaCutout;
    private final boolean diffuseLighting;
    private final Blend blend;
    private final DepthTest depthTest;
    private final boolean depthWrite;
    private final boolean alphaWrite;
    private final boolean cull;
    private final boolean overlay;
    private final boolean lightmap;
    private final Map<ResourceLocation, RenderType> renderTypes = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, RenderType> eldest) {
            return size() > 512;
        }
    };
    private RenderType untexturedRenderType;

    private RenderPipeline(Builder builder) {
        this.location = builder.location;
        this.vertexFormat = builder.vertexFormat;
        this.vertexFormatMode = builder.vertexFormatMode;
        this.textured = builder.vertexFormat.getElements().contains(DefaultVertexFormat.ELEMENT_UV0);
        this.alphaCutout = builder.alphaCutout;
        this.diffuseLighting = builder.diffuseLighting;
        this.blend = builder.blend;
        this.depthTest = builder.depthTest;
        this.depthWrite = builder.depthWrite;
        this.alphaWrite = builder.alphaWrite;
        this.cull = builder.cull;
        this.overlay = builder.overlay;
        this.lightmap = builder.lightmap;
    }

    public static Builder builder() {
        return new Builder();
    }

    public ResourceLocation getLocation() {
        return location;
    }

    public VertexFormat getVertexFormat() {
        return vertexFormat;
    }

    public int getVertexFormatMode() {
        return vertexFormatMode;
    }

    public RenderType renderType(ResourceLocation texture) {
        if (texture == null) {
            if (untexturedRenderType == null) {
                untexturedRenderType = createRenderType(null);
            }
            return untexturedRenderType;
        }
        synchronized (renderTypes) {
            return renderTypes.computeIfAbsent(texture, this::createRenderType);
        }
    }

    private RenderType createRenderType(ResourceLocation texture) {
        String name = location + (texture == null ? "" : "[" + texture + "]");
        return new RenderType(name, vertexFormat, vertexFormatMode, 1536, false, false, () -> setup(texture), this::clear) {
        };
    }

    public void setup(ResourceLocation texture) {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().bind(texture);
        }
        setup();
    }

    public void setup() {
        if (textured) {
            RenderSystem.enableTexture();
        } else {
            RenderSystem.disableTexture();
        }
        RenderSystem.enableAlphaTest();
        RenderSystem.alphaFunc(GL11.GL_GREATER, alphaCutout);
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        if (diffuseLighting) {
            Lighting.turnBackOn();
        } else {
            Lighting.turnOff();
        }
        if (overlay) {
            Minecraft.getInstance().gameRenderer.overlayTexture().setupOverlayColor();
        }
        if (lightmap) {
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
        }
        switch (blend) {
            case NONE -> RenderSystem.disableBlend();
            case TRANSLUCENT -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }
            case TRANSLUCENT_PREMULTIPLIED_ALPHA -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }
            case INVERT -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            }
        }
        switch (depthTest) {
            case NONE -> RenderSystem.disableDepthTest();
            case LEQUAL -> {
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
            }
            case ALWAYS -> {
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_ALWAYS);
            }
        }
        RenderSystem.depthMask(depthWrite);
        RenderSystem.colorMask(true, true, true, alphaWrite);
        if (cull) {
            RenderSystem.enableCull();
        } else {
            RenderSystem.disableCull();
        }
    }

    public void clear() {
        if (!textured) {
            RenderSystem.enableTexture();
        }
        RenderSystem.defaultAlphaFunc();
        RenderSystem.shadeModel(GL11.GL_FLAT);
        if (diffuseLighting) {
            Lighting.turnOff();
        }
        if (overlay) {
            Minecraft.getInstance().gameRenderer.overlayTexture().teardownOverlayColor();
        }
        if (lightmap) {
            Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
        }
        if (blend != Blend.NONE) {
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
        if (depthTest != DepthTest.NONE) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
        }
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableCull();
    }

    public static final class Builder {
        private ResourceLocation location;
        private VertexFormat vertexFormat;
        private int vertexFormatMode = GL11.GL_QUADS;
        private float alphaCutout;
        private boolean diffuseLighting;
        private Blend blend = Blend.NONE;
        private DepthTest depthTest = DepthTest.LEQUAL;
        private boolean depthWrite = true;
        private boolean alphaWrite = true;
        private boolean cull = true;
        private boolean overlay;
        private boolean lightmap;

        private Builder() {
        }

        public Builder withLocation(ResourceLocation location) {
            this.location = location;
            return this;
        }

        public Builder withVertexFormat(VertexFormat vertexFormat) {
            this.vertexFormat = vertexFormat;
            return this;
        }

        public Builder withAlphaCutout(float alphaCutout) {
            this.alphaCutout = alphaCutout;
            return this;
        }

        public Builder withDiffuseLighting() {
            this.diffuseLighting = true;
            return this;
        }

        public Builder withBlend(Blend blend) {
            this.blend = blend;
            return this;
        }

        public Builder withDepthTest(DepthTest depthTest) {
            this.depthTest = depthTest;
            return this;
        }

        public Builder withDepthWrite(boolean depthWrite) {
            this.depthWrite = depthWrite;
            return this;
        }

        public Builder withAlphaWrite(boolean alphaWrite) {
            this.alphaWrite = alphaWrite;
            return this;
        }

        public Builder withCull(boolean cull) {
            this.cull = cull;
            return this;
        }

        public Builder withOverlayAndLightmap() {
            this.overlay = true;
            this.lightmap = true;
            return this;
        }

        public RenderPipeline build() {
            return new RenderPipeline(this);
        }
    }
}
