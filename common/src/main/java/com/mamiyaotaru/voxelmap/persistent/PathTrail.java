package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.map3d.ObliqueMapView;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector2d;

public final class PathTrail {
    private static final int MAX_POINTS = 4000;
    private static final double MIN_STEP = 3.0;
    private static final double MAX_JUMP = 96.0;
    private static final Deque<float[]> points = new ArrayDeque<>();
    private static ClientLevel level;

    private PathTrail() {
    }

    public static void record(ClientLevel currentLevel, double x, double z) {
        if (currentLevel != level) {
            level = currentLevel;
            points.clear();
        }
        float[] last = points.peekLast();
        if (last != null) {
            double dx = x - last[0];
            double dz = z - last[1];
            if (dx * dx + dz * dz < MIN_STEP * MIN_STEP) {
                return;
            }
        }
        points.addLast(new float[] { (float) x, (float) z });
        while (points.size() > MAX_POINTS) {
            points.removeFirst();
        }
    }

    public static void clear() {
        points.clear();
        level = null;
    }

    static void draw(GuiGraphicsExtractor graphics, float width, ObliqueMapView oblique) {
        Vector2d previous = null;
        float[] last = null;
        int index = 0;
        int count = points.size();
        for (float[] point : points) {
            Vector2d current = oblique == null ? new Vector2d(point[0], point[1]) : oblique.worldToScreen(point[0], oblique.groundY(point[0], point[1]) + 0.1, point[1]);
            if (last != null) {
                double dx = point[0] - last[0];
                double dz = point[1] - last[1];
                if (dx * dx + dz * dz < MAX_JUMP * MAX_JUMP) {
                    int alpha = 0x40 + (int) (0xA0 * (index / (float) count));
                    VoxelMapGuiGraphics.line(graphics, (float) previous.x, (float) previous.y, (float) current.x, (float) current.y, width, alpha << 24 | 0x30C0FF);
                }
            }
            previous = current;
            last = point;
            index++;
        }
    }
}
