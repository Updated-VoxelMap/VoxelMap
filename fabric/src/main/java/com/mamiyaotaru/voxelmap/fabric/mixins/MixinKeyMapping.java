package com.mamiyaotaru.voxelmap.fabric.mixins;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public abstract class MixinKeyMapping {
    @Shadow
    @Final
    private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow
    private InputConstants.Key key;
    @Shadow
    private int clickCount;

    @Shadow
    public abstract void setDown(boolean down);

    @Inject(method = "click", at = @At("TAIL"))
    private static void voxelmap$clickSharedKey(InputConstants.Key key, CallbackInfo ci) {
        MapSettingsManager options = MapSettingsManager.instance;
        if (options == null) {
            return;
        }
        for (KeyMapping mapping : options.keyBindings) {
            MixinKeyMapping shared = (MixinKeyMapping) (Object) mapping;
            if (mapping != null && key.equals(shared.key) && MAP.get(key) != mapping) {
                shared.clickCount++;
            }
        }
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void voxelmap$setSharedKey(InputConstants.Key key, boolean down, CallbackInfo ci) {
        MapSettingsManager options = MapSettingsManager.instance;
        if (options == null) {
            return;
        }
        for (KeyMapping mapping : options.keyBindings) {
            MixinKeyMapping shared = (MixinKeyMapping) (Object) mapping;
            if (mapping != null && key.equals(shared.key) && MAP.get(key) != mapping) {
                shared.setDown(down);
            }
        }
    }
}
