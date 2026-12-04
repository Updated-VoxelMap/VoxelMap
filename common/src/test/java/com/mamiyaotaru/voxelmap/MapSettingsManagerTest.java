package com.mamiyaotaru.voxelmap;

import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class MapSettingsManagerTest {
    @Test
    void migratesLegacyNegativeKeyboardBindingToUnknown() {
        InputConstants.Key legacyUnbound = InputConstants.Type.KEYSYM.getOrCreate(-1);

        assertSame(InputConstants.UNKNOWN, MapSettingsManager.sanitizeKey(legacyUnbound));
    }

    @Test
    void rejectsKeyboardBindingOutsideGlfwKeyRange() {
        InputConstants.Key outOfRange = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LAST + 1);

        assertSame(InputConstants.UNKNOWN, MapSettingsManager.sanitizeKey(outOfRange));
    }

    @Test
    void preservesValidKeyboardBinding() {
        InputConstants.Key z = InputConstants.getKey("key.keyboard.z");

        assertSame(z, MapSettingsManager.sanitizeKey(z));
    }
}
