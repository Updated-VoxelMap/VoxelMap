package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.persistent.VoxelMapDataConfig;
import com.mamiyaotaru.voxelmap.persistent.VoxelMapMigration;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

public final class WorldLoadMigrationHook {
    private static boolean bypass;

    private WorldLoadMigrationHook() {}

    public static boolean interceptWorldLoad(String levelId, GuiScreen lastScreen, Runnable resume) {
        if (bypass) {
            return false;
        }

        Minecraft minecraft = VoxelConstants.getMinecraft();
        Runnable onCancel = () -> minecraft.displayGuiScreen(lastScreen);
        File saveFolder;
        try {
            saveFolder = new File(new File(minecraft.gameDir, "saves"), levelId);
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().error("Could not resolve save folder for " + levelId + ", skipping migration check", e);
            return false;
        }

        String saveId = saveFolder.getName();
        VoxelMapDataConfig config = VoxelMapDataConfig.getInstance();

        if (config.getWorldDecision(saveId) != null) {
            return false;
        }

        if (VoxelMapMigration.worldRelativeDataExists(saveFolder)) {
            config.setWorldDecision(saveId, VoxelMapDataConfig.Decision.MIGRATED);
            return false;
        }

        VoxelMapMigration job = VoxelMapMigration.forSingleplayer(saveFolder, saveId);
        if (!job.hasData()) {
            config.setWorldDecision(saveId, VoxelMapDataConfig.Decision.MIGRATED);
            return false;
        }

        GuiScreen parent = minecraft.currentScreen;
        ITextComponent title = new TextComponentTranslation("voxelmap.migration.singleplayer.title");
        ITextComponent description = new TextComponentTranslation("voxelmap.migration.singleplayer.description", saveId);
        VoxelMapMigrationFlow.start(parent, title, description, job, false, new VoxelMapMigrationFlow.Handler() {
            @Override
            public void onKeepLegacy() {
            }

            @Override
            public void onMigrated() {
                config.setWorldDecision(saveId, VoxelMapDataConfig.Decision.MIGRATED);
            }

            @Override
            public void resolved() {
                resumeWorldLoad(resume);
            }
        }, onCancel);

        return true;
    }

    private static void resumeWorldLoad(Runnable resume) {
        bypass = true;
        try {
            resume.run();
        } finally {
            bypass = false;
        }
    }
}
