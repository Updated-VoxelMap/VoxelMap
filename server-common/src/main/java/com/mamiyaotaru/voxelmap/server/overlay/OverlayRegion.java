package com.mamiyaotaru.voxelmap.server.overlay;

import com.google.common.collect.ImmutableList;
import com.github.bsideup.jabel.Desugar;
import java.util.List;
import java.util.Objects;

@Desugar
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

    public interface Shape {
    }

    @Desugar
    public record Rectangle(int x1, int z1, int x2, int z2) implements Shape {
    }

    @Desugar
    public record Polygon(List<Point> points) implements Shape {
        public Polygon {
            points = ImmutableList.copyOf(points);
            if (points.size() < MIN_POLYGON_POINTS || points.size() > MAX_POLYGON_POINTS) {
                throw new IllegalArgumentException("Polygon must have " + MIN_POLYGON_POINTS + ".." + MAX_POLYGON_POINTS + " points");
            }
        }
    }

    @Desugar
    public record Point(int x, int z) {
    }

    @Desugar
    public record Circle(int centerX, int centerZ, int radius) implements Shape {
        public Circle {
            if (radius < 0 || radius > 30_000_000) {
                throw new IllegalArgumentException("Circle radius must be between 0 and 30000000");
            }
        }
    }

    @Desugar
    public record YRange(int minY, int maxY) {
        public YRange {
            if (minY > maxY) {
                throw new IllegalArgumentException("minY must not be greater than maxY");
            }
        }
    }
}
