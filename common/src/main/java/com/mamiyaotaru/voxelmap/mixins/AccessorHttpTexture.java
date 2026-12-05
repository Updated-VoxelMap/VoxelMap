package com.mamiyaotaru.voxelmap.mixins;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import net.minecraft.client.renderer.texture.HttpTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(HttpTexture.class)
public interface AccessorHttpTexture {
    @Accessor("file")
    File voxelmap$getFile();

    @Invoker("processLegacySkin")
    static NativeImage voxelmap$processLegacySkin(NativeImage image) {
        throw new AssertionError();
    }
}
