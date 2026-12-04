package com.mamiyaotaru.voxelmap.mixins;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import java.util.Collection;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class MixinInGameHud {
    @Unique
    private int voxelmap$scoreboardEntriesHeight;

    @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V", at = @At("HEAD"))
    private void voxelmap$prepareScoreboard(GuiGraphics graphics, Objective objective, CallbackInfo ci) {
        Collection<Score> scores = objective.getScoreboard().getPlayerScores(objective);
        int visible = (int) scores.stream().filter(score -> score.getOwner() != null && !score.getOwner().startsWith("#")).count();
        int entries = visible > 15 ? Math.max(0, visible - (scores.size() - 15)) : visible;
        voxelmap$scoreboardEntriesHeight = entries * 9;
    }

    @ModifyVariable(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V", at = @At("STORE"), index = 12, require = 0)
    private int voxelmap$moveScoreboard(int bottomX) {
        return VoxelConstants.moveScoreboard(bottomX, voxelmap$scoreboardEntriesHeight);
    }
}
