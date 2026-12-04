package com.mamiyaotaru.voxelmap.rendering;

import com.google.common.collect.ImmutableMap;
import com.github.bsideup.jabel.Desugar;
import java.util.Map;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class GuiSprites {
    private static final ResourceLocation BEACON = new ResourceLocation("textures/gui/container/beacon.png");
    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final Map<ResourceLocation, Region> REGIONS = ImmutableMap.of(
            new ResourceLocation("textures/gui/sprites/container/beacon/confirm.png"), new Region(BEACON, 90, 220, 18, 18, 256, 256, 0),
            new ResourceLocation("textures/gui/sprites/container/beacon/cancel.png"), new Region(BEACON, 112, 220, 18, 18, 256, 256, 0),
            new ResourceLocation("textures/gui/sprites/hud/crosshair.png"), new Region(ICONS, 0, 0, 15, 15, 256, 256, 0),
            new ResourceLocation("icon/language"), new Region(WIDGETS, 0, 106, 20, 20, 256, 256, 20));

    private GuiSprites() {
    }

    @Nullable
    public static Region region(ResourceLocation location) {
        return REGIONS.get(location);
    }

    public static ResourceLocation spriteTexture(ResourceLocation sprite) {
        return new ResourceLocation(sprite.getResourceDomain(), "textures/gui/sprites/" + sprite.getResourcePath() + ".png");
    }

    @Desugar
    public record Region(ResourceLocation texture, int u, int v, int width, int height, int textureWidth, int textureHeight, int hoverOffset) {
        public float u(float fraction) {
            return (this.u + fraction * this.width) / this.textureWidth;
        }

        public float v(float fraction, boolean hovered) {
            return (this.v + (hovered ? this.hoverOffset : 0) + fraction * this.height) / this.textureHeight;
        }
    }
}
