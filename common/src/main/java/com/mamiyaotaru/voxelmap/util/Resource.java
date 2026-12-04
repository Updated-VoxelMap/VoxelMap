package com.mamiyaotaru.voxelmap.util;

import com.google.common.io.ByteStreams;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class Resource {
    private final ResourceManager manager;
    private final ResourceLocation location;

    private Resource(ResourceManager manager, ResourceLocation location) {
        this.manager = manager;
        this.location = location;
    }

    public static Optional<Resource> get(ResourceManager manager, ResourceLocation location) {
        return manager.hasResource(location) ? Optional.of(new Resource(manager, location)) : Optional.empty();
    }

    public static Resource getOrThrow(ResourceManager manager, ResourceLocation location) throws FileNotFoundException {
        return get(manager, location).orElseThrow(() -> new FileNotFoundException(location.toString()));
    }

    public InputStream open() throws IOException {
        try (net.minecraft.server.packs.resources.Resource resource = this.manager.getResource(this.location); InputStream input = resource.getInputStream()) {
            return new ByteArrayInputStream(ByteStreams.toByteArray(input));
        }
    }
}
