package com.mamiyaotaru.voxelmap.forge;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.PackRegistrar;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;

public class ForgePackRegistrar implements PackRegistrar {
    private static final ArrayList<PackInfo> PACKS_TO_REGISTER = new ArrayList<>();

    @Override
    public void registerPack(ResourceLocation location, Component displayName) {
        PACKS_TO_REGISTER.add(new PackInfo(location, displayName));
    }

    public static void registerPacks() {
        ModFileInfo modFileInfo = ModList.get().getModFileById(VoxelConstants.MOD_ID);
        if (modFileInfo == null) return;

        for (PackInfo packInfo : PACKS_TO_REGISTER) {
            ResourceLocation packLocation = new ResourceLocation(packInfo.location().getNamespace(), "resourcepacks/" + packInfo.location().getPath());

            String packId = "mod/" + packLocation;
            Path packPath = modFileInfo.getFile().findResource(packLocation.getPath());
            Supplier<PackResources> resources = () -> new PathResourcePack(packInfo.displayName().getString(), packPath);
            Minecraft.getInstance().getResourcePackRepository().addPackFinder((packConsumer, packConstructor) -> {
                try (PackResources packResources = resources.get()) {
                    PackMetadataSection metadata = packResources.getMetadataSection(PackMetadataSection.SERIALIZER);
                    Pack pack = metadata == null ? null : packConstructor.create(packId, false, resources, packResources, metadata, Pack.Position.TOP, PackSource.BUILT_IN);
                    if (pack != null) {
                        packConsumer.accept(pack);
                    }
                } catch (IOException e) {
                    VoxelConstants.getLogger().warn("Couldn't load pack " + packId, e);
                }
            });
        }
    }

    @Desugar
    static record PackInfo(ResourceLocation location, Component displayName) {
    }
}
