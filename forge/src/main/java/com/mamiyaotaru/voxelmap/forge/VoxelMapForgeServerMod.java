package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.server.VoxelmapServerConfigManager;
import com.mamiyaotaru.voxelmap.server.VoxelmapSettingsPayloadEncoder;
import com.mamiyaotaru.voxelmap.server.overlay.LivePlayerTracker;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayConfigLoader;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIcon;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayIconRequestDecoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayPayloadEncoder;
import com.mamiyaotaru.voxelmap.server.overlay.OverlayStore;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class VoxelMapForgeServerMod implements OverlayStore.Listener {
    private static final Logger LOGGER = LogManager.getLogger("VoxelMap");
    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<>();

    private VoxelmapServerConfigManager configManager;
    private boolean configLoaded;
    private final OverlayStore overlayStore = new OverlayStore();
    private OverlayStore fileOverlays = new OverlayStore();
    private final LivePlayerTracker<EntityPlayerMP> livePlayers = new LivePlayerTracker<>(new LivePlayerAccess());
    private final List<EntityPlayerMP> pendingSync = new ArrayList<>();

    public void init() {
        overlayStore.addListener(this);
        MinecraftForge.EVENT_BUS.register(this);
        ForgePacketHandler.iconRequestChannel().register(this);
    }

    void onServerStarting(FMLServerStartingEvent event) {
        loadInitialConfig();
        VoxelMapServerApi.tracker = livePlayers;
        VoxelMapServerApi.store = overlayStore;
        event.registerServerCommand(new ReloadCommand());
    }

    void onServerStopped() {
        VoxelMapServerApi.tracker = null;
        VoxelMapServerApi.store = null;
        TASKS.clear();
        pendingSync.clear();
    }

    static void runOnServer(Runnable task) {
        TASKS.add(task);
    }

    static String worldId(World world) {
        return "minecraft:" + dimensionPath(world);
    }

    static String dimensionPath(World world) {
        int id = world.provider.getDimension();
        if (id == 0 || id == -1 || id == 1) {
            return id == 0 ? "overworld" : id == -1 ? "the_nether" : "the_end";
        }
        DimensionType type = world.provider.getDimensionType();
        String name = type.getName() == null ? "dim" + id : type.getName().toLowerCase(Locale.ROOT).replace(' ', '_');
        return DimensionManager.getDimensions(type).length > 1 ? name + "_" + id : name;
    }

    static List<EntityPlayerMP> players() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        return server == null || server.getPlayerList() == null ? new ArrayList<>() : server.getPlayerList().getPlayers();
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            sendVoxelmapSettings("join", player);
            pendingSync.add(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            livePlayers.remove(player.getUniqueID(), players());
            livePlayers.clearViewer(player);
            sendVoxelmapSettings("changedimension", player);
            sendOverlays(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        livePlayers.remove(event.player.getUniqueID(), players());
        livePlayers.resetViewer(event.player.getUniqueID());
        pendingSync.remove(event.player);
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            sendVoxelmapSettings("respawn", player);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP player && !player.world.isRemote) {
            livePlayers.remove(player.getUniqueID(), players());
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Runnable task;
        while ((task = TASKS.poll()) != null) {
            task.run();
        }
        for (EntityPlayerMP player : pendingSync) {
            sendOverlays(player);
        }
        pendingSync.clear();
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null && server.getTickCounter() % LivePlayerTracker.CHECK_PERIOD_TICKS == 0) {
            livePlayers.tick(players(), server.getTickCounter());
        }
    }

    @SubscribeEvent
    public void onIconRequest(FMLNetworkEvent.ServerCustomPacketEvent event) {
        if (!ForgePacketHandler.CHANNELS[2].equals(event.getPacket().channel())) {
            return;
        }
        EntityPlayerMP player = ((NetHandlerPlayServer) event.getHandler()).player;
        byte[] data = new byte[event.getPacket().payload().readableBytes()];
        event.getPacket().payload().getBytes(event.getPacket().payload().readerIndex(), data);
        runOnServer(() -> handleIconRequest(player, data));
    }

    private void handleIconRequest(EntityPlayerMP player, byte[] data) {
        List<String> hashes;
        try {
            hashes = OverlayIconRequestDecoder.decode(data);
        } catch (IllegalArgumentException e) {
            LOGGER.debug("Ignoring malformed VoxelMap icon request from " + player.getName());
            return;
        }
        List<OverlayIcon> icons = overlayStore.getIcons(hashes);
        for (byte[] payload : OverlayPayloadEncoder.iconData(icons)) {
            sendOverlay(player, payload);
        }
    }

    @Override
    public void onChange(String worldId, byte[] payload) {
        runOnServer(() -> {
            for (EntityPlayerMP player : players()) {
                if (worldId.equals(worldId(player.world))) {
                    sendOverlay(player, payload);
                }
            }
        });
    }

    private synchronized VoxelmapServerConfigManager getConfigManager() {
        if (configManager == null) {
            Path configFile = new File(Loader.instance().getConfigDir(), "voxelmap.json").toPath();
            configManager = new VoxelmapServerConfigManager(configFile);
        }
        return configManager;
    }

    private synchronized void loadInitialConfig() {
        if (configLoaded) {
            return;
        }

        VoxelmapServerConfigManager manager = getConfigManager();
        try {
            manager.loadOrCreate();
            LOGGER.info("Loaded VoxelMap server config from " + manager.getConfigFile());
        } catch (Exception e) {
            LOGGER.error("Failed to load VoxelMap server config from " + manager.getConfigFile() + ". Built-in defaults will be used.", e);
        } finally {
            configLoaded = true;
        }
        try {
            loadOverlays();
        } catch (Exception e) {
            LOGGER.error("Failed to load VoxelMap overlays from " + overlayFile(), e);
        }
    }

    private File overlayFile() {
        return new File(Loader.instance().getConfigDir(), "voxelmap-overlays.json");
    }

    private void loadOverlays() throws Exception {
        fileOverlays = OverlayConfigLoader.reload(overlayStore, fileOverlays, overlayFile().toPath(), new File(Loader.instance().getConfigDir(), "voxelmap-icons").toPath());
        LOGGER.info("Loaded VoxelMap overlays from " + overlayFile() + ": " + fileOverlays.summary());
    }

    private void sendOverlays(EntityPlayerMP player) {
        if (player.world == null || player.connection == null) {
            return;
        }
        for (byte[] data : overlayStore.createFullSync(worldId(player.world))) {
            sendOverlay(player, data);
        }
    }

    private static void sendOverlay(EntityPlayerMP player, byte[] data) {
        ForgePacketHandler.sendToPlayer(ForgePacketHandler.overlayChannel(), player, ForgePacketHandler.CHANNELS[1], data);
    }

    private int sendVoxelmapSettingsToAll(String event) {
        int sentPackets = 0;
        for (EntityPlayerMP player : players()) {
            if (sendVoxelmapSettings(event, player)) {
                sentPackets++;
            }
            livePlayers.resetViewer(player.getUniqueID());
            sendOverlays(player);
        }
        return sentPackets;
    }

    private boolean sendVoxelmapSettings(String event, EntityPlayerMP player) {
        loadInitialConfig();

        if (player.world == null) {
            LOGGER.warn("Skipping VoxelMap settings send for " + player.getName() + " (" + event + "): player has no level");
            return false;
        }

        String worldId = worldId(player.world);
        String settingsJson = getConfigManager().createSettingsJson(worldId);
        if (!ForgePacketHandler.sendToPlayer(ForgePacketHandler.settingsChannel(), player, ForgePacketHandler.CHANNELS[0], VoxelmapSettingsPayloadEncoder.encode(settingsJson))) {
            LOGGER.debug("Skipping VoxelMap settings send for " + player.getName() + " (" + event + "): client cannot receive settings packet");
            return false;
        }
        LOGGER.debug("Sent VoxelMap settings to " + player.getName() + " (" + event + ") for world " + worldId);
        return true;
    }

    private final class LivePlayerAccess implements LivePlayerTracker.Access<EntityPlayerMP> {
        @Override
        public UUID id(EntityPlayerMP player) {
            return player.getUniqueID();
        }

        @Override
        public String name(EntityPlayerMP player) {
            return player.getName();
        }

        @Override
        public String world(EntityPlayerMP player) {
            return worldId(player.world);
        }

        @Override
        public int x(EntityPlayerMP player) {
            return (int) Math.floor(player.posX);
        }

        @Override
        public int y(EntityPlayerMP player) {
            return (int) Math.floor(player.getEntityBoundingBox().minY);
        }

        @Override
        public int z(EntityPlayerMP player) {
            return (int) Math.floor(player.posZ);
        }

        @Override
        public boolean spectator(EntityPlayerMP player) {
            return player.isSpectator();
        }

        @Override
        public boolean dead(EntityPlayerMP player) {
            return player.isDead || player.getHealth() <= 0.0F;
        }

        @Override
        public boolean hideSpectators(EntityPlayerMP player) {
            return getConfigManager().effectiveSettings(world(player)).isHideSpectators();
        }

        @Override
        public boolean hidden(EntityPlayerMP player) {
            return false;
        }

        @Override
        public boolean canSee(EntityPlayerMP viewer, EntityPlayerMP target) {
            return true;
        }

        @Override
        public boolean receives(EntityPlayerMP viewer) {
            return getConfigManager().effectiveSettings(world(viewer)).isLivePlayersEnabled();
        }

        @Override
        public int intervalTicks(EntityPlayerMP viewer) {
            return getConfigManager().effectiveSettings(world(viewer)).getLivePlayersIntervalTicks();
        }

        @Override
        public void send(EntityPlayerMP viewer, byte[] payload) {
            sendOverlay(viewer, payload);
        }
    }

    private final class ReloadCommand extends CommandBase {
        @Override
        public String getName() {
            return "voxelmap";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/voxelmap reload";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            if (args.length != 1 || !"reload".equals(args[0])) {
                sender.sendMessage(new TextComponentString(getUsage(sender)));
                return;
            }
            VoxelmapServerConfigManager manager = getConfigManager();
            try {
                manager.reload();
                configLoaded = true;
                int sentPackets = sendVoxelmapSettingsToAll("reload");
                sender.sendMessage(new TextComponentString("Reloaded VoxelMap server config and sent settings to " + sentPackets + " player(s)."));
                LOGGER.info("Reloaded VoxelMap server config from " + manager.getConfigFile());
            } catch (Exception e) {
                LOGGER.error("Failed to reload VoxelMap server config from " + manager.getConfigFile(), e);
                sender.sendMessage(new TextComponentString("Failed to reload VoxelMap server config: " + e.getMessage()));
            }
            try {
                loadOverlays();
                sender.sendMessage(new TextComponentString("Reloaded VoxelMap overlays: " + fileOverlays.summary() + "."));
            } catch (Exception e) {
                LOGGER.error("Failed to reload VoxelMap overlays from " + overlayFile() + ", keeping the previous overlays", e);
                sender.sendMessage(new TextComponentString("Failed to reload VoxelMap overlays, keeping the previous overlays: " + e.getMessage()));
            }
        }
    }
}
