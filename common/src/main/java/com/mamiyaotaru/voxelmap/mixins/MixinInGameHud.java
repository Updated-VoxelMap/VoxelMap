package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class MixinInGameHud {
    @Unique
    private GuiGraphics voxelmap$scoreboardGraphics;
    @Unique
    private int voxelmap$scoreboardOffset;

    @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V", at = @At("HEAD"))
    private void voxelmap$prepareScoreboard(GuiGraphics graphics, Objective objective, CallbackInfo ci) {
        int entries = (int) Math.min(15L, objective.getScoreboard().listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).count());
        int entriesHeight = entries * 9;
        int bottomX = graphics.guiHeight() / 2 + entriesHeight / 3;
        voxelmap$scoreboardGraphics = graphics;
        voxelmap$scoreboardOffset = VoxelConstants.moveScoreboard(bottomX, entriesHeight) - bottomX;
    }

    @ModifyArg(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawManaged(Ljava/lang/Runnable;)V"))
    private Runnable injected(Runnable draw) {
        GuiGraphics graphics = voxelmap$scoreboardGraphics;
        int offset = voxelmap$scoreboardOffset;
        voxelmap$scoreboardGraphics = null;
        if (graphics == null || offset == 0) {
            return draw;
        }
        return () -> {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, offset, 0.0F);
            draw.run();
            graphics.pose().popPose();
        };
    }
}
