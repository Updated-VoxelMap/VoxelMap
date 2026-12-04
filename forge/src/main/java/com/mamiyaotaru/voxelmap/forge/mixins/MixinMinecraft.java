package com.mamiyaotaru.voxelmap.forge.mixins;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinMinecraft {
    @Inject(method = "destroy", at = @At("HEAD"))
    private void voxelmap$onDestroy(CallbackInfo ci) {
        try {
            VoxelConstants.getVoxelMapInstance().onClientStopping();
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().error("Saving VoxelMap on shutdown failed", e);
        }
    }
}
