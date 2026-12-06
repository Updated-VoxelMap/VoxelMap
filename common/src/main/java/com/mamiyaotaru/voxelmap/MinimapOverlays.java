package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.util.ARGB;
import com.mamiyaotaru.voxelmap.entityrender.EntityMapImageManager;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import com.mamiyaotaru.voxelmap.overlay.OverlayIcons;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.rendering.SubmitPass;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTypes;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import com.mamiyaotaru.voxelmap.util.Contact;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.border.WorldBorder;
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

    static void drawWorldBorder(SubmitPass pass, Matrix4fStack matrixStack, MapSettingsManager options, WorldBorder border, double centerX, double centerZ, float radius, float strokeWidth, float depth) {
        if (!options.worldBorder || border == null) {
            return;
        }
        double minX = centerX - radius;
        double maxX = centerX + radius;
        double minZ = centerZ - radius;
        double maxZ = centerZ + radius;
        double x1 = border.minX();
        double z1 = border.minZ();
        double x2 = border.maxX();
        double z2 = border.maxZ();
        if (x1 > maxX || x2 < minX || z1 > maxZ || z2 < minZ || x1 < minX && x2 > maxX && z1 < minZ && z2 > maxZ) {
            return;
        }
        float half = strokeWidth / 2.0F;
        float left = (float) (Math.max(x1, minX) - centerX) - half;
        float right = (float) (Math.min(x2, maxX) - centerX) + half;
        float top = (float) (Math.max(z1, minZ) - centerZ) - half;
        float bottom = (float) (Math.min(z2, maxZ) - centerZ) + half;
        float[] q = new float[16];
        int n = 0;
        if (x1 >= minX) {
            n = borderQuad(q, n, (float) (x1 - centerX) - half, top, (float) (x1 - centerX) + half, bottom);
        }
        if (x2 <= maxX) {
            n = borderQuad(q, n, (float) (x2 - centerX) - half, top, (float) (x2 - centerX) + half, bottom);
        }
        if (z1 >= minZ) {
            n = borderQuad(q, n, left, (float) (z1 - centerZ) - half, right, (float) (z1 - centerZ) + half);
        }
        if (z2 <= maxZ) {
            n = borderQuad(q, n, left, (float) (z2 - centerZ) - half, right, (float) (z2 - centerZ) + half);
        }
        int count = n;
        pass.setRenderType(VoxelMapRenderTypes.TEXT_BACKGROUND_GEQUAL_DEPTH);
        pass.submitGeometry(matrixStack, (pose, buffer) -> {
            for (int i = 0; i < count; i += 4) {
                buffer.vertex(pose.pose(), q[i], q[i + 3], depth).color(255, 0, 0, 255).endVertex();
                buffer.vertex(pose.pose(), q[i + 2], q[i + 3], depth).color(255, 0, 0, 255).endVertex();
                buffer.vertex(pose.pose(), q[i + 2], q[i + 1], depth).color(255, 0, 0, 255).endVertex();
                buffer.vertex(pose.pose(), q[i], q[i + 1], depth).color(255, 0, 0, 255).endVertex();
            }
        });
        pass.nextDraw();
    }

    private static int borderQuad(float[] q, int n, float x1, float z1, float x2, float z2) {
        q[n] = x1;
        q[n + 1] = z1;
        q[n + 2] = x2;
        q[n + 3] = z2;
        return n + 4;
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
        RadarSettingsManager radarOptions = VoxelConstants.getVoxelMapInstance().getRadarOptions();
        Radar radar = VoxelConstants.getVoxelMapInstance().getFullRadar();
        if (!options.showLivePlayers || radar == null || radarDrawn && VoxelConstants.getVoxelMapInstance().getRadar() != null && radarOptions.radarAllowed && radarOptions.radarPlayersAllowed) {
            return;
        }
        long now = System.currentTimeMillis();
        float cos = MathHelper.cos(rotation * ((float) Math.PI / 180.0F));
        float sin = MathHelper.sin(rotation * ((float) Math.PI / 180.0F));
        for (LivePlayers.Entry player : LivePlayers.current(now)) {
            float dx = (float) (player.x(now) + 0.5 - centerX) * blockScale;
            float dz = (float) (player.z(now) + 0.5 - centerZ) * blockScale;
            float px = dx * cos - dz * sin;
            float py = dx * sin + dz * cos;
            if (square ? Math.abs(px) > limit || Math.abs(py) > limit : px * px + py * py >= limit * limit) {
                continue;
            }
            Contact contact = radar.liveContact(LivePlayers.entity(player, now));
            if (contact.icon != null) {
                float width = contact.icon.getIconWidth() / 8.0F;
                float height = contact.icon.getIconHeight() / 8.0F;
                pass.setRenderType(VoxelMapRenderTypes.GUI_TEXTURED_GEQUAL_DEPTH.apply(EntityMapImageManager.resourceTextureAtlasMarker));
                pass.submitQuad(matrixStack, contact.icon, x + px - width / 2.0F, y + py - height / 2.0F, depth, width, height, 0xFFFFFFFF);
                pass.nextDraw();
            }
            if (contact.name != null && radarOptions.showPlayerNames) {
                float scaleFactor = radarOptions.fontScale / 4.0F;
                matrixStack.pushMatrix();
                matrixStack.scale(scaleFactor, scaleFactor, 1.0F);
                pass.submitCenteredText(matrixStack, contact.name, (x + px) / scaleFactor, (y + py + 3) / scaleFactor, depth, 0xFFFFFFFF, radarOptions.outlines);
                matrixStack.popMatrix();
                pass.nextDraw();
            }
        }
    }
}
