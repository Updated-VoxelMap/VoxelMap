package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.util.BlockTintSource;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockColors.class)
public class MixinBlockColors {
    @Inject(method = "register", at = @At("HEAD"))
    private void voxelmap$onRegister(BlockColor blockColor, Block[] blocks, CallbackInfo ci) {
        BlockTintSource.register(blockColor, blocks);
    }
}
