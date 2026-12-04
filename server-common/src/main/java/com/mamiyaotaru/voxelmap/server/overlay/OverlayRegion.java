package com.mamiyaotaru.voxelmap.server.overlay;

import java.util.List;
import java.util.Objects;

public record OverlayRegion(String id, String categoryId, String label, String tooltip, int fillArgb, int strokeArgb, Shape shape, YRange yRange) {
    public static final int MIN_POLYGON_POINTS = 3;
    public static final int MAX_POLYGON_POINTS = 4096;

    public OverlayRegion {
        OverlayChecks.requireId(id, "region id");
        OverlayChecks.requireCategoryRef(categoryId);
        OverlayChecks.requireText(label, "label");
        OverlayChecks.requireText(tooltip, "tooltip");
        Objects.requireNonNull(shape, "shape");
    }

    public sealed interface Shape permits Rectangle, Polygon, Circle {
    }

    public record Rectangle(int x1, int z1, int x2, int z2) implements Shape {
    }

    public record Polygon(List<Point> points) implements Shape {
        public Polygon {
            points = List.copyOf(points);
            if (points.size() < MIN_POLYGON_POINTS || points.size() > MAX_POLYGON_POINTS) {
                throw new IllegalArgumentException("Polygon must have " + MIN_POLYGON_POINTS + ".." + MAX_POLYGON_POINTS + " points");
            }
        }
    }

    public record Point(int x, int z) {
    }

    public record Circle(int centerX, int centerZ, int radius) implements Shape {
        public Circle {
            if (radius < 0 || radius > 30_000_000) {
                throw new IllegalArgumentException("Circle radius must be between 0 and 30000000");
            }
        }
    }

    public record YRange(int minY, int maxY) {
        public YRange {
            if (minY > maxY) {
                throw new IllegalArgumentException("minY must not be greater than maxY");
            }
        }
    }
}
