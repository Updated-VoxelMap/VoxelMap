package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.entityrender.ModelPartAccess;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
public class MixinModelPart implements ModelPartAccess {
    @Shadow
    @Final
    private Map<String, ModelPart> children;

    @Unique
    private PartPose voxelmap$initialPose;

    @Inject(method = "loadPose", at = @At("HEAD"))
    private void voxelmap$storeInitialPose(PartPose pose, CallbackInfo ci) {
        if (this.voxelmap$initialPose == null) {
            this.voxelmap$initialPose = pose;
        }
    }

    @Override
    public Map<String, ModelPart> voxelmap$children() {
        return this.children;
    }

    @Override
    public PartPose voxelmap$initialPose() {
        return this.voxelmap$initialPose;
    }
}
