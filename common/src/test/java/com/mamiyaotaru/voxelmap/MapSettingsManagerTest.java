package com.mamiyaotaru.voxelmap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.lwjgl.input.Keyboard;

class MapSettingsManagerTest {
    @Test
    void keepsMouseBinding() {
        assertEquals(-100, MapSettingsManager.sanitizeKey(-100));
    }

    @Test
    void rejectsKeyboardBindingOutsideLwjglKeyRange() {
        assertEquals(Keyboard.KEY_NONE, MapSettingsManager.sanitizeKey(Keyboard.KEYBOARD_SIZE));
        assertEquals(Keyboard.KEY_NONE, MapSettingsManager.sanitizeKey(-101));
    }

    @Test
    void preservesValidKeyboardBinding() {
        assertEquals(Keyboard.KEY_Z, MapSettingsManager.sanitizeKey(Keyboard.KEY_Z));
    }
}
