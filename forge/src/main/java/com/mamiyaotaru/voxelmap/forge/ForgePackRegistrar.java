package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.PackRegistrar;
import java.nio.file.Path;
import java.util.ArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

public class ForgePackRegistrar implements PackRegistrar {
    private static final ArrayList<PackInfo> PACKS_TO_REGISTER = new ArrayList<>();

    @Override
    public void registerPack(ResourceLocation location, Component displayName) {
        PACKS_TO_REGISTER.add(new PackInfo(location, displayName));
    }

    public static void registerPacks(final AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;

        IModFileInfo modFileInfo = ModList.get().getModFileById(VoxelConstants.MOD_ID);
        if (modFileInfo == null) return;

        for (PackInfo packInfo : PACKS_TO_REGISTER) {
            ResourceLocation packLocation = packInfo.location().withPrefix("resourcepacks/");

            String packId = "mod/" + packLocation;
            Path packPath = modFileInfo.getFile().findResource(packLocation.getPath());
            Pack pack = Pack.readMetaAndCreate(
                    packId,
                    packInfo.displayName(),
                    false,
                    name -> new PathPackResources(name, packPath, true),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.BUILT_IN
            );

            if (pack != null) {
                event.addRepositorySource((packConsumer) -> packConsumer.accept(pack));
            }
        }
    }

    static record PackInfo(ResourceLocation location, Component displayName) {
    }
}
