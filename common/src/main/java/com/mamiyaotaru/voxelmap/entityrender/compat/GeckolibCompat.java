package com.mamiyaotaru.voxelmap.entityrender.compat;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

/**
 * Entry point for GeckoLib support. GeckoLib is a compile-only dependency, so this class must not
 * reference any GeckoLib type directly - everything that does lives in {@link GeckolibMeshSupport},
 * which is only ever loaded once {@link #isAvailable()} has confirmed GeckoLib is on the classpath.
 */
public final class GeckolibCompat {
    private static final String[] GEO_RENDERER_CLASSES = {"software.bernie.geckolib3.renderers.geo.IGeoRenderer", "software.bernie.geckolib3.renderer.geo.IGeoRenderer"};

    static final Class<?> GEO_RENDERER = findClass(GEO_RENDERER_CLASSES);
    private static final boolean AVAILABLE = GEO_RENDERER != null;

    private GeckolibCompat() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    /** True if this renderer draws through GeckoLib rather than through vanilla model parts. */
    @SuppressWarnings("rawtypes")
    public static boolean isGeoRenderer(EntityRenderer renderer) {
        return AVAILABLE && GeckolibMeshSupport.isGeoRenderer(renderer);
    }

    /**
     * Writes the entity's head geometry (or the whole model, if it has no recognisable head bone)
     * into the given buffer. Returns false if nothing was drawn.
     */
    @SuppressWarnings("rawtypes")
    public static boolean buildEntityMeshes(PoseStack matrix, VertexConsumer buffer, Entity entity, EntityRenderer renderer) {
        if (!isGeoRenderer(renderer)) {
            return false;
        }
        try {
            return GeckolibMeshSupport.buildEntityMeshes(matrix, buffer, entity, renderer);
        } catch (Exception | LinkageError e) {
            VoxelConstants.getLogger().warn("Failed to build GeckoLib mesh for radar icon", e);
            return false;
        }
    }

    private static Class<?> findClass(String[] classNames) {
        for (String className : classNames) {
            try {
                return Class.forName(className, false, GeckolibCompat.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError ignored) {
            }
        }
        return null;
    }
}
