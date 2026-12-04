package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import java.util.ArrayList;
import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityBeaconRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

public class WaypointContainer {
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final MapSettingsManager options;
    private final WaypointManager waypointManager;

    private final ArrayList<RenderableWaypoint> renderables = new ArrayList<>();
    private static final float INVALID_OFFSET = -1.0F;

    public WaypointContainer(MapSettingsManager options) {
        this.options = options;
        this.waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
    }

    public void refreshRenderables() {
        renderables.clear();

        for (Waypoint waypoint : waypointManager.getWaypoints()) {
            boolean highlighted = waypointManager.isWaypointHighlight(waypoint);
            RenderableWaypoint renderable = new RenderableWaypoint(waypoint, highlighted);

            renderables.add(renderable);
        }

        Waypoint highlighted = waypointManager.getHighlightedWaypoint();
        if (highlighted != null && waypointManager.isCoordinateHighlight(highlighted)) {
            RenderableWaypoint renderable = new RenderableWaypoint(highlighted, true);

            renderables.add(renderable);
        }
    }

    public void renderWaypoints(float partialTick) {
        if (waypointManager == null) return;
        if (renderables.isEmpty()) return;

        Entity camera = minecraft.getRenderViewEntity();
        if (camera == null) return;

        float lastBrightnessX = OpenGlHelper.lastBrightnessX;
        float lastBrightnessY = OpenGlHelper.lastBrightnessY;
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        try {
            if (options.showWaypointBeacons) {
                renderWaypointBeams(camera, partialTick);
            }
            if (options.showWaypointSigns) {
                renderWaypointSigns(camera, partialTick);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastBrightnessX, lastBrightnessY);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableTexture2D();
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            GlStateManager.depthMask(true);
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableAlpha();
        }
    }

    public void renderWaypointBeams(Entity camera, float partialTick) {
        RenderManager renderManager = minecraft.getRenderManager();
        double bottomOfWorld = -renderManager.viewerPosY;

        for (RenderableWaypoint renderable : renderables) {
            Waypoint waypoint = renderable.getWaypoint();
            boolean isEffectivelyActive = waypoint.isActive() || renderable.isHighlighted();

            if (!isEffectivelyActive) continue;

            int x = waypoint.getX();
            int z = waypoint.getZ();
            double distance = Math.sqrt(waypoint.getDistanceSqToCamera(renderManager.viewerPosX, renderManager.viewerPosY, renderManager.viewerPosZ));

            renderBeam(camera, waypoint, distance, x - renderManager.viewerPosX, bottomOfWorld, z - renderManager.viewerPosZ, partialTick);
        }
    }

    public void renderWaypointSigns(Entity camera, float partialTick) {
        if (minecraft.gameSettings.hideGUI) return;

        RenderManager renderManager = minecraft.getRenderManager();
        sortWaypoints(camera, partialTick);
        TextureAtlas textureAtlas = waypointManager.getTextureAtlas();
        boolean shiftDown = minecraft.gameSettings.keyBindSneak.isKeyDown();

        RenderableWaypoint last = renderables.get(renderables.size() - 1);
        for (RenderableWaypoint renderable : renderables) {
            Waypoint waypoint = renderable.getWaypoint();

            boolean isHighlighted = renderable.isHighlighted();
            boolean isEffectivelyActive = waypoint.isActive() || isHighlighted;
            if (!isEffectivelyActive) {
                continue;
            }

            int x = waypoint.getX();
            int z = waypoint.getZ();
            int y = waypoint.getY();
            double distance = Math.sqrt(waypoint.getDistanceSqToCamera(renderManager.viewerPosX, renderManager.viewerPosY, renderManager.viewerPosZ));

            boolean isOutOfRange = options.maxWaypointDisplayDistance >= 0 && distance >= options.maxWaypointDisplayDistance;
            isEffectivelyActive = !isOutOfRange || isHighlighted;
            if (!isEffectivelyActive) {
                continue;
            }

            boolean isPointedAt = renderable.getOffset() != INVALID_OFFSET && (shiftDown || renderable == last);
            if (waypointManager.isWaypointHighlight(waypoint)) {
                // Render base waypoint
                renderSign(waypoint, textureAtlas, isPointedAt, false, distance, x - renderManager.viewerPosX, y - renderManager.viewerPosY + 1.12, z - renderManager.viewerPosZ);
            }
            renderSign(waypoint, textureAtlas, isPointedAt, isHighlighted, distance, x - renderManager.viewerPosX, y - renderManager.viewerPosY + 1.12, z - renderManager.viewerPosZ);
        }
    }

    private void sortWaypoints(Entity camera, float partialTick) {
        RenderManager renderManager = minecraft.getRenderManager();
        Vec3d look = camera.getLook(partialTick);
        for (RenderableWaypoint renderable : renderables) {
            Waypoint waypoint = renderable.getWaypoint();
            boolean isHighlighted = renderable.isHighlighted();
            double distance = Math.sqrt(waypoint.getDistanceSqToCamera(renderManager.viewerPosX, renderManager.viewerPosY, renderManager.viewerPosZ));
            boolean isOutOfRange = options.maxWaypointDisplayDistance >= 0 && distance >= options.maxWaypointDisplayDistance;
            if (!(waypoint.isActive() || isHighlighted) || isOutOfRange && !isHighlighted) {
                renderable.setOffset(INVALID_OFFSET);
            } else {
                renderable.setOffset(getCenterOffset(waypoint, distance, look, renderManager));
            }
        }

        renderables.sort(Collections.reverseOrder());
    }

    private float getCenterOffset(Waypoint waypoint, double distance, Vec3d look, RenderManager renderManager) {
        float dx = (waypoint.getX() + 0.5F) - (float) renderManager.viewerPosX;
        float dy = (waypoint.getY() + 1.5F) - (float) renderManager.viewerPosY;
        float dz = (waypoint.getZ() + 0.5F) - (float) renderManager.viewerPosZ;

        float zo = (float) (look.x * dx + look.y * dy + look.z * dz);
        if (zo < 0.0F) {
            return INVALID_OFFSET;
        }

        float centerOffset = dx * dx + dy * dy + dz * dz - zo * zo;

        double degrees = 5.0 + Math.min(5.0 / distance, 5.0);
        double angle = degrees * ((float) Math.PI / 180.0F);
        double size = Math.max(Math.sin(angle) * distance, 0.5) * options.waypointSignScale;

        if (centerOffset <= size * size) {
            return centerOffset;
        }

        return INVALID_OFFSET;
    }

    private void renderBeam(Entity camera, Waypoint waypoint, double distance, double baseX, double baseY, double baseZ, float partialTick) {
        int height = VoxelConstants.getClientWorld().getHeight();
        float spentTime = camera.ticksExisted + partialTick;
        float texturePos = (float) MathHelper.frac(spentTime * 0.2F - MathHelper.floor(spentTime * 0.1F));

        minecraft.getTextureManager().bindTexture(TileEntityBeaconRenderer.TEXTURE_BEACON_BEAM);
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GlStateManager.enableTexture2D();
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(GL11.GL_LEQUAL);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) baseX + 0.5F, (float) baseY, (float) baseZ + 0.5F);

        GlStateManager.pushMatrix();
        GlStateManager.rotate(spentTime * 2.25F - 45.0F, 0.0F, 1.0F, 0.0F);

        float beamRadius = 0.2F / 1.4142F;
        float beamMaxV = 1.0F - texturePos;
        float beamMinV = height * (0.5F / 0.2F) + beamMaxV;
        int beamColor = waypoint.getUnifiedColor(1.0F);

        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int face = 0; face < 4; ++face) {
            float x = (face == 0 || face == 3) ? -beamRadius : beamRadius;
            float z = (face < 2) ? -beamRadius : beamRadius;
            float x2 = (face < 2) ? -beamRadius : beamRadius;
            float z2 = (face == 1 || face == 2) ? -beamRadius : beamRadius;

            buffer.pos(x, height, z).tex(1.0F, beamMinV).color(ARGB.red(beamColor), ARGB.green(beamColor), ARGB.blue(beamColor), ARGB.alpha(beamColor)).endVertex();
            buffer.pos(x, 0.0F, z).tex(1.0F, beamMaxV).color(ARGB.red(beamColor), ARGB.green(beamColor), ARGB.blue(beamColor), ARGB.alpha(beamColor)).endVertex();
            buffer.pos(x2, 0.0F, z2).tex(0.0F, beamMaxV).color(ARGB.red(beamColor), ARGB.green(beamColor), ARGB.blue(beamColor), ARGB.alpha(beamColor)).endVertex();
            buffer.pos(x2, height, z2).tex(0.0F, beamMinV).color(ARGB.red(beamColor), ARGB.green(beamColor), ARGB.blue(beamColor), ARGB.alpha(beamColor)).endVertex();
        }
        tessellator.draw();

        GlStateManager.popMatrix();

        float glowRadius = 0.25F;
        float glowMaxV = 1.0F - texturePos;
        float glowMinV = height + beamMaxV;
        int glowColor = waypoint.getUnifiedColor(0.125F);

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.depthMask(false);
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int face = 0; face < 4; ++face) {
            float x = (face == 0 || face == 3) ? -glowRadius : glowRadius;
            float z = (face < 2) ? -glowRadius : glowRadius;
            float x2 = (face < 2) ? -glowRadius : glowRadius;
            float z2 = (face == 1 || face == 2) ? -glowRadius : glowRadius;

            buffer.pos(x, height, z).tex(1.0F, glowMinV).color(ARGB.red(glowColor), ARGB.green(glowColor), ARGB.blue(glowColor), ARGB.alpha(glowColor)).endVertex();
            buffer.pos(x, 0.0F, z).tex(1.0F, glowMaxV).color(ARGB.red(glowColor), ARGB.green(glowColor), ARGB.blue(glowColor), ARGB.alpha(glowColor)).endVertex();
            buffer.pos(x2, 0.0F, z2).tex(0.0F, glowMaxV).color(ARGB.red(glowColor), ARGB.green(glowColor), ARGB.blue(glowColor), ARGB.alpha(glowColor)).endVertex();
            buffer.pos(x2, height, z2).tex(0.0F, glowMinV).color(ARGB.red(glowColor), ARGB.green(glowColor), ARGB.blue(glowColor), ARGB.alpha(glowColor)).endVertex();
        }
        tessellator.draw();
        GlStateManager.depthMask(true);

        GlStateManager.popMatrix();
    }

    private void renderSign(Waypoint waypoint, TextureAtlas textureAtlas, boolean isPointedAt, boolean isHighlighted, double distance, double baseX, double baseY, double baseZ) {
        String mainLabel = waypoint.name;
        if (isHighlighted) {
            mainLabel = waypointManager.isCoordinateHighlight(waypoint) ? "X:" + waypoint.getX() + ", Y:" + waypoint.getY() + ", Z:" + waypoint.getZ() : "";
        }
        boolean hideLabels = mainLabel.isEmpty();

        double maxDistance = minecraft.gameSettings.renderDistanceChunks * 16 * MathHelper.SQRT_2 - 8.0;
        double adjustedDistance = distance;
        if (distance > maxDistance) {
            baseX = baseX / distance * maxDistance;
            baseY = baseY / distance * maxDistance;
            baseZ = baseZ / distance * maxDistance;
            adjustedDistance = maxDistance;
        }

        RenderManager renderManager = minecraft.getRenderManager();
        float scale = ((float) adjustedDistance * 0.1F + 1.0F) * 0.0266F * options.waypointSignScale;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) baseX + 0.5F, (float) baseY + 0.5F, (float) baseZ + 0.5F);
        GlStateManager.rotate(-renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);

        float fade = distance > 5.0 ? 1.0F : (float) distance / 5.0F;
        if (!waypoint.enabled && !isHighlighted) {
            fade *= 0.3F;
        }
        boolean focused = isPointedAt && options.highlightSignOnFocus;

        float width = 10.0F;
        float r = isHighlighted ? 1.0F : waypoint.red;
        float g = isHighlighted ? 0.0F : waypoint.green;
        float b = isHighlighted ? 0.0F : waypoint.blue;

        Sprite icon = isHighlighted ? textureAtlas.getAtlasSprite("marker/target") : textureAtlas.getAtlasSprite("selectable/" + waypoint.imageSuffix);
        if (icon == textureAtlas.getMissingImage()) {
            icon = textureAtlas.getAtlasSprite(WaypointManager.fallbackIconLocation);
        }

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.depthMask(false);
        GlStateManager.enableTexture2D();
        textureAtlas.bind();

        int iconColor = ARGB.colorFromFloat(fade, r, g, b);
        setDepthTest(focused, true);
        renderIcon(icon, width, iconColor);

        iconColor = ARGB.colorFromFloat(0.3F * fade, r, g, b);
        setDepthTest(focused, false);
        renderIcon(icon, width, iconColor);

        if (isPointedAt && !hideLabels && options.waypointSignLayout != 0) {
            String distanceLabel;
            if ((options.waypointDistanceConversion == 1 && distance > 1000.0)
                    || options.waypointDistanceConversion == 2 && distance > 10000.0) {
                distanceLabel = getDistanceString(distance / 1000.0) + "km";
            } else {
                distanceLabel = getDistanceString(distance) + "m";
            }

            boolean showSubLabel = options.waypointSignLayout == 1;
            boolean moveLabelDown = options.waypointSignLayout != 2;

            String subLabel = showSubLabel ? distanceLabel : "";
            if (!showSubLabel && !distanceLabel.isEmpty()) {
                mainLabel += " (" + distanceLabel + ")";
            }

            int subLabelY = 26;
            int mainLabelY = moveLabelDown ? 10 : -18;

            GlStateManager.disableTexture2D();
            int backgroundColor = ARGB.colorFromFloat(0.6F * fade, r, g, b);
            int foregroundColor = ARGB.colorFromFloat(0.15F * fade, 0.0F, 0.0F, 0.0F);
            setDepthTest(focused, true);
            renderLabelBackgrounds(mainLabel, subLabel, mainLabelY, subLabelY, backgroundColor, foregroundColor);

            backgroundColor = ARGB.colorFromFloat(0.15F * fade, r, g, b);
            foregroundColor = ARGB.colorFromFloat(0.15F * fade, 0.0F, 0.0F, 0.0F);
            setDepthTest(focused, false);
            renderLabelBackgrounds(mainLabel, subLabel, mainLabelY, subLabelY, backgroundColor, foregroundColor);
            GlStateManager.enableTexture2D();

            int textColor = (int) (255.0F * fade) << 24 | 0x00CCCCCC;
            setDepthTest(focused, false);
            renderLabels(mainLabel, subLabel, mainLabelY, subLabelY, textColor);
        }
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.popMatrix();
    }

    private void setDepthTest(boolean focused, boolean occluded) {
        if (!focused && occluded) {
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
        } else {
            GlStateManager.disableDepth();
        }
    }

    private String getDistanceString(double distance) {
        long roundDist = Math.round(distance * 10.0);
        return (roundDist / 10) + "." + (roundDist % 10);
    }

    private void renderIcon(Sprite icon, float size, int color) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(-size, -size, 0.0F).tex(icon.getMinU(), icon.getMinV()).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(-size, size, 0.0F).tex(icon.getMinU(), icon.getMaxV()).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(size, size, 0.0F).tex(icon.getMaxU(), icon.getMaxV()).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(size, -size, 0.0F).tex(icon.getMaxU(), icon.getMinV()).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        tessellator.draw();
    }

    private void renderLabels(String mainLabel, String subLabel, int mainLabelY, int subLabelY, int color) {
        if ((color >>> 24) < 4) {
            return;
        }

        if (!mainLabel.isEmpty()) {
            float halfWidth = minecraft.fontRenderer.getStringWidth(mainLabel) / 2.0F;
            minecraft.fontRenderer.drawString(mainLabel, -halfWidth, mainLabelY, color, false);
        }

        if (!subLabel.isEmpty()) {
            float halfWidth = minecraft.fontRenderer.getStringWidth(subLabel) / 2.0F;
            float scale = 0.75F;
            GlStateManager.pushMatrix();
            GlStateManager.scale(scale, scale, 1.0F);
            minecraft.fontRenderer.drawString(subLabel, -halfWidth, subLabelY, color, false);
            GlStateManager.popMatrix();
        }
    }

    private void renderLabelBackgrounds(String mainLabel, String subLabel, int mainLabelY, int subLabelY, int color1, int color2) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        if (!mainLabel.isEmpty()) {
            float halfWidth = minecraft.fontRenderer.getStringWidth(mainLabel) / 2.0F;

            float x00 = -halfWidth - 2.0F;
            float x01 = halfWidth + 2.0F;
            float y00 = mainLabelY - 2.0F;
            float y01 = mainLabelY + 9.0F;

            float x10 = -halfWidth - 1.0F;
            float x11 = halfWidth + 1.0F;
            float y10 = mainLabelY - 1.0F;
            float y11 = mainLabelY + 8.0F;

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            quad(buffer, x00, y00, x01, y01, color1);
            quad(buffer, x10, y10, x11, y11, color2);
            tessellator.draw();
        }

        if (!subLabel.isEmpty()) {
            float halfWidth = minecraft.fontRenderer.getStringWidth(subLabel) / 2.0F;
            float scale = 0.75F;

            float x00 = (-halfWidth - 2) * scale;
            float x01 = (halfWidth + 2) * scale;
            float y00 = (subLabelY - 2) * scale;
            float y01 = (subLabelY + 9) * scale;

            float x10 = (-halfWidth - 1) * scale;
            float x11 = (halfWidth + 1) * scale;
            float y10 = (subLabelY - 1) * scale;
            float y11 = (subLabelY + 8) * scale;

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            quad(buffer, x00, y00, x01, y01, color1);
            quad(buffer, x10, y10, x11, y11, color2);
            tessellator.draw();
        }
    }

    private static void quad(BufferBuilder buffer, float x0, float y0, float x1, float y1, int color) {
        buffer.pos(x0, y0, 0.0F).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(x0, y1, 0.0F).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(x1, y1, 0.0F).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
        buffer.pos(x1, y0, 0.0F).color(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color)).endVertex();
    }

    public static class RenderableWaypoint implements Comparable<RenderableWaypoint> {
        private final Waypoint waypoint;
        private final boolean highlighted;

        private float offset;

        public RenderableWaypoint(Waypoint waypoint, boolean highlighted) {
            this.waypoint = waypoint;
            this.highlighted = highlighted;
        }

        public Waypoint getWaypoint() {
            return waypoint;
        }

        public boolean isHighlighted() {
            return highlighted;
        }

        public float getOffset() {
            return offset;
        }

        public void setOffset(float offset) {
            this.offset = offset;
        }

        public int compareTo(RenderableWaypoint o) {
            boolean skip1 = offset == INVALID_OFFSET || (!waypoint.enabled && !highlighted) || !waypoint.inWorld || !waypoint.inDimension;
            boolean skip2 = o.offset == INVALID_OFFSET || (!o.waypoint.enabled && !o.highlighted) || !o.waypoint.inWorld || !o.waypoint.inDimension;

            if (skip1 && !skip2) return 1;
            if (!skip1 && skip2) return -1;

            return Float.compare(offset, o.offset);
        }
    }
}
