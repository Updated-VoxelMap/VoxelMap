package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class APIMixinNetHandlerPlayClient {
    @Inject(method = "commandSigned", at = @At("HEAD"), cancellable = true)
    public void onSendCommand(String string, Component preview, CallbackInfo cir) {
        if (voxelmap$parseCommand(string)) {
            cir.cancel();
        }
    }

    @Inject(method = "commandUnsigned", at = @At("HEAD"), cancellable = true)
    public void onUnsignedCommand(String string, CallbackInfoReturnable<Boolean> ci) {
        if (voxelmap$parseCommand(string)) {
            ci.setReturnValue(true);
        }
    }


    @Unique
    private boolean voxelmap$parseCommand(String command) {
        VoxelConstants.getLogger().info("Command: " + command);
        return !VoxelConstants.onSendChatMessage(command);
    }
}
