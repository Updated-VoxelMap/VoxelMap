/*
 * MIT License
 *
 * Copyright (c) 2025 Clickism
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL
 * THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR
 * OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
 * ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
 * OTHER DEALINGS IN THE SOFTWARE.
 */

package com.mamiyaotaru.voxelmap.util;

import com.github.bsideup.jabel.Desugar;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.common.ForgeVersion;
import org.apache.logging.log4j.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Utility class to check for newer versions of a project hosted on Modrinth.
 * <p>
 * Compared to the old implementation, this one also aggregates changelogs for all
 * versions newer than the currently installed version, because the Modrinth version
 * list response includes a "changelog" field per version object. [page:2]
 */
public class ModrinthUpdateChecker {

    /**
     * Modrinth endpoint to list versions of a project. [page:2]
     */
    private static final String API_URL = "https://api.modrinth.com/v2/project/{id}/version";

    private final String projectId;
    private final String loader;

    @Nullable
    private final String minecraftVersion;

    private static final TextFormatting green = TextFormatting.GREEN;
    private static final TextFormatting red = TextFormatting.RED;

    /**
     * Data we need for update UI:
     * - version: normalized version string used for comparisons and URL building
     * - changelog: raw changelog text from Modrinth (may contain multiple lines) [page:2]
     */
    @Desugar
    public record VersionInfo(String version, @Nullable String changelog) {
    }

    /**
     * Result of the update check:
     * - latestVersion: latest compatible version (normalized)
     * - updates: all versions that are newer than the installed version
     */
    @Desugar
    public record UpdateResult(String latestVersion, List<VersionInfo> updates) {}

    public ModrinthUpdateChecker(String projectId, String loader) {
        this(projectId, loader, null);
    }

    /**
     * Create a new update checker for the given project.
     * Checks the latest compatible version for the given loader and a specific Minecraft version.
     *
     * @param projectId        the Modrinth project ID or slug
     * @param loader           the loader name used by Modrinth
     * @param minecraftVersion the current Minecraft version (or null for any)
     */
    public ModrinthUpdateChecker(String projectId, String loader, @Nullable String minecraftVersion) {
        this.projectId = projectId;
        this.loader = loader;
        this.minecraftVersion = minecraftVersion;
    }

    /**
     * Fetches versions from Modrinth and returns an aggregated update result.
     * The Modrinth response is an array of version objects containing fields like
     * version_number, loaders, game_versions, and changelog. [page:2]
     */
    public void checkUpdates(String installedModVersion, Consumer<UpdateResult> consumer) {
        CompletableFuture.runAsync(() -> {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(API_URL.replace("{id}", projectId)).openConnection();
                try {
                    if (connection.getResponseCode() != 200) return;

                    JsonArray versionsArray;
                    try (Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                        versionsArray = new JsonParser().parse(reader).getAsJsonArray();
                    }
                    UpdateResult result = buildUpdateResult(installedModVersion, versionsArray);
                    if (result == null) return;

                    consumer.accept(result);
                } finally {
                    connection.disconnect();
                }
            } catch (Exception exception) {
                VoxelConstants.getLogger().log(Level.ERROR, exception);
            }
        });
    }

    /**
     * Builds a list of all compatible versions from Modrinth, then:
     * - finds the latest version
     * - filters the versions that are newer than the installed version
     * <p>
     * Uses version_number and changelog from the Modrinth version objects. [page:2]
     */
    @Nullable
    protected UpdateResult buildUpdateResult(String installedModVersion, JsonArray versions) {
        String installedRaw = getRawVersion(installedModVersion);

        List<VersionInfo> compatible = java.util.stream.StreamSupport.stream(versions.spliterator(), false)
                .map(JsonElement::getAsJsonObject)
                .filter(this::isVersionCompatible)
                .map(obj -> new VersionInfo(
                        getRawVersion(obj.get("version_number").getAsString()),
                        (obj.has("changelog") && !obj.get("changelog").isJsonNull()) ? obj.get("changelog").getAsString() : null
                )).collect(Collectors.toList());

        if (compatible.isEmpty()) return null;

        String latest = compatible.stream().map(VersionInfo::version).max(ModrinthUpdateChecker::compareVersions).orElse(null);

        if (latest == null) return null;

        List<VersionInfo> updates = compatible.stream()
                .filter(v -> compareVersions(v.version(), installedRaw) > 0)
                .sorted(Comparator.comparing(VersionInfo::version, ModrinthUpdateChecker::compareVersions))
                .collect(Collectors.toList());

        return new UpdateResult(latest, updates);
    }

    /**
     * Modrinth version objects include "game_versions" and "loaders". [page:2]
     */
    protected boolean isVersionCompatible(JsonObject version) {
        JsonArray gameVersions = version.get("game_versions").getAsJsonArray();
        JsonArray loaders = version.get("loaders").getAsJsonArray();

        boolean mcOk = (minecraftVersion == null) || gameVersions.contains(new JsonPrimitive(minecraftVersion));
        boolean loaderOk = loaders.contains(new JsonPrimitive(loader));
        return mcOk && loaderOk;
    }

    /**
     * Normalizes a version string to a comparable value.
     */
    public static String getRawVersion(String version) {
        if (version == null || version.isEmpty()) return "";
        version = version.replaceAll("^\\D+", "");
        String[] split = version.split("\\+");
        return split[0];
    }

    /**
     * Compares two version strings numerically, segment by segment,
     * so that e.g. "1.16.10" is considered newer than "1.16.9".
     * Segments without a numeric prefix fall back to lexicographic comparison.
     */
    public static int compareVersions(String a, String b) {
        String[] as = a.split("[.\\-]");
        String[] bs = b.split("[.\\-]");
        int len = Math.max(as.length, bs.length);
        for (int i = 0; i < len; i++) {
            String sa = i < as.length ? as[i] : "0";
            String sb = i < bs.length ? bs[i] : "0";
            int na = parseLeadingInt(sa);
            int nb = parseLeadingInt(sb);
            if (na != nb) {
                return Integer.compare(na, nb);
            }
            int cmp = sa.compareTo(sb);
            if (cmp != 0) {
                return cmp;
            }
        }
        return 0;
    }

    private static int parseLeadingInt(String segment) {
        int end = 0;
        while (end < segment.length() && Character.isDigit(segment.charAt(end))) {
            end++;
        }
        if (end == 0) {
            return -1;
        }
        try {
            return Integer.parseInt(segment.substring(0, end));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static boolean shouldNotifyAboutUpdate(String installedModVersion, UpdateResult result) {
        String installedRaw = getRawVersion(installedModVersion);
        return compareVersions(result.latestVersion(), installedRaw) > 0 && !result.updates().isEmpty();
    }

    /**
     * Builds a multiline hover component like:
     * <p>
     * 1.1:
     * Change1
     * Change2
     * 1.2:
     * Change1
     * <p>
     * It respects multi-line changelog strings by splitting on line separators.
     */
    public static ITextComponent buildAggregatedChangelogHover(List<VersionInfo> updates) {
        if (updates == null || updates.isEmpty()) {
            return new TextComponentTranslation("voxelmap.update.noChangelogAvailable");
        }

        ITextComponent out = new TextComponentTranslation("voxelmap.update.changes").setStyle(new Style().setColor(red)).appendText("\n");

        for (int i = 0; i < updates.size(); i++) {
            VersionInfo v = updates.get(i);

            if (i > 0) out = out.createCopy().appendSibling(new TextComponentString("\n"));

            out = out.createCopy().appendSibling(new TextComponentString(v.version() + ":").setStyle(new Style().setColor(red)));

            String changelog = (v.changelog() == null) ? "" : v.changelog();
            String[] lines = changelog.split("\\R", -1);

            if (lines.length == 0 || (lines.length == 1 && lines[0].trim().isEmpty())) {
                out = out.createCopy().appendSibling(new TextComponentString("\n ").appendSibling(new TextComponentTranslation("voxelmap.update.noChangelogProvided")).setStyle(new Style().setColor(green)));
                continue;
            }

            for (String line : lines) {
                out = out.createCopy().appendSibling(new TextComponentString("\n " + line).setStyle(new Style().setColor(green)));
            }
        }

        return out;
    }

    public static void checkUpdates() {
        if (!VoxelConstants.getVoxelMapInstance().getMapOptions().updateNotifier) {
            return;
        }
        String modVersion = VoxelConstants.getModVersion();

        if (modVersion == null) return;

        String mcVersion = ForgeVersion.mcVersion;

        new ModrinthUpdateChecker("voxelmap-updated", MultiLoaderManager.getModApiBridge().getModLoader(), mcVersion).checkUpdates(modVersion, result -> {
            if (!shouldNotifyAboutUpdate(modVersion, result)) {
                VoxelConstants.getLogger().info("Voxelmap is up to date.");
                return;
            }

            String url = "https://modrinth.com/mod/voxelmap-updated/version/" + result.latestVersion();
            ITextComponent prefix = new TextComponentTranslation("voxelmap.update.prefix", result.latestVersion()).setStyle(new Style().setColor(green));
            ITextComponent suffix = new TextComponentTranslation("voxelmap.update.suffix").setStyle(new Style().setColor(green));
            ITextComponent hover = buildAggregatedChangelogHover(result.updates());
            Style linkStyle = new Style().setColor(red).setUnderlined(true).setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)).setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));

            ITextComponent link = new TextComponentTranslation("voxelmap.update.link").setStyle(linkStyle);
            ITextComponent msg = prefix.createCopy().appendSibling(link).appendSibling(suffix);
            VoxelConstants.getMinecraft().addScheduledTask(() -> VoxelConstants.getMinecraft().ingameGUI.getChatGUI().printChatMessage(msg));
        });
    }
}
