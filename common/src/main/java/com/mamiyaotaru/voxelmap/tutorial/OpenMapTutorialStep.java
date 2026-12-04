package com.mamiyaotaru.voxelmap.tutorial;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.toasts.TutorialToast;
import net.minecraft.client.tutorial.Tutorial;
import net.minecraft.client.tutorial.ITutorialStep;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.ITextComponent;

public final class OpenMapTutorialStep implements ITutorialStep {
    private static final int DISPLAY_DELAY_TICKS = 5 * 20;
    // private static final int DISPLAY_TIME_MILLISECONDS = 60 * 1000;

    private final Tutorial tutorial;
    private TutorialToast toast;
    private int ticks;

    public OpenMapTutorialStep(Tutorial tutorial) {
        this.tutorial = tutorial;
        ModTutorialSignals.reset();
    }

    @Override
    public void update() {
        Minecraft minecraft = tutorial.getMinecraft();
        if (minecraft.player == null || minecraft.world == null) {
            return;
        }

        ticks++;
        if (ticks == DISPLAY_DELAY_TICKS) {
            showToast(minecraft);
        }

        if (ModTutorialSignals.consumeMenuOpened()) {
            complete();
        }
    }

    private void showToast(Minecraft minecraft) {
        MapSettingsManager options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        ITextComponent keyName = new TextComponentString(options.keyBindMenu.getDisplayName()).setStyle(new Style().setColor(TextFormatting.YELLOW));
        toast = new TutorialToast(
                TutorialToast.Icons.RECIPE_BOOK,
                new TextComponentTranslation("tutorial.voxelmap.open_menu.title"),
                new TextComponentTranslation("tutorial.voxelmap.open_menu.description", keyName),
                false);
        minecraft.getToastGui().add(toast);
    }

    private void complete() {
        VoxelConstants.getVoxelMapInstance().getMapOptions().completeWelcomeTutorial();
        tutorial.setStep(TutorialSteps.NONE);
    }

    @Override
    public void onStop() {
        ModTutorialSignals.reset();
        if (toast != null) {
            toast.hide();
            toast = null;
        }
    }
}
