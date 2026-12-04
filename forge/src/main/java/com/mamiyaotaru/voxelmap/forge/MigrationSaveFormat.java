package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.WorldLoadMigrationHook;
import java.io.File;
import java.util.List;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;
import net.minecraft.world.storage.WorldSummary;
import net.minecraftforge.fml.client.FMLClientHandler;

public class MigrationSaveFormat implements ISaveFormat {
    private final ISaveFormat delegate;

    private MigrationSaveFormat(ISaveFormat delegate) {
        this.delegate = delegate;
    }

    static void install(Minecraft minecraft) {
        try {
            ISaveFormat current = minecraft.getSaveLoader();
            if (!(current instanceof MigrationSaveFormat)) {
                if (!ForgeReflection.set(ForgeReflection.field(Minecraft.class, "field_71469_aa", "saveLoader"), minecraft, new MigrationSaveFormat(current))) {
                    VoxelConstants.getLogger().error("Could not install the VoxelMap world load hook");
                }
            }
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().error("Could not install the VoxelMap world load hook", e);
        }
    }

    @Override
    public boolean canLoadWorld(String saveName) {
        if (!delegate.canLoadWorld(saveName)) {
            return false;
        }

        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (!(screen instanceof GuiWorldSelection selection)) {
            return true;
        }

        return !WorldLoadMigrationHook.interceptWorldLoad(saveName, selection, () -> resume(selection, saveName));
    }

    private void resume(GuiWorldSelection selection, String saveName) {
        try {
            for (WorldSummary summary : delegate.getSaveList()) {
                if (summary.getFileName().equals(saveName)) {
                    FMLClientHandler.instance().tryLoadExistingWorld(selection, summary);
                    return;
                }
            }
        } catch (AnvilConverterException e) {
            VoxelConstants.getLogger().error("Could not resume loading " + saveName, e);
        }
        Minecraft.getMinecraft().displayGuiScreen(selection);
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public ISaveHandler getSaveLoader(String saveName, boolean storePlayerdata) {
        return delegate.getSaveLoader(saveName, storePlayerdata);
    }

    @Override
    public List<WorldSummary> getSaveList() throws AnvilConverterException {
        return delegate.getSaveList();
    }

    @Override
    public void flushCache() {
        delegate.flushCache();
    }

    @Override
    public WorldInfo getWorldInfo(String saveName) {
        return delegate.getWorldInfo(saveName);
    }

    @Override
    public boolean isNewLevelIdAcceptable(String saveName) {
        return delegate.isNewLevelIdAcceptable(saveName);
    }

    @Override
    public boolean deleteWorldDirectory(String saveName) {
        return delegate.deleteWorldDirectory(saveName);
    }

    @Override
    public void renameWorld(String dirName, String newName) {
        delegate.renameWorld(dirName, newName);
    }

    @Override
    public boolean isConvertible(String saveName) {
        return delegate.isConvertible(saveName);
    }

    @Override
    public boolean isOldMapFormat(String saveName) {
        return delegate.isOldMapFormat(saveName);
    }

    @Override
    public boolean convertMapFormat(String filename, IProgressUpdate progressCallback) {
        return delegate.convertMapFormat(filename, progressCallback);
    }

    @Override
    public File getFile(String saveName, String filePath) {
        return delegate.getFile(saveName, filePath);
    }
}
