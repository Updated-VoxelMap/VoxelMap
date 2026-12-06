package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.map3d.ObliqueMapView;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;
import com.mamiyaotaru.voxelmap.util.GameVariableAccessShim;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector2d;

public final class PathTrail {
    private static final int MAX_POINTS = 4000;
    private static final double MIN_STEP = 3.0;
    private static final double MAX_JUMP = 96.0;
    private static final float DASH = 3.0F;
    private static final float GAP = 2.0F;
    private static final Deque<float[]> points = new ArrayDeque<>();
    private static ClientLevel level;

    private PathTrail() {
    }

    public static void record(ClientLevel currentLevel, double x, double y, double z) {
        if (currentLevel != level) {
            level = currentLevel;
            points.clear();
        }
        float[] last = points.peekLast();
        float along = 0.0F;
        if (last != null) {
            double dx = x - last[0];
            double dz = z - last[1];
            if (dx * dx + dz * dz < MIN_STEP * MIN_STEP) {
                return;
            }
            along = last[3] + (float) Math.sqrt(dx * dx + dz * dz);
        }
        points.addLast(new float[] { (float) x, (float) z, (float) y, along });
        while (points.size() > MAX_POINTS) {
            points.removeFirst();
        }
    }

    public static void clear() {
        points.clear();
        level = null;
    }

    static void draw(GuiGraphicsExtractor graphics, float width, ObliqueMapView oblique) {
        float[] tail = points.peekLast();
        if (tail == null) {
            return;
        }
        float playerX = (float) GameVariableAccessShim.xCoordDouble();
        float playerZ = (float) GameVariableAccessShim.zCoordDouble();
        Deque<float[]> path = new ArrayDeque<>(points);
        path.addLast(new float[] { playerX, playerZ, (float) GameVariableAccessShim.yCoordDouble(), tail[3] + (float) Math.hypot(playerX - tail[0], playerZ - tail[1]) });
        double scale = oblique == null ? 1.0 : oblique.guiPerBlock();
        Vector2d previous = null;
        float[] last = null;
        double along = 0.0;
        int index = 0;
        int count = path.size();
        for (float[] point : path) {
            Vector2d current = oblique == null ? new Vector2d(point[0], point[1]) : oblique.worldToScreen(point[0], point[2], point[1]);
            double dx = last == null ? 0.0 : point[0] - last[0];
            double dz = last == null ? 0.0 : point[1] - last[1];
            if (last != null && dx * dx + dz * dz < MAX_JUMP * MAX_JUMP) {
                int alpha = 0x40 + (int) (0xA0 * (index / (float) count));
                along = dashed(graphics, previous, current, along, width, alpha << 24 | 0x30C0FF);
            } else {
                along = point[3] * scale;
            }
            previous = current;
            last = point;
            index++;
        }
    }

    private static double dashed(GuiGraphicsExtractor graphics, Vector2d from, Vector2d to, double along, float width, int color) {
        double length = from.distance(to);
        double dash = width * DASH;
        double period = width * (DASH + GAP);
        double end = along + length;
        for (double start = Math.floor(along / period) * period; start < end; start += period) {
            double t0 = (Math.max(start, along) - along) / length;
            double t1 = (Math.min(start + dash, end) - along) / length;
            if (t1 > t0) {
                VoxelMapGuiGraphics.line(graphics, (float) (from.x + (to.x - from.x) * t0), (float) (from.y + (to.y - from.y) * t0), (float) (from.x + (to.x - from.x) * t1), (float) (from.y + (to.y - from.y) * t1), width, color);
            }
        }
        return end;
    }
}
