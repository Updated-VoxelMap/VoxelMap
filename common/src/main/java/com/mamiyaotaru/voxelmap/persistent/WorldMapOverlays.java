package com.mamiyaotaru.voxelmap.persistent;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import net.minecraft.util.MathHelper;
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
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.util.ResourceLocation;
import org.joml.Vector2d;

final class WorldMapOverlays {
    private static final int ICON_SIZE = 16;

    private WorldMapOverlays() {
    }

    @Desugar
    record View(boolean oldNorth, float mapCenterX, float mapCenterZ, float mapToGui, float screenCenterX, float screenCenterY, int top, int bottom, int width, ObliqueMapView oblique) {
        Vector2d point(double x, double y, double z) {
            return this.oblique != null ? this.oblique.worldToScreen(x, y, z) : new Vector2d(this.screenX(x, z), this.screenY(x, z));
        }

        Vector2d ground(double x, double z) {
            if (this.oblique == null) {
                return new Vector2d(this.screenX(x, z), this.screenY(x, z));
            }
            double y = this.oblique.groundY(x, z);
            for (int i = 0; i < 4; i++) {
                y = Math.max(y, this.oblique.groundY(x + (i == 0 ? 2 : i == 1 ? -2 : 0), z + (i == 2 ? 2 : i == 3 ? -2 : 0)));
            }
            return this.oblique.worldToScreen(x, y, z);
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
        float strokeWidth = 2.0F / (float) new ScaledResolution(VoxelConstants.getMinecraft(), VoxelConstants.getMinecraft().displayWidth, VoxelConstants.getMinecraft().displayHeight).getScaleFactor() / (view.oblique() != null ? 1.0F : view.mapToGui());
        float step = Math.max(2.0F, 12.0F / view.mapToGui());
        Map<Long, Vector2d> grounds = new HashMap<>();
        Quads quads = new Quads();
        for (OverlayRegion region : OverlayManager.regions()) {
            if (!OverlayManager.isVisible(region.categoryId()) || !region.intersects(minX, minZ, maxX, maxZ)) {
                continue;
            }
            float[] t = region.triangles();
            int depth = view.oblique() == null ? 0 : subdivisions(t, step);
            if ((region.fillColor() >>> 24) != 0) {
                for (int i = 0; i + 5 < t.length; i += 6) {
                    if (view.oblique() != null) {
                        drapedTriangle(quads, view, grounds, t[i], t[i + 1], t[i + 2], t[i + 3], t[i + 4], t[i + 5], depth);
                    } else {
                        VoxelMapGuiGraphics.triangle(graphics, t[i], t[i + 1], t[i + 2], t[i + 3], t[i + 4], t[i + 5], region.fillColor());
                    }
                }
                quads.flush(graphics, region.fillColor());
            }
            if ((region.strokeColor() >>> 24) != 0) {
                float[] xs = region.xs();
                float[] zs = region.zs();
                for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
                    if (view.oblique() != null) {
                        drapedLine(quads, view, grounds, xs[j], zs[j], xs[i], zs[i], 1 << depth, strokeWidth);
                    } else {
                        VoxelMapGuiGraphics.line(graphics, xs[j], zs[j], xs[i], zs[i], strokeWidth, region.strokeColor());
                    }
                }
                quads.flush(graphics, region.strokeColor());
            }
        }
    }

    private static int subdivisions(float[] t, float step) {
        double longest = 0.0;
        for (int i = 0; i + 5 < t.length; i += 6) {
            longest = Math.max(longest, Math.max(Math.hypot(t[i + 2] - t[i], t[i + 3] - t[i + 1]), Math.max(Math.hypot(t[i + 4] - t[i + 2], t[i + 5] - t[i + 3]), Math.hypot(t[i] - t[i + 4], t[i + 1] - t[i + 5]))));
        }
        return MathHelper.clamp_int((int) Math.ceil(Math.log(Math.max(1.0, longest / step)) / Math.log(2.0)), 0, 7);
    }

    private static Vector2d ground(View view, Map<Long, Vector2d> grounds, float x, float z) {
        return grounds.computeIfAbsent((long) Float.floatToIntBits(x) << 32 | Float.floatToIntBits(z) & 0xFFFFFFFFL, key -> view.ground(x, z));
    }

    private static void drapedLine(Quads quads, View view, Map<Long, Vector2d> grounds, float x0, float z0, float x1, float z1, int segments, float width) {
        Vector2d previous = ground(view, grounds, x0, z0);
        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            Vector2d next = ground(view, grounds, x0 + (x1 - x0) * t, z0 + (z1 - z0) * t);
            if (onScreen(view, previous) || onScreen(view, next)) {
                quads.line((float) previous.x, (float) previous.y, (float) next.x, (float) next.y, width);
            }
            previous = next;
        }
    }

    private static void drapedTriangle(Quads quads, View view, Map<Long, Vector2d> grounds, float ax, float az, float bx, float bz, float cx, float cz, int depth) {
        float radius = view.worldRadius();
        if (Math.max(ax, Math.max(bx, cx)) < view.worldCenterX() - radius || Math.min(ax, Math.min(bx, cx)) > view.worldCenterX() + radius
                || Math.max(az, Math.max(bz, cz)) < view.worldCenterZ() - radius || Math.min(az, Math.min(bz, cz)) > view.worldCenterZ() + radius) {
            return;
        }
        if (depth > 0) {
            float abx = (ax + bx) / 2.0F;
            float abz = (az + bz) / 2.0F;
            float bcx = (bx + cx) / 2.0F;
            float bcz = (bz + cz) / 2.0F;
            float cax = (cx + ax) / 2.0F;
            float caz = (cz + az) / 2.0F;
            drapedTriangle(quads, view, grounds, ax, az, abx, abz, cax, caz, depth - 1);
            drapedTriangle(quads, view, grounds, abx, abz, bx, bz, bcx, bcz, depth - 1);
            drapedTriangle(quads, view, grounds, cax, caz, bcx, bcz, cx, cz, depth - 1);
            drapedTriangle(quads, view, grounds, abx, abz, bcx, bcz, cax, caz, depth - 1);
            return;
        }
        Vector2d a = ground(view, grounds, ax, az);
        Vector2d b = ground(view, grounds, bx, bz);
        Vector2d c = ground(view, grounds, cx, cz);
        if (onScreen(view, a) || onScreen(view, b) || onScreen(view, c)) {
            quads.add((float) a.x, (float) a.y, (float) b.x, (float) b.y, (float) c.x, (float) c.y, (float) c.x, (float) c.y);
        }
    }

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

        void flush(GuiGraphics graphics, int color) {
            VoxelMapGuiGraphics.quads(graphics, Arrays.copyOf(this.points, this.count), this.count, color);
            this.count = 0;
        }
    }

    private static boolean onScreen(View view, Vector2d point) {
        return point.x >= -64 && point.x <= view.width() + 64 && point.y >= view.top() - 64 && point.y <= view.bottom() + 64;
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
            Vector2d label = view.ground(region.labelX(), region.labelZ());
            float x = (float) label.x;
            float y = (float) label.y;
            if (y < view.top() + 4 || y > view.bottom() - 12 || x < -textWidth || x > view.width() + textWidth) {
                continue;
            }
            graphics.drawString(font, region.label(), (int) (x - textWidth / 2.0F), (int) (y - 4), 0xFFFFFFFF, true);
        }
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
                graphics.drawString(font, marker.label(), (int) (x - textWidth / 2.0F), (int) (y + ICON_SIZE / 2.0F), 0xFFFFFFFF, true);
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
                graphics.drawString(font, contact.name, (int) (x - font.getStringWidth(contact.name.getFormattedText()) / 2.0F), (int) (y + height / 2.0F), 0xFFFFFFFF, true);
            }
            if (Math.abs(mouseX - x) <= width / 2.0F + 1 && Math.abs(mouseY - y) <= height / 2.0F + 1) {
                hovered = player;
            }
        }
        return hovered;
    }
}
