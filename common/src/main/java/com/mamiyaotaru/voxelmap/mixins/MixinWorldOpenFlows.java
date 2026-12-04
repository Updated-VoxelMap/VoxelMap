package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.gui.WorldLoadMigrationHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinWorldOpenFlows {
    @Inject(method = "loadLevel(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void voxelmap$onOpenWorld(String levelId, CallbackInfo ci) {
        if (WorldLoadMigrationHook.interceptWorldLoad((Minecraft) (Object) this, levelId, new SelectWorldScreen(new TitleScreen()))) {
            ci.cancel();
        }
    }
}
