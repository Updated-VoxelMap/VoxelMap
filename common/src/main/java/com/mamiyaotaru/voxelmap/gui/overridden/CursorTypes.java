package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public enum CursorTypes {
    ARROW(GLFW.GLFW_ARROW_CURSOR),
    CROSSHAIR(GLFW.GLFW_CROSSHAIR_CURSOR),
    POINTING_HAND(GLFW.GLFW_HAND_CURSOR);

    private static CursorTypes requested;
    private static CursorTypes applied;

    private final int shape;
    private long handle;

    CursorTypes(int shape) {
        this.shape = shape;
    }

    public static void request(CursorTypes cursor) {
        requested = cursor;
    }

    public static void beginFrame() {
        requested = null;
    }

    public static void endFrame() {
        RenderSystem.assertThread(RenderSystem::isOnRenderThread);
        CursorTypes cursor = requested;
        if (cursor == applied || (cursor == null && applied == null)) {
            return;
        }
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (cursor == null || cursor == ARROW) {
            GLFW.glfwSetCursor(window, 0L);
        } else {
            if (cursor.handle == 0L) {
                cursor.handle = GLFW.glfwCreateStandardCursor(cursor.shape);
            }
            GLFW.glfwSetCursor(window, cursor.handle);
        }
        applied = cursor == ARROW ? null : cursor;
    }
}
