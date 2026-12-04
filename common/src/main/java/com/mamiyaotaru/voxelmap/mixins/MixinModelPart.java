package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.entityrender.ModelPartAccess;
import it.unimi.dsi.fastutil.objects.ObjectList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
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
    private ObjectList<ModelPart> children;

    @Unique
    private float[] voxelmap$initialPosition;

    @Inject(method = "setPos", at = @At("HEAD"))
    private void voxelmap$storeInitialPosition(float x, float y, float z, CallbackInfo ci) {
        if (this.voxelmap$initialPosition == null) {
            this.voxelmap$initialPosition = new float[]{x, y, z};
        }
    }

    @Override
    public List<ModelPart> voxelmap$children() {
        return this.children;
    }

    @Override
    public float[] voxelmap$initialPosition() {
        return this.voxelmap$initialPosition;
    }
}
