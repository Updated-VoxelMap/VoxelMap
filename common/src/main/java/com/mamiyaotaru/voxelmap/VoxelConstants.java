package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.gui.GuiMinimapOptions;
import com.mamiyaotaru.voxelmap.multiloader.MultiLoaderManager;
import com.mamiyaotaru.voxelmap.persistent.ThreadManager;
import com.mamiyaotaru.voxelmap.util.BiomeRepository;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

public final class VoxelConstants {
    private static final Logger LOGGER = LogManager.getLogger("VoxelMap");
    private static final VoxelMap VOXELMAP_INSTANCE = new VoxelMap();
    public static final String MOD_ID = "voxelmap";
    public static final boolean DEBUG = false;

    private static final ResourceLocation CHECK_MARKER_TEXTURE = new ResourceLocation("textures/gui/sprites/container/beacon/confirm.png");
    private static final ResourceLocation CROSS_MARKER_TEXTURE = new ResourceLocation("textures/gui/sprites/container/beacon/cancel.png");

    private static int elapsedTicks;

    private VoxelConstants() {}

    @NotNull
    public static Minecraft getMinecraft() { return Minecraft.getMinecraft(); }

    public static boolean isSinglePlayer() { return getMinecraft().isIntegratedServerRunning(); }

    public static boolean isRealmServer() {
        NetHandlerPlayClient playNetworkHandler = getMinecraft().getNetHandler();
        ServerData serverInfo = playNetworkHandler != null ? getMinecraft().getCurrentServerData() : null;
        return serverInfo != null && getMinecraft().isConnectedToRealms();
    }

    public static String getModVersion() {
        return MultiLoaderManager.getModApiBridge().getModVersion(MOD_ID);
    }

    public static boolean usesConnectedTextures() {
        return MultiLoaderManager.getModApiBridge().isModEnabled("optifine") || MultiLoaderManager.getModApiBridge().isModEnabled("continuity");
    }

    @NotNull
    public static Logger getLogger() { return LOGGER; }

    @NotNull
    public static Optional<IntegratedServer> getIntegratedServer() { return Optional.ofNullable(getMinecraft().getIntegratedServer()); }

    @NotNull
    public static Optional<World> getWorldByKey(int dimension) { return getIntegratedServer().map(integratedServer -> integratedServer.worldServerForDimension(dimension)); }

    @NotNull
    public static WorldClient getClientWorld() { return (WorldClient) getPlayer().worldObj; }

    @NotNull
    public static EntityPlayerSP getPlayer() {
        EntityPlayerSP player = getMinecraft().thePlayer;

        if (player == null) {
            String error = "Attempted to fetch player entity while not in-game!";

            getLogger().fatal(error);
            throw new IllegalStateException(error);
        }

        return player;
    }

    @NotNull
    public static VoxelMap getVoxelMapInstance() { return VOXELMAP_INSTANCE; }

    static void tick() { elapsedTicks = elapsedTicks == Integer.MAX_VALUE ? 1 : elapsedTicks + 1; }

    public static int getElapsedTicks() { return elapsedTicks; }

    static { elapsedTicks = 0; }

    public static ResourceLocation getCheckMarkerTexture() {
        return CHECK_MARKER_TEXTURE;
    }

    public static ResourceLocation getCrossMarkerTexture() {
        return CROSS_MARKER_TEXTURE;
    }

    public static void clientTick() {
        VoxelConstants.getVoxelMapInstance().onTick();

    }

    public static void renderOverlay(GuiGraphics graphics) {
        try {
            VoxelConstants.getVoxelMapInstance().onTickInGame(graphics);
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().log(org.apache.logging.log4j.Level.ERROR, "Error while render overlay", e);
        }
    }

    public static IChatComponent getModifiedChatMessage(IChatComponent chat) {
        return CommandUtils.checkForWaypoints(chat);
    }

    public static boolean onSendChatMessage(String message) {
        if (CommandUtils.handleSharedWaypointCommand(message)) {
            return false;
        } else if (message.startsWith("newWaypoint")) {
            CommandUtils.waypointClicked(message);
            return false;
        } else if (message.startsWith("ztp")) {
            CommandUtils.teleport(message);
            return false;
        } else {
            return true;
        }
    }

    public static void onRenderWaypoints(float partialTick) {
        if (!VoxelConstants.getVoxelMapInstance().isRunning()) {
            return;
        }

        try {
            VoxelConstants.getVoxelMapInstance().getWaypointManager().renderWaypoints(partialTick);
        } catch (RuntimeException e) {
            VoxelConstants.getLogger().log(org.apache.logging.log4j.Level.ERROR, "Error while render waypoints", e);
        }
    }

    public static void onShutDown() {
        VoxelConstants.getLogger().info("Saving all world maps");
        VoxelConstants.getVoxelMapInstance().getPersistentMap().purgeCachedRegions();
        VoxelConstants.getVoxelMapInstance().getMapOptions().saveAll();
        BiomeRepository.saveBiomeColors();
        long shutdownTime = System.currentTimeMillis();

        while (ThreadManager.executorService.getQueue().size() + ThreadManager.executorService.getActiveCount() > 0 && System.currentTimeMillis() - shutdownTime < 10000L) {
            Thread.yield();
        }
    }

    public static GuiScreen openConfigScreen(GuiScreen parentGui) {
        GuiScreen screen = new GuiMinimapOptions(parentGui);
        VoxelConstants.getMinecraft().displayGuiScreen(screen);
        return screen;
    }

    public static void playerRunTeleportCommand(double x, double y, double z) {
        MapSettingsManager mapSettingsManager = VoxelConstants.getVoxelMapInstance().getMapOptions();
        String cmd = mapSettingsManager.serverTeleportCommand == null ? mapSettingsManager.teleportCommand : mapSettingsManager.serverTeleportCommand;
        cmd = cmd.replace("%p", VoxelConstants.getPlayer().getName()).replace("%x", String.valueOf(x + 0.5)).replace("%y", String.valueOf(y)).replace("%z", String.valueOf(z + 0.5));
        VoxelConstants.getPlayer().sendChatMessage("/" + cmd);
    }

    public static int moveScoreboard(int bottomX, int entriesHeight) {
        MapSettingsManager mapSettingsManager = VoxelConstants.getVoxelMapInstance().getMapOptions();
        double unscaledHeight = Map.getMinTablistOffset(); // / scaleFactor;
        if (mapSettingsManager.hide || !mapSettingsManager.minimapAllowed || mapSettingsManager.mapCorner != 1 || !mapSettingsManager.moveScoreboardBelowMap || !Double.isFinite(unscaledHeight)) {
            return bottomX;
        }
        double scaleFactor = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor(); // 1x 2x 3x, ...
        double mapHeightScaled = unscaledHeight * 1.37 / scaleFactor; // * 1.37 because unscaledHeight is just the map without the text around it

        int fontHeight = Minecraft.getMinecraft().fontRendererObj.FONT_HEIGHT; // height of the title line
        float statusIconOffset = Map.getStatusIconOffset();
        int statusIconOffsetInt = Float.isFinite(statusIconOffset) ? (int) statusIconOffset : 0;
        int minBottom = (int) (mapHeightScaled + entriesHeight + fontHeight + statusIconOffsetInt);

        return Math.max(bottomX, minBottom);
    }
}
