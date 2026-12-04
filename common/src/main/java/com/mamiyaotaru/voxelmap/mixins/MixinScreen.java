package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.gui.overridden.CursorTypes;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void voxelmap$beginCursorFrame(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        CursorTypes.beginFrame();
        if ((Object) this instanceof GuiScreenMinimap screen) {
            screen.renderScreenBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void voxelmap$applyCursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        CursorTypes.endFrame();
    }
}
