package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class ForgeReflection {
    private ForgeReflection() {
    }

    static Field field(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        VoxelConstants.getLogger().error("Could not find field " + String.join("/", names) + " in " + owner.getName());
        return null;
    }

    static Method method(Class<?> owner, String[] names, Class<?>... parameterTypes) {
        for (String name : names) {
            try {
                Method method = owner.getDeclaredMethod(name, parameterTypes);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            }
        }
        VoxelConstants.getLogger().error("Could not find method " + String.join("/", names) + " in " + owner.getName());
        return null;
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Field field, Object instance) {
        try {
            return field == null ? null : (T) field.get(instance);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    static boolean set(Field field, Object instance, Object value) {
        try {
            if (field != null) {
                field.set(instance, value);
                return true;
            }
        } catch (IllegalAccessException ignored) {
        }
        return false;
    }
}
