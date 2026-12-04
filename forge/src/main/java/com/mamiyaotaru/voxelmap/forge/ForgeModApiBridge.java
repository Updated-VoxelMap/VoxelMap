package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.ModApiBridge;
import java.io.File;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

public class ForgeModApiBridge implements ModApiBridge {
    @Override
    public boolean isModEnabled(String modID) {
        return Loader.isModLoaded(modID);
    }

    @Override
    public String getModLoader() {
        return "forge";
    }

    @Override
    public String getArmorTexture(ItemStack stack, String defaultTexture) {
        try {
            String texture = ForgeHooksClient.getArmorTexture(Minecraft.getMinecraft().player, stack, defaultTexture, EntityEquipmentSlot.HEAD, null);
            return texture != null ? texture : defaultTexture;
        } catch (RuntimeException e) {
            return defaultTexture;
        }
    }

    @Override
    public String getModVersion(String modID) {
        ModContainer container = Loader.instance().getIndexedModList().get(modID);
        return container == null ? "unknown" : container.getVersion();
    }

    @Override
    public List<String> listModResources(String directory) {
        String prefix = directory.endsWith("/") ? directory : directory + "/";
        Set<String> result = new LinkedHashSet<>();
        ModContainer container = Loader.instance().getIndexedModList().get(VoxelConstants.MOD_ID);
        if (container != null && container.getSource() != null) {
            collect(container.getSource(), prefix, result);
        }

        try {
            Enumeration<URL> urls = ForgeModApiBridge.class.getClassLoader().getResources(prefix);
            while (urls.hasMoreElements()) {
                URL url = urls.nextElement();
                URLConnection connection = url.openConnection();
                if (connection instanceof JarURLConnection jarConnection) {
                    collect(new File(jarConnection.getJarFileURL().toURI()), prefix, result);
                } else if ("file".equals(url.getProtocol())) {
                    Path root = Paths.get(url.toURI());
                    walk(root, prefix, result);
                }
            }
        } catch (IOException | URISyntaxException | RuntimeException e) {
            VoxelConstants.getLogger().warn("Could not list " + prefix, e);
        }

        return new ArrayList<>(result);
    }

    private static void collect(File source, String prefix, Set<String> result) {
        if (source.isDirectory()) {
            walk(source.toPath().resolve(prefix), prefix, result);
            return;
        }

        if (!source.isFile()) {
            return;
        }

        try (JarFile jar = new JarFile(source)) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (!entry.isDirectory() && entry.getName().startsWith(prefix)) {
                    result.add(entry.getName());
                }
            }
        } catch (IOException e) {
            VoxelConstants.getLogger().warn("Could not read " + source, e);
        }
    }

    private static void walk(Path root, String prefix, Set<String> result) {
        if (!Files.isDirectory(root)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile).forEach(path -> result.add(prefix + root.relativize(path).toString().replace(File.separatorChar, '/')));
        } catch (IOException e) {
            VoxelConstants.getLogger().warn("Could not list " + root, e);
        }
    }
}
