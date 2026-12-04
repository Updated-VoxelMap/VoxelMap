package com.mamiyaotaru.voxelmap.util;

import com.google.common.io.ByteStreams;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

public final class Resource {
    private final IResourceManager manager;
    private final ResourceLocation location;

    private Resource(IResourceManager manager, ResourceLocation location) {
        this.manager = manager;
        this.location = location;
    }

    public static Optional<Resource> get(IResourceManager manager, ResourceLocation location) {
        try (IResource ignored = manager.getResource(location)) {
            return Optional.of(new Resource(manager, location));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public static Resource getOrThrow(IResourceManager manager, ResourceLocation location) throws FileNotFoundException {
        return get(manager, location).orElseThrow(() -> new FileNotFoundException(location.toString()));
    }

    public InputStream open() throws IOException {
        try (IResource resource = this.manager.getResource(this.location); InputStream input = resource.getInputStream()) {
            return new ByteArrayInputStream(ByteStreams.toByteArray(input));
        }
    }
}
