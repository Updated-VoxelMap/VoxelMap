package com.mamiyaotaru.voxelmap.gui.overridden;

public enum CursorTypes {
    ARROW,
    CROSSHAIR,
    POINTING_HAND;

    private static CursorTypes requested;

    public static void request(CursorTypes cursor) {
        requested = cursor;
    }

    public static void beginFrame() {
        requested = null;
    }

    public static void endFrame() {
    }
}
