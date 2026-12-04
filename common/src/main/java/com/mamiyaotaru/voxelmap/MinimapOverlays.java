package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import com.mamiyaotaru.voxelmap.overlay.OverlayIcons;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.rendering.SubmitPass;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTypes;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import org.joml.Matrix4fStack;

final class MinimapOverlays {
    private static final float ICON_SIZE = 8.0F;

    private MinimapOverlays() {
    }

    static void drawRegions(SubmitPass pass, Matrix4fStack matrixStack, MapSettingsManager options, double centerX, double centerZ, float radius, float strokeWidth, float depth) {
        if (!options.regionsShown() || OverlayManager.regions().isEmpty()) {
            return;
        }
        float minX = (float) centerX - radius;
        float maxX = (float) centerX + radius;
        float minZ = (float) centerZ - radius;
        float maxZ = (float) centerZ + radius;
        float half = strokeWidth / 2.0F;
        pass.setRenderType(VoxelMapRenderTypes.TEXT_BACKGROUND_GEQUAL_DEPTH);
        for (OverlayRegion region : OverlayManager.regions()) {
            if (!OverlayManager.isVisible(region.categoryId()) || !region.intersects(minX, minZ, maxX, maxZ)) {
                continue;
            }
            int fill = region.fillColor();
            int stroke = region.strokeColor();
            float[] t = region.triangles();
            float[] xs = region.xs();
            float[] zs = region.zs();
            pass.submitGeometry(matrixStack, (pose, buffer) -> {
                if ((fill >>> 24) != 0) {
                    for (int i = 0; i + 5 < t.length; i += 6) {
                        float ax = (float) (t[i] - centerX);
                        float az = (float) (t[i + 1] - centerZ);
                        float bx = (float) (t[i + 2] - centerX);
                        float bz = (float) (t[i + 3] - centerZ);
                        float cx = (float) (t[i + 4] - centerX);
                        float cz = (float) (t[i + 5] - centerZ);
                        buffer.vertex(pose.pose(), ax, az, depth).color(ARGB.red(fill), ARGB.green(fill), ARGB.blue(fill), ARGB.alpha(fill)).endVertex();
                        buffer.vertex(pose.pose(), cx, cz, depth).color(ARGB.red(fill), ARGB.green(fill), ARGB.blue(fill), ARGB.alpha(fill)).endVertex();
                        buffer.vertex(pose.pose(), bx, bz, depth).color(ARGB.red(fill), ARGB.green(fill), ARGB.blue(fill), ARGB.alpha(fill)).endVertex();
                        buffer.vertex(pose.pose(), bx, bz, depth).color(ARGB.red(fill), ARGB.green(fill), ARGB.blue(fill), ARGB.alpha(fill)).endVertex();
                    }
                }
                if ((stroke >>> 24) != 0) {
                    for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
                        float ax = (float) (xs[j] - centerX);
                        float az = (float) (zs[j] - centerZ);
                        float bx = (float) (xs[i] - centerX);
                        float bz = (float) (zs[i] - centerZ);
                        float length = MathHelper.sqrt_float((bx - ax) * (bx - ax) + (bz - az) * (bz - az));
                        if (length <= 0.0F) {
                            continue;
                        }
                        float nx = -(bz - az) / length * half;
                        float nz = (bx - ax) / length * half;
                        buffer.vertex(pose.pose(), ax + nx, az + nz, depth).color(ARGB.red(stroke), ARGB.green(stroke), ARGB.blue(stroke), ARGB.alpha(stroke)).endVertex();
                        buffer.vertex(pose.pose(), bx + nx, bz + nz, depth).color(ARGB.red(stroke), ARGB.green(stroke), ARGB.blue(stroke), ARGB.alpha(stroke)).endVertex();
                        buffer.vertex(pose.pose(), bx - nx, bz - nz, depth).color(ARGB.red(stroke), ARGB.green(stroke), ARGB.blue(stroke), ARGB.alpha(stroke)).endVertex();
                        buffer.vertex(pose.pose(), ax - nx, az - nz, depth).color(ARGB.red(stroke), ARGB.green(stroke), ARGB.blue(stroke), ARGB.alpha(stroke)).endVertex();
                    }
                }
            });
        }
        pass.nextDraw();
    }

    static void drawMarkers(SubmitPass pass, Matrix4fStack matrixStack, MapSettingsManager options, TextureAtlas textureAtlas, double centerX, double centerZ, float x, float y, float blockScale, float rotation, boolean square, float limit, float depth) {
        if (!options.markersShown() || OverlayManager.markers().isEmpty()) {
            return;
        }
        float cos = MathHelper.cos(rotation * ((float) Math.PI / 180.0F));
        float sin = MathHelper.sin(rotation * ((float) Math.PI / 180.0F));
        Sprite fallback = textureAtlas.getAtlasSprite(WaypointManager.fallbackIconLocation);
        for (OverlayMarker marker : OverlayManager.markers()) {
            if (!OverlayManager.isVisible(marker.categoryId())) {
                continue;
            }
            float dx = (float) (marker.x() + 0.5 - centerX) * blockScale;
            float dz = (float) (marker.z() + 0.5 - centerZ) * blockScale;
            float px = dx * cos - dz * sin;
            float py = dx * sin + dz * cos;
            if (square ? Math.abs(px) > limit || Math.abs(py) > limit : px * px + py * py >= limit * limit) {
                continue;
            }
            ResourceLocation icon = marker.iconHash().isEmpty() ? null : OverlayIcons.get(marker.iconHash());
            if (icon != null) {
                pass.setRenderType(VoxelMapRenderTypes.GUI_TEXTURED_GEQUAL_DEPTH.apply(icon));
                pass.submitQuad(matrixStack, x + px - ICON_SIZE / 2.0F, y + py - ICON_SIZE / 2.0F, depth, ICON_SIZE, ICON_SIZE, 0xFFFFFFFF);
            } else {
                pass.setRenderType(VoxelMapRenderTypes.GUI_TEXTURED_GEQUAL_DEPTH.apply(textureAtlas.getIdentifier()));
                pass.submitQuad(matrixStack, fallback, x + px - ICON_SIZE / 2.0F, y + py - ICON_SIZE / 2.0F, depth, ICON_SIZE, ICON_SIZE, marker.color() | 0xFF000000);
            }
        }
        pass.nextDraw();
    }

    static void drawLivePlayers(SubmitPass pass, Matrix4fStack matrixStack, MapSettingsManager options, double centerX, double centerZ, float x, float y, float blockScale, float rotation, boolean square, float limit, float depth, boolean radarDrawn) {
        if (!options.showLivePlayers) {
            return;
        }
        long now = System.currentTimeMillis();
        List<LivePlayers.Entry> players = LivePlayers.current(now);
        if (players.isEmpty()) {
            return;
        }
        RadarSettingsManager radar = VoxelConstants.getVoxelMapInstance().getRadarOptions();
        boolean radarPlayers = radarDrawn && radar.radarAllowed && radar.radarPlayersAllowed && radar.showRadar && radar.showPlayers;
        float cos = MathHelper.cos(rotation * ((float) Math.PI / 180.0F));
        float sin = MathHelper.sin(rotation * ((float) Math.PI / 180.0F));
        float size = ICON_SIZE;
        for (LivePlayers.Entry player : players) {
            if (radarPlayers && Minecraft.getMinecraft().theWorld != null && Legacy.playerByUUID(Minecraft.getMinecraft().theWorld, player.id()) != null) {
                continue;
            }
            float dx = (float) (player.x(now) + 0.5 - centerX) * blockScale;
            float dz = (float) (player.z(now) + 0.5 - centerZ) * blockScale;
            float px = dx * cos - dz * sin;
            float py = dx * sin + dz * cos;
            if (square ? Math.abs(px) > limit || Math.abs(py) > limit : px * px + py * py >= limit * limit) {
                continue;
            }
            pass.setRenderType(VoxelMapRenderTypes.GUI_TEXTURED_GEQUAL_DEPTH.apply(LivePlayers.skinTexture(player.id())));
            pass.submitQuad(matrixStack, x + px - size / 2.0F, y + py - size / 2.0F, depth, size, size, 8.0F / 64.0F, 16.0F / 64.0F, 8.0F / 32.0F, 16.0F / 32.0F, 0xFFFFFFFF);
            pass.submitQuad(matrixStack, x + px - size / 2.0F, y + py - size / 2.0F, depth, size, size, 40.0F / 64.0F, 48.0F / 64.0F, 8.0F / 32.0F, 16.0F / 32.0F, 0xFFFFFFFF);
            pass.nextDraw();
        }
    }
}
