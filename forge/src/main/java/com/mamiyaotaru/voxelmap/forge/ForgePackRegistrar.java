package com.mamiyaotaru.voxelmap.forge;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.PackRegistrar;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackListEntry;
import net.minecraft.client.resources.ResourcePackListEntryFound;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

public class ForgePackRegistrar implements PackRegistrar {
    private static final ArrayList<PackInfo> PACKS_TO_REGISTER = new ArrayList<>();
    private static final ArrayList<ResourcePackRepository.Entry> ENTRIES = new ArrayList<>();
    private static Field repositoryEntriesAll;

    @Override
    public void registerPack(ResourceLocation location, ITextComponent displayName) {
        PACKS_TO_REGISTER.add(new PackInfo(location, displayName));
    }

    public static void registerPacks() {
        Minecraft minecraft = Minecraft.getMinecraft();
        ResourcePackRepository repository = minecraft.getResourcePackRepository();
        try {
            repositoryEntriesAll = ForgeReflection.field(ResourcePackRepository.class, "field_110619_e", "repositoryEntriesAll");
            if (repositoryEntriesAll == null) {
                return;
            }
            Constructor<ResourcePackRepository.Entry> constructor = ResourcePackRepository.Entry.class.getDeclaredConstructor(ResourcePackRepository.class, IResourcePack.class);
            constructor.setAccessible(true);
            for (PackInfo packInfo : PACKS_TO_REGISTER) {
                String source = "resourcepacks/" + packInfo.location().getPath();
                PathResourcePack pack = new PathResourcePack(TextUtils.prettify(packInfo.location().getPath()), source);
                ResourcePackRepository.Entry entry = constructor.newInstance(repository, pack);
                entry.updateResourcePack();
                ENTRIES.add(entry);
            }
        } catch (Exception e) {
            VoxelConstants.getLogger().warn("Couldn't register VoxelMap resource packs", e);
            return;
        }

        addToRepository(repository);
        List<ResourcePackRepository.Entry> pool = new ArrayList<>(repository.getRepositoryEntries());
        pool.addAll(ENTRIES);
        List<ResourcePackRepository.Entry> selected = new ArrayList<>();
        for (String name : minecraft.gameSettings.resourcePacks) {
            for (ResourcePackRepository.Entry entry : pool) {
                if (entry.getResourcePackName().equals(name) && !selected.contains(entry)) {
                    selected.add(entry);
                    break;
                }
            }
        }
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntries()) {
            if (!selected.contains(entry)) {
                selected.add(entry);
            }
        }
        repository.setRepositories(selected);
    }

    @SuppressWarnings("unchecked")
    private static void addToRepository(ResourcePackRepository repository) {
        try {
            List<ResourcePackRepository.Entry> all = (List<ResourcePackRepository.Entry>) repositoryEntriesAll.get(repository);
            for (ResourcePackRepository.Entry entry : ENTRIES) {
                if (!all.contains(entry)) {
                    all.add(entry);
                }
            }
        } catch (IllegalAccessException | RuntimeException e) {
            VoxelConstants.getLogger().warn("Couldn't add VoxelMap resource packs", e);
        }
    }

    static void onInitGui(GuiScreen screen) {
        if (!(screen instanceof GuiScreenResourcePacks packScreen) || ENTRIES.isEmpty() || repositoryEntriesAll == null) {
            return;
        }

        addToRepository(Minecraft.getMinecraft().getResourcePackRepository());
        for (ResourcePackRepository.Entry entry : ENTRIES) {
            if (!contains(packScreen.getAvailableResourcePacks(), entry) && !contains(packScreen.getSelectedResourcePacks(), entry)) {
                packScreen.getAvailableResourcePacks().add(new ResourcePackListEntryFound(packScreen, entry));
            }
        }
    }

    private static boolean contains(List<ResourcePackListEntry> list, ResourcePackRepository.Entry entry) {
        for (ResourcePackListEntry listEntry : list) {
            if (listEntry instanceof ResourcePackListEntryFound found && found.getResourcePackEntry().equals(entry)) {
                return true;
            }
        }
        return false;
    }

    @Desugar
    static record PackInfo(ResourceLocation location, ITextComponent displayName) {
    }
}
