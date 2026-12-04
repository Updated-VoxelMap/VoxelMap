package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.gui.WorldLoadMigrationHook;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOpenFlows.class)
public class MixinWorldOpenFlows {
    @Inject(method = "loadLevel(Lnet/minecraft/client/gui/screens/Screen;Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void voxelmap$onOpenWorld(Screen lastScreen, String levelId, CallbackInfo ci) {
        if (WorldLoadMigrationHook.interceptWorldLoad((WorldOpenFlows) (Object) this, levelId, lastScreen)) {
            ci.cancel();
        }
    }
}
