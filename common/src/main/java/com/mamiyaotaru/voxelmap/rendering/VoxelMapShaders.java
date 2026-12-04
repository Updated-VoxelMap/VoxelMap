package com.mamiyaotaru.voxelmap.rendering;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;

public final class VoxelMapShaders {
    private static final String PREFIX = "shaders/core/voxelmap_";
    private static ShaderInstance map3dShader;
    private static boolean map3dFailed;

    private VoxelMapShaders() {
    }

    public static ShaderInstance getMap3dShader() {
        if (map3dShader == null && !map3dFailed) {
            ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
            ResourceProvider provider = location -> resourceManager.getResource(location.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && location.getPath().startsWith(PREFIX)
                    ? ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, location.getPath())
                    : location);
            try {
                map3dShader = new ShaderInstance(provider, "voxelmap_map_3d", DefaultVertexFormat.NEW_ENTITY);
            } catch (IOException | RuntimeException e) {
                map3dFailed = true;
                VoxelConstants.getLogger().warn("Failed to load the 3D map shader, using the entity cutout shader", e);
            }
        }
        return map3dShader != null ? map3dShader : GameRenderer.getRendertypeEntityCutoutShader();
    }

    public static void reload() {
        if (map3dShader != null) {
            map3dShader.close();
            map3dShader = null;
        }
        map3dFailed = false;
    }
}
