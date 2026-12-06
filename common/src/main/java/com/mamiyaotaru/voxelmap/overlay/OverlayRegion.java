package com.mamiyaotaru.voxelmap.overlay;

import java.util.ArrayList;
import net.minecraft.util.math.MathHelper;
import java.util.List;

public final class OverlayRegion {
    public static final int MAX_POINTS = 4096;
    private static final int MAX_TRIANGULATED_POINTS = 512;
    private final String id;
    private final String categoryId;
    private final String label;
    private final String tooltip;
    private final int fillColor;
    private final int strokeColor;
    private final float[] xs;
    private final float[] zs;
    private final float[] triangles;
    private final float minX;
    private final float minZ;
    private final float maxX;
    private final float maxZ;
    private final float labelX;
    private final float labelZ;
    private boolean hasY;
    private int minY;
    private int maxY;

    public OverlayRegion(String id, String categoryId, String label, String tooltip, int fillColor, int strokeColor, float[] xs, float[] zs) {
        this.id = id;
        this.categoryId = categoryId;
        this.label = label;
        this.tooltip = tooltip;
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
        this.xs = xs;
        this.zs = zs;
        float minX = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            minX = Math.min(minX, xs[i]);
            minZ = Math.min(minZ, zs[i]);
            maxX = Math.max(maxX, xs[i]);
            maxZ = Math.max(maxZ, zs[i]);
        }
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxZ = maxZ;
        this.triangles = xs.length <= MAX_TRIANGULATED_POINTS ? triangulate(xs, zs) : new float[0];
        float[] center = labelPoint();
        this.labelX = center[0];
        this.labelZ = center[1];
    }

    public static OverlayRegion rectangle(String id, String categoryId, String label, String tooltip, int fill, int stroke, int x1, int z1, int x2, int z2) {
        float ax = Math.min(x1, x2);
        float az = Math.min(z1, z2);
        float bx = Math.max(x1, x2) + 1;
        float bz = Math.max(z1, z2) + 1;
        return new OverlayRegion(id, categoryId, label, tooltip, fill, stroke, new float[] { ax, bx, bx, ax }, new float[] { az, az, bz, bz });
    }

    public static OverlayRegion circle(String id, String categoryId, String label, String tooltip, int fill, int stroke, int centerX, int centerZ, int radius) {
        int segments = MathHelper.clamp(radius / 2, 16, 128);
        radius = Math.max(radius, 1);
        float[] xs = new float[segments];
        float[] zs = new float[segments];
        for (int i = 0; i < segments; i++) {
            double angle = Math.PI * 2.0 * i / segments;
            xs[i] = (float) (centerX + 0.5 + Math.cos(angle) * radius);
            zs[i] = (float) (centerZ + 0.5 + Math.sin(angle) * radius);
        }
        return new OverlayRegion(id, categoryId, label, tooltip, fill, stroke, xs, zs);
    }

    public String id() {
        return id;
    }

    public String categoryId() {
        return categoryId;
    }

    public String label() {
        return label;
    }

    public String tooltip() {
        return tooltip;
    }

    public int fillColor() {
        return fillColor;
    }

    public int strokeColor() {
        return strokeColor;
    }

    OverlayRegion yRange(int minY, int maxY) {
        this.hasY = true;
        this.minY = Math.min(minY, maxY);
        this.maxY = Math.max(minY, maxY);
        return this;
    }

    public boolean hasY() {
        return hasY;
    }

    public int minY() {
        return minY;
    }

    public int maxY() {
        return maxY;
    }

    public float[] xs() {
        return xs;
    }

    public float[] zs() {
        return zs;
    }

    public float[] triangles() {
        return triangles;
    }

    public float minX() {
        return minX;
    }

    public float minZ() {
        return minZ;
    }

    public float maxX() {
        return maxX;
    }

    public float maxZ() {
        return maxZ;
    }

    public float labelX() {
        return labelX;
    }

    public float labelZ() {
        return labelZ;
    }

    public boolean intersects(float x0, float z0, float x1, float z1) {
        return maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
    }

    public boolean contains(double x, double z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ) {
            return false;
        }
        boolean inside = false;
        for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
            if ((zs[i] > z) != (zs[j] > z) && x < (xs[j] - xs[i]) * (z - zs[i]) / (zs[j] - zs[i]) + xs[i]) {
                inside = !inside;
            }
        }
        return inside;
    }

    private float[] labelPoint() {
        double area = 0.0;
        double cx = 0.0;
        double cz = 0.0;
        for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
            double cross = (double) xs[j] * zs[i] - (double) xs[i] * zs[j];
            area += cross;
            cx += (xs[j] + xs[i]) * cross;
            cz += (zs[j] + zs[i]) * cross;
        }
        if (Math.abs(area) < 1.0E-6) {
            return new float[] { (minX + maxX) / 2.0F, (minZ + maxZ) / 2.0F };
        }
        float x = (float) (cx / (3.0 * area));
        float z = (float) (cz / (3.0 * area));
        if (!contains(x, z)) {
            return new float[] { (minX + maxX) / 2.0F, (minZ + maxZ) / 2.0F };
        }
        return new float[] { x, z };
    }

    static float[] triangulate(float[] xs, float[] zs) {
        int n = xs.length;
        List<Integer> indices = new ArrayList<>(n);
        double area = 0.0;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            area += (double) xs[j] * zs[i] - (double) xs[i] * zs[j];
        }
        for (int i = 0; i < n; i++) {
            indices.add(area > 0 ? i : n - 1 - i);
        }

        float[] out = new float[Math.max(0, (n - 2) * 6)];
        int count = 0;
        int guard = n * n;
        while (indices.size() > 3 && guard-- > 0) {
            boolean clipped = false;
            int size = indices.size();
            for (int i = 0; i < size; i++) {
                int a = indices.get((i + size - 1) % size);
                int b = indices.get(i);
                int c = indices.get((i + 1) % size);
                if (cross(xs, zs, a, b, c) <= 0) {
                    continue;
                }
                boolean ear = true;
                for (int k = 0; k < size; k++) {
                    int p = indices.get(k);
                    if (p == a || p == b || p == c) {
                        continue;
                    }
                    if (inTriangle(xs[p], zs[p], xs[a], zs[a], xs[b], zs[b], xs[c], zs[c])) {
                        ear = false;
                        break;
                    }
                }
                if (ear) {
                    count = put(out, count, xs, zs, a, b, c);
                    indices.remove(i);
                    clipped = true;
                    break;
                }
            }
            if (!clipped) {
                break;
            }
        }
        if (indices.size() == 3) {
            count = put(out, count, xs, zs, indices.get(0), indices.get(1), indices.get(2));
        } else if (indices.size() > 3) {
            for (int i = 1; i < indices.size() - 1; i++) {
                count = put(out, count, xs, zs, indices.get(0), indices.get(i), indices.get(i + 1));
            }
        }
        float[] result = new float[count];
        System.arraycopy(out, 0, result, 0, Math.min(count, out.length));
        return result;
    }

    private static int put(float[] out, int count, float[] xs, float[] zs, int a, int b, int c) {
        if (count + 6 > out.length) {
            return count;
        }
        out[count++] = xs[a];
        out[count++] = zs[a];
        out[count++] = xs[b];
        out[count++] = zs[b];
        out[count++] = xs[c];
        out[count++] = zs[c];
        return count;
    }

    private static double cross(float[] xs, float[] zs, int a, int b, int c) {
        return (double) (xs[b] - xs[a]) * (zs[c] - zs[a]) - (double) (zs[b] - zs[a]) * (xs[c] - xs[a]);
    }

    private static boolean inTriangle(float px, float pz, float ax, float az, float bx, float bz, float cx, float cz) {
        double d1 = (px - bx) * (az - bz) - (ax - bx) * (pz - bz);
        double d2 = (px - cx) * (bz - cz) - (bx - cx) * (pz - cz);
        double d3 = (px - ax) * (cz - az) - (cx - ax) * (pz - az);
        boolean hasNeg = d1 < 0 || d2 < 0 || d3 < 0;
        boolean hasPos = d1 > 0 || d2 > 0 || d3 > 0;
        return !(hasNeg && hasPos);
    }
}
