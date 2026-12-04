package com.mamiyaotaru.voxelmap.forge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.ResourceLocation;

public class PathResourcePack implements IResourcePack {
    private final String packName;
    private final String source;
    private Set<String> domains;

    public PathResourcePack(String packName, String source) {
        this.packName = packName;
        this.source = source.endsWith("/") ? source : source + "/";
    }

    private InputStream open(String name) throws IOException {
        InputStream stream = PathResourcePack.class.getClassLoader().getResourceAsStream(source + name);
        if (stream == null) {
            throw new FileNotFoundException(source + name);
        }
        return stream;
    }

    private static String path(ResourceLocation location) {
        return "assets/" + location.getResourceDomain() + "/" + location.getResourcePath();
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        return open(path(location));
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        return PathResourcePack.class.getClassLoader().getResource(source + path(location)) != null;
    }

    @Override
    public Set<String> getResourceDomains() {
        if (domains == null) {
            Set<String> found = new LinkedHashSet<>();
            String assets = source + "assets/";
            for (String file : MultiLoaderManager.getModApiBridge().listModResources(assets)) {
                int end = file.indexOf('/', assets.length());
                if (end > assets.length()) {
                    found.add(file.substring(assets.length(), end));
                }
            }
            domains = found;
        }
        return domains;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends IMetadataSection> T getPackMetadata(IMetadataSerializer metadataSerializer, String metadataSectionName) throws IOException {
        JsonObject json;
        try (Reader reader = new InputStreamReader(open("pack.mcmeta"), StandardCharsets.UTF_8)) {
            json = new JsonParser().parse(reader).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException(e);
        }
        T section = metadataSerializer.parseMetadataSection(metadataSectionName, json);
        if (section instanceof PackMetadataSection pack) {
            return (T) new PackMetadataSection(pack.getPackDescription(), 1);
        }
        return section;
    }

    @Override
    public BufferedImage getPackImage() throws IOException {
        return TextureUtil.readBufferedImage(open("pack.png"));
    }

    @Override
    public String getPackName() {
        return packName;
    }
}
