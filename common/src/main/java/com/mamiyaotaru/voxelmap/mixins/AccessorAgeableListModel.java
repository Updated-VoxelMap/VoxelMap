package com.mamiyaotaru.voxelmap.mixins;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AgeableListModel.class)
public interface AccessorAgeableListModel {
    @Invoker("headParts")
    Iterable<ModelPart> voxelmap$headParts();

    @Invoker("bodyParts")
    Iterable<ModelPart> voxelmap$bodyParts();
}
