package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlCommandEncoder.class)
public class MixinGlCommandEncoder {
    @Inject(method = "applyPipelineState", at = @At("TAIL"))
    private void voxelmap$alwaysPassDepth(RenderPipeline pipeline, CallbackInfo ci) {
        if (pipeline.getDepthTestFunction() == DepthTestFunction.NO_DEPTH_TEST && pipeline.isWriteDepth() && pipeline.getLocation().getNamespace().equals(VoxelConstants.MOD_ID)) {
            GlStateManager._enableDepthTest();
            GlStateManager._depthFunc(GL11.GL_ALWAYS);
        }
    }
}
