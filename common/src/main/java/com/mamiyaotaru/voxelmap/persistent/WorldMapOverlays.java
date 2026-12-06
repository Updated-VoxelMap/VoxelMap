package com.mamiyaotaru.voxelmap.persistent;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.Radar;
import com.mamiyaotaru.voxelmap.RadarSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.map3d.ObliqueMapView;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import com.mamiyaotaru.voxelmap.overlay.OverlayIcons;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import com.mamiyaotaru.voxelmap.util.Contact;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import org.joml.Vector2d;

final class WorldMapOverlays {
    private static final int ICON_SIZE = 16;
    private static final Map<OverlayRegion, double[]> TERRAIN_TOPS = new WeakHashMap<>();

    private WorldMapOverlays() {
    }

    @Desugar
    record View(boolean oldNorth, float mapCenterX, float mapCenterZ, float mapToGui, float screenCenterX, float screenCenterY, int top, int bottom, int width, ObliqueMapView oblique) {
        Vector2d point(double x, double y, double z) {
            return this.oblique != null ? this.oblique.worldToScreen(x, y, z) : new Vector2d(this.screenX(x, z), this.screenY(x, z));
        }

        float screenX(double x, double z) {
            return this.oldNorth ? this.screenCenterX + (float) ((-z - this.mapCenterX) * this.mapToGui) : this.screenCenterX + (float) ((x - this.mapCenterX) * this.mapToGui);
        }

        float screenY(double x, double z) {
            return this.oldNorth ? this.screenCenterY + (float) ((x - this.mapCenterZ) * this.mapToGui) : this.screenCenterY + (float) ((z - this.mapCenterZ) * this.mapToGui);
        }

        float worldCenterX() {
            return this.oldNorth ? this.mapCenterZ : this.mapCenterX;
        }

        float worldCenterZ() {
            return this.oldNorth ? -this.mapCenterX : this.mapCenterZ;
        }

        float worldRadius() {
            if (this.oblique != null) {
                return (float) Math.hypot(this.width / 2.0, (this.bottom - this.top) / 2.0 / Math.sin(Math.toRadians(60.0))) / this.mapToGui + 1.0F;
            }
            return Math.max(this.width / 2.0F, (this.bottom - this.top) / 2.0F) / this.mapToGui + 1.0F;
        }
    }

    static void drawGrid(GuiGraphics graphics, View view) {
        float radius = view.worldRadius();
        float minX = view.worldCenterX() - radius;
        float maxX = view.worldCenterX() + radius;
        float minZ = view.worldCenterZ() - radius;
        float maxZ = view.worldCenterZ() + radius;
        float width = 1.0F / view.mapToGui();
        if (16.0F * view.mapToGui() >= 8.0F) {
            drawGridLines(graphics, minX, maxX, minZ, maxZ, 16, width, 0x30FFFFFF);
        }
        if (512.0F * view.mapToGui() >= 8.0F) {
            drawGridLines(graphics, minX, maxX, minZ, maxZ, 512, width, 0x70FFFFFF);
        }
    }

    private static void drawGridLines(GuiGraphics graphics, float minX, float maxX, float minZ, float maxZ, int step, float width, int color) {
        float half = width / 2.0F;
        for (float x = (float) Math.floor(minX / step) * step; x <= maxX; x += step) {
            VoxelMapGuiGraphics.fillGradient(graphics, x - half, minZ, x + half, maxZ, color, color, color, color);
        }
        for (float z = (float) Math.floor(minZ / step) * step; z <= maxZ; z += step) {
            VoxelMapGuiGraphics.fillGradient(graphics, minX, z - half, maxX, z + half, color, color, color, color);
        }
    }

    static void drawRegions(GuiGraphics graphics, View view, MapSettingsManager options) {
        if (!options.regionsShown()) {
            return;
        }
        float radius = view.worldRadius();
        float minX = view.worldCenterX() - radius;
        float maxX = view.worldCenterX() + radius;
        float minZ = view.worldCenterZ() - radius;
        float maxZ = view.worldCenterZ() + radius;
        float strokeWidth = 2.0F / (float) new ScaledResolution(VoxelConstants.getMinecraft()).getScaleFactor() / (view.oblique() != null ? 1.0F : view.mapToGui());
        Quads quads = new Quads();
        for (OverlayRegion region : OverlayManager.regions()) {
            if (!OverlayManager.isVisible(region.categoryId()) || !region.intersects(minX, minZ, maxX, maxZ)) {
                continue;
            }
            if (view.oblique() != null) {
                drawFlat(graphics, quads, view, region, strokeWidth);
                continue;
            }
            float[] t = region.triangles();
            if ((region.fillColor() >>> 24) != 0) {
                for (int i = 0; i + 5 < t.length; i += 6) {
                    VoxelMapGuiGraphics.triangle(graphics, t[i], t[i + 1], t[i + 2], t[i + 3], t[i + 4], t[i + 5], region.fillColor());
                }
            }
            if ((region.strokeColor() >>> 24) != 0) {
                float[] xs = region.xs();
                float[] zs = region.zs();
                for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
                    VoxelMapGuiGraphics.line(graphics, xs[j], zs[j], xs[i], zs[i], strokeWidth, region.strokeColor());
                }
            }
        }
    }

    static void drawWorldBorder(GuiGraphics graphics, View view, MapSettingsManager options, double borderMinX, double borderMinZ, double borderMaxX, double borderMaxZ) {
        if (!options.worldBorder || view.oblique() == null) {
            return;
        }
        float radius = view.worldRadius();
        double minX = view.worldCenterX() - radius;
        double maxX = view.worldCenterX() + radius;
        double minZ = view.worldCenterZ() - radius;
        double maxZ = view.worldCenterZ() + radius;
        boolean visible = (borderMinZ >= minZ && borderMinZ <= maxZ) || (borderMaxZ >= minZ && borderMaxZ <= maxZ) || (borderMinX >= minX && borderMinX <= maxX) || (borderMaxX >= minX && borderMaxX <= maxX);
        if (!visible) {
            return;
        }
        double y = borderTop(view.oblique(), borderMinX, borderMinZ, borderMaxX, borderMaxZ);
        if (Double.isNaN(y)) {
            return;
        }
        float strokeWidth = 2.0F / (float) new ScaledResolution(VoxelConstants.getMinecraft()).getScaleFactor();
        Quads quads = new Quads();
        borderEdge(quads, view, false, borderMinZ, borderMinX, borderMaxX, minX, maxX, minZ, maxZ, y, strokeWidth);
        borderEdge(quads, view, false, borderMaxZ, borderMinX, borderMaxX, minX, maxX, minZ, maxZ, y, strokeWidth);
        borderEdge(quads, view, true, borderMinX, borderMinZ, borderMaxZ, minZ, maxZ, minX, maxX, y, strokeWidth);
        borderEdge(quads, view, true, borderMaxX, borderMinZ, borderMaxZ, minZ, maxZ, minX, maxX, y, strokeWidth);
        if (quads.count > 0) {
            quads.flush(graphics, 0xFFFF0000);
        }
    }

    private static void borderEdge(Quads quads, View view, boolean alongZ, double fixed, double from, double to, double viewFrom, double viewTo, double fixedMin, double fixedMax, double y, float strokeWidth) {
        if (fixed < fixedMin || fixed > fixedMax) {
            return;
        }
        double start = Math.max(from, viewFrom);
        double end = Math.min(to, viewTo);
        if (start >= end) {
            return;
        }
        Vector2d a = alongZ ? view.point(fixed, y, start) : view.point(start, y, fixed);
        Vector2d b = alongZ ? view.point(fixed, y, end) : view.point(end, y, fixed);
        quads.line(a, b, strokeWidth);
    }

    private static double borderTop(ObliqueMapView oblique, double minX, double minZ, double maxX, double maxZ) {
        long now = System.currentTimeMillis();
        if (borderTopUntil > now && borderTopKey[0] == minX && borderTopKey[1] == minZ && borderTopKey[2] == maxX && borderTopKey[3] == maxZ) {
            return borderTopValue;
        }
        double top = Double.NaN;
        double stepX = Math.max(1.0, (maxX - minX) / 256.0);
        double stepZ = Math.max(1.0, (maxZ - minZ) / 256.0);
        for (double x = minX + 0.5; x < maxX; x += stepX) {
            top = higher(top, oblique.knownGroundY(x, minZ + 0.5));
            top = higher(top, oblique.knownGroundY(x, maxZ - 0.5));
        }
        for (double z = minZ + 0.5; z < maxZ; z += stepZ) {
            top = higher(top, oblique.knownGroundY(minX + 0.5, z));
            top = higher(top, oblique.knownGroundY(maxX - 0.5, z));
        }
        borderTopKey = new double[] { minX, minZ, maxX, maxZ };
        borderTopValue = top;
        borderTopUntil = now + 2000L;
        return top;
    }

    private static double higher(double top, double y) {
        return Double.isNaN(y) || y <= top ? top : y;
    }

    private static void drawFlat(GuiGraphics graphics, Quads quads, View view, OverlayRegion region, float strokeWidth) {
        double y = regionTop(view, region);
        float[] xs = region.xs();
        float[] zs = region.zs();
        int n = xs.length;
        Vector2d[] points = new Vector2d[n];
        for (int i = 0; i < n; i++) {
            points[i] = view.point(xs[i], y, zs[i]);
        }
        if ((region.fillColor() >>> 24) != 0) {
            face(quads, view, region.triangles(), y);
            quads.flush(graphics, region.fillColor());
        }
        if ((region.strokeColor() >>> 24) != 0) {
            for (int i = 0, j = n - 1; i < n; j = i++) {
                quads.line(points[j], points[i], strokeWidth);
            }
            quads.flush(graphics, region.strokeColor());
        }
    }

    private static void face(Quads quads, View view, float[] t, double y) {
        for (int i = 0; i + 5 < t.length; i += 6) {
            Vector2d a = view.point(t[i], y, t[i + 1]);
            Vector2d b = view.point(t[i + 2], y, t[i + 3]);
            Vector2d c = view.point(t[i + 4], y, t[i + 5]);
            quads.add((float) a.x, (float) a.y, (float) b.x, (float) b.y, (float) c.x, (float) c.y, (float) c.x, (float) c.y);
        }
    }

    private static double regionTop(View view, OverlayRegion region) {
        return region.hasY() && region.minY() == region.maxY() ? region.maxY() : terrainTop(view.oblique(), region);
    }

    private static double terrainTop(ObliqueMapView oblique, OverlayRegion region) {
        long now = System.currentTimeMillis();
        double[] cached = TERRAIN_TOPS.get(region);
        if (cached != null && cached[1] > now) {
            return cached[0];
        }
        double top = Double.NaN;
        float step = Math.max(1.0F, Math.max(region.maxX() - region.minX(), region.maxZ() - region.minZ()) / 64.0F);
        for (float x = (float) Math.floor(region.minX()) + 0.5F; x < region.maxX(); x += step) {
            for (float z = (float) Math.floor(region.minZ()) + 0.5F; z < region.maxZ(); z += step) {
                if (region.contains(x, z)) {
                    double y = oblique.knownGroundY(x, z);
                    if (!Double.isNaN(y) && !(y <= top)) {
                        top = y;
                    }
                }
            }
        }
        if (Double.isNaN(top)) {
            top = oblique.groundY(region.labelX(), region.labelZ());
        }
        TERRAIN_TOPS.put(region, new double[] { top, now + 2000L });
        return top;
    }

    private static double[] borderTopKey = new double[4];
    private static double borderTopValue = Double.NaN;
    private static long borderTopUntil;

    private static final class Quads {
        private float[] points = new float[256];
        private int count;

        void add(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3) {
            if (this.count + 8 > this.points.length) {
                this.points = Arrays.copyOf(this.points, this.points.length * 2);
            }
            float[] p = this.points;
            int i = this.count;
            p[i] = x0;
            p[i + 1] = y0;
            p[i + 2] = x1;
            p[i + 3] = y1;
            p[i + 4] = x2;
            p[i + 5] = y2;
            p[i + 6] = x3;
            p[i + 7] = y3;
            this.count += 8;
        }

        void line(float x0, float y0, float x1, float y1, float width) {
            float dx = x1 - x0;
            float dy = y1 - y0;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 1.0E-6F) {
                return;
            }
            float nx = -dy / length * width / 2.0F;
            float ny = dx / length * width / 2.0F;
            this.add(x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny);
        }

        void line(Vector2d a, Vector2d b, float width) {
            this.line((float) a.x, (float) a.y, (float) b.x, (float) b.y, width);
        }

        void flush(GuiGraphics graphics, int color) {
            VoxelMapGuiGraphics.quads(graphics, Arrays.copyOf(this.points, this.count), this.count, color);
            this.count = 0;
        }
    }

    static OverlayRegion hoveredRegion(MapSettingsManager options, double x, double z) {
        if (!options.regionsShown()) {
            return null;
        }
        OverlayRegion hovered = null;
        for (OverlayRegion region : OverlayManager.regions()) {
            if (OverlayManager.isVisible(region.categoryId()) && region.contains(x, z)) {
                hovered = region;
            }
        }
        return hovered;
    }

    static void drawRegionLabels(GuiGraphics graphics, FontRenderer font, View view, MapSettingsManager options) {
        if (!options.regionsShown()) {
            return;
        }
        for (OverlayRegion region : OverlayManager.regions()) {
            if (region.label().isEmpty() || !OverlayManager.isVisible(region.categoryId())) {
                continue;
            }
            float sizeX = (region.maxX() - region.minX()) * view.mapToGui();
            float sizeZ = (region.maxZ() - region.minZ()) * view.mapToGui();
            int textWidth = font.getStringWidth(region.label());
            if (Math.max(sizeX, sizeZ) < textWidth + 8 || Math.min(sizeX, sizeZ) < 12) {
                continue;
            }
            Vector2d label = view.oblique() != null ? view.point(region.labelX(), regionTop(view, region), region.labelZ()) : view.point(region.labelX(), 0.0, region.labelZ());
            float x = (float) label.x;
            float y = (float) label.y;
            if (y < view.top() + 4 || y > view.bottom() - 12 || x < -textWidth || x > view.width() + textWidth) {
                continue;
            }
            text(graphics, font, new TextComponentString(region.label()), x - textWidth / 2.0F, y - 4);
        }
    }

    private static void text(GuiGraphics graphics, FontRenderer font, ITextComponent text, float x, float y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    static OverlayMarker drawMarkers(GuiGraphics graphics, FontRenderer font, View view, MapSettingsManager options, boolean showNames, int mouseX, int mouseY) {
        if (!options.markersShown()) {
            return null;
        }
        TextureAtlas atlas = VoxelConstants.getVoxelMapInstance().getWaypointManager().getTextureAtlas();
        Sprite fallback = atlas.getAtlasSprite(WaypointManager.fallbackIconLocation);
        OverlayMarker hovered = null;
        for (OverlayMarker marker : OverlayManager.markers()) {
            if (!OverlayManager.isVisible(marker.categoryId())) {
                continue;
            }
            Vector2d point = view.point(marker.x() + 0.5, marker.y() + 1.0, marker.z() + 0.5);
            float x = (float) point.x;
            float y = (float) point.y;
            if (y < view.top() || y > view.bottom() || x < -ICON_SIZE || x > view.width() + ICON_SIZE) {
                continue;
            }
            ResourceLocation icon = marker.iconHash().isEmpty() ? null : OverlayIcons.get(marker.iconHash());
            if (icon != null) {
                VoxelMapGuiGraphics.blitFloat(graphics, RenderPipelines.GUI_TEXTURED, icon, x - ICON_SIZE / 2.0F, y - ICON_SIZE / 2.0F, ICON_SIZE, ICON_SIZE, 0, 1, 0, 1, 0xFFFFFFFF);
            } else {
                fallback.blit(graphics, RenderPipelines.GUI_TEXTURED, x - ICON_SIZE / 2.0F, y - ICON_SIZE / 2.0F, ICON_SIZE, ICON_SIZE, marker.color() | 0xFF000000);
            }
            if (showNames && !marker.label().isEmpty() && y + ICON_SIZE < view.bottom()) {
                int textWidth = font.getStringWidth(marker.label());
                text(graphics, font, new TextComponentString(marker.label()), x - textWidth / 2.0F, y + ICON_SIZE / 2.0F);
            }
            if (Math.abs(mouseX - x) <= ICON_SIZE / 2.0F && Math.abs(mouseY - y) <= ICON_SIZE / 2.0F) {
                hovered = marker;
            }
        }
        return hovered;
    }

    static LivePlayers.Entry drawLivePlayers(GuiGraphics graphics, FontRenderer font, View view, MapSettingsManager options, int mouseX, int mouseY) {
        Radar radar = VoxelConstants.getVoxelMapInstance().getFullRadar();
        if (!options.showLivePlayers || radar == null) {
            return null;
        }
        RadarSettingsManager radarOptions = VoxelConstants.getVoxelMapInstance().getRadarOptions();
        long now = System.currentTimeMillis();
        LivePlayers.Entry hovered = null;
        for (LivePlayers.Entry player : LivePlayers.current(now)) {
            Vector2d point = view.point(player.x(now) + 0.5, player.y(now) + 1.0, player.z(now) + 0.5);
            float x = (float) point.x;
            float y = (float) point.y;
            if (y < view.top() || y > view.bottom() || x < -ICON_SIZE || x > view.width() + ICON_SIZE) {
                continue;
            }
            Contact contact = radar.liveContact(LivePlayers.entity(player, now));
            float scale = contact.icon == null ? 0.0F : ICON_SIZE * 0.66F / Math.max(contact.icon.getIconWidth(), contact.icon.getIconHeight());
            float width = contact.icon == null ? 0.0F : contact.icon.getIconWidth() * scale;
            float height = contact.icon == null ? 0.0F : contact.icon.getIconHeight() * scale;
            if (contact.icon != null) {
                contact.icon.blit(graphics, RenderPipelines.GUI_TEXTURED, x - width / 2.0F, y - height / 2.0F, width, height);
            }
            if (contact.name != null && radarOptions.showPlayerNames && y + height < view.bottom()) {
                text(graphics, font, contact.name, x - font.getStringWidth(contact.name.getFormattedText()) / 2.0F, y + height / 2.0F);
            }
            if (Math.abs(mouseX - x) <= width / 2.0F + 1 && Math.abs(mouseY - y) <= height / 2.0F + 1) {
                hovered = player;
            }
        }
        return hovered;
    }
}
