package com.mamiyaotaru.voxelmap.forge;

import com.google.common.base.Joiner;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;

public class PathResourcePack extends AbstractPackResources {
    private final String packName;
    private final Path source;

    public PathResourcePack(String packName, Path source) {
        super(new File("dummy"));
        this.packName = packName;
        this.source = source;
    }

    private Path resolve(String path) {
        return source.resolve(path);
    }

    @Override
    protected InputStream getResource(String name) throws IOException {
        Path path = resolve(name);
        if (!Files.exists(path)) {
            throw new FileNotFoundException(path.toString());
        }
        return Files.newInputStream(path, StandardOpenOption.READ);
    }

    @Override
    protected boolean hasResource(String name) {
        return Files.exists(resolve(name));
    }

    @Override
    public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, int maxDepth, Predicate<String> filter) {
        Path root = resolve(type.getDirectory()).resolve(namespace).toAbsolutePath();
        if (!Files.isDirectory(root)) {
            return Collections.emptyList();
        }
        Path inputPath = root.getFileSystem().getPath(path);
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.map(file -> root.relativize(file.toAbsolutePath()))
                    .filter(file -> file.getNameCount() <= maxDepth)
                    .filter(file -> !file.toString().endsWith(".mcmeta"))
                    .filter(file -> file.startsWith(inputPath))
                    .filter(file -> filter.test(file.getFileName().toString()))
                    .map(file -> new ResourceLocation(namespace, Joiner.on('/').join(file)))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        Path root = resolve(type.getDirectory()).toAbsolutePath();
        if (!Files.isDirectory(root)) {
            return Collections.emptySet();
        }
        try (Stream<Path> paths = Files.walk(root, 1)) {
            return paths.map(file -> root.relativize(file.toAbsolutePath()))
                    .filter(file -> file.getNameCount() > 0)
                    .map(file -> file.toString().replaceAll("/$", ""))
                    .filter(name -> !name.isEmpty())
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            return Collections.emptySet();
        }
    }

    @Override
    public String getName() {
        return packName;
    }

    @Override
    public void close() {
    }
}
