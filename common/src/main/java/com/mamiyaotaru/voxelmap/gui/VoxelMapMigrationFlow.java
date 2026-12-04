package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.persistent.VoxelMapMigration;
import net.minecraft.client.Minecraft;
import com.mamiyaotaru.voxelmap.gui.overridden.ConfirmScreen;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatComponentTranslation;
import org.jetbrains.annotations.Nullable;

public final class VoxelMapMigrationFlow {

    public interface Handler {
        void onKeepLegacy();

        void onMigrated();

        void resolved();
    }

    private VoxelMapMigrationFlow() {}

    public static void start(GuiScreen parent, IChatComponent title, IChatComponent description, VoxelMapMigration job, boolean showKeepLegacy, Handler handler) {
        start(parent, title, description, job, showKeepLegacy, handler, null);
    }

    public static void start(GuiScreen parent, IChatComponent title, IChatComponent description, VoxelMapMigration job, boolean showKeepLegacy, Handler handler, @Nullable Runnable onCancel) {
        GuiDataMigration dialog = new GuiDataMigration(parent, title, description, showKeepLegacy, choice -> onChoice(title, job, handler, choice), onCancel);
        VoxelConstants.getMinecraft().displayGuiScreen(dialog);
    }

    private static void onChoice(IChatComponent title, VoxelMapMigration job, Handler handler, GuiDataMigration.Choice choice) {
        switch (choice) {
            case KEEP_LEGACY -> {
                handler.onKeepLegacy();
                handler.resolved();
            }
            case DELETE -> {
                job.deleteLegacy();
                handler.onMigrated();
                handler.resolved();
            }
            case COPY -> startCopy(title, job, handler);
        }
    }

    private static void startCopy(IChatComponent title, VoxelMapMigration job, Handler handler) {
        Minecraft minecraft = VoxelConstants.getMinecraft();
        VoxelMapMigration.Progress progress = new VoxelMapMigration.Progress();
        GuiMigrationProgress progressScreen = new GuiMigrationProgress(title, progress);
        minecraft.displayGuiScreen(progressScreen);

        job.copyAsync(progress, () -> Legacy.addScheduledTask(() -> {
            if (progress.failed) {
                handler.onKeepLegacy();
                handler.resolved();
                return;
            }

            promptDeleteOld(job, handler);
        }));
    }

    private static void promptDeleteOld(VoxelMapMigration job, Handler handler) {
        ConfirmScreen prompt = new ConfirmScreen(deleteOld -> {
            if (deleteOld) {
                job.deleteLegacy();
            }

            handler.onMigrated();
            handler.resolved();
        }, new ChatComponentTranslation("voxelmap.migration.postCopy.title"), new ChatComponentTranslation("voxelmap.migration.postCopy.text"),
                new ChatComponentTranslation("gui.yes"), new ChatComponentTranslation("gui.no"));
        VoxelConstants.getMinecraft().displayGuiScreen(prompt);
    }
}
