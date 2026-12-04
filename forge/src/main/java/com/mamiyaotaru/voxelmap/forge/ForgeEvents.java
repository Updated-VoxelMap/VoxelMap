package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.VoxelMap;
import com.mamiyaotaru.voxelmap.gui.GuiServerAliases;
import com.mamiyaotaru.voxelmap.gui.overridden.CursorTypes;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import com.mamiyaotaru.voxelmap.multiloader.Events;
import com.mamiyaotaru.voxelmap.tutorial.OpenMapTutorialStep;
import io.netty.buffer.Unpooled;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.tutorial.ITutorialStep;
import net.minecraft.client.tutorial.Tutorial;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.CPacketCustomPayload;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.text.ChatType;
import net.minecraft.world.World;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

public class ForgeEvents implements Events {
    private static final int ALIAS_BUTTON_ID = 0x564D41;
    private static final Field RUNNING = ForgeReflection.field(Minecraft.class, "field_71425_J", "running");
    private static final Field SERVER_DATA = ForgeReflection.field(GuiScreenAddServer.class, "field_146311_h", "serverData");
    private static final Field TUTORIAL_STEP = ForgeReflection.field(Tutorial.class, "field_193305_b", "tutorialStep");

    private static final Method RENDER_SCOREBOARD = ForgeReflection.method(GuiIngame.class, new String[] {"func_180475_a", "renderScoreboard"}, ScoreObjective.class, ScaledResolution.class);

    private VoxelMap map;
    private boolean overlayRendered;
    private ScoreObjective scoreboardObjective;
    private int scoreboardOffset;
    private WeakReference<World> listenedWorld = new WeakReference<>(null);
    private volatile boolean registerPending;
    private boolean stopped;

    ForgeEvents() {
    }

    @Override
    public void initEvents(VoxelMap map) {
        this.map = map;
        MinecraftForge.EVENT_BUS.register(this);
    }

    void postInit() {
        Minecraft minecraft = Minecraft.getMinecraft();
        ((IReloadableResourceManager) minecraft.getResourceManager()).registerReloadListener(map);
        ForgePackRegistrar.registerPacks();
        MigrationSaveFormat.install(minecraft);
        map.onClientStarted();
        map.onConfigurationInit();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        attachWorldListener(minecraft.world);
        VoxelConstants.clientTick();
        attachWorldListener(minecraft.world);
        installOpenMapTutorial();

        if (registerPending && minecraft.player != null && minecraft.getConnection() != null) {
            registerPending = false;
            String channels = String.join("\0", ForgePacketHandler.CHANNELS);
            minecraft.getConnection().sendPacket(new CPacketCustomPayload("REGISTER", new PacketBuffer(Unpooled.wrappedBuffer(channels.getBytes(StandardCharsets.UTF_8)))));
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stopped) {
            return;
        }

        Boolean running = ForgeReflection.get(RUNNING, Minecraft.getMinecraft());
        if (Boolean.FALSE.equals(running)) {
            stopped = true;
            try {
                map.onClientStopping();
            } catch (RuntimeException e) {
                VoxelConstants.getLogger().error("Saving VoxelMap on shutdown failed", e);
            }
        }
    }

    @SubscribeEvent
    public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            overlayRendered = false;
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        RenderGameOverlayEvent.ElementType type = event.getType();
        if (type == RenderGameOverlayEvent.ElementType.BOSSHEALTH || type == RenderGameOverlayEvent.ElementType.ALL && !overlayRendered) {
            overlayRendered = true;
            VoxelConstants.renderOverlay(new GuiGraphics(new PoseStack()));
        } else if (type == RenderGameOverlayEvent.ElementType.SUBTITLES) {
            prepareScoreboardMove(event.getResolution());
        }
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onRenderChat(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.CHAT && scoreboardObjective != null) {
            ScoreObjective objective = scoreboardObjective;
            scoreboardObjective = null;
            GuiIngameForge.renderObjective = true;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, (float) scoreboardOffset, 0.0F);
            try {
                RENDER_SCOREBOARD.invoke(Minecraft.getMinecraft().ingameGUI, objective, event.getResolution());
            } catch (ReflectiveOperationException | RuntimeException e) {
                VoxelConstants.getLogger().warn("Could not draw the moved scoreboard", e);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    private void prepareScoreboardMove(ScaledResolution resolution) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (RENDER_SCOREBOARD == null || !GuiIngameForge.renderObjective || !(minecraft.ingameGUI instanceof GuiIngameForge) || minecraft.world == null || minecraft.player == null || !map.isRunning()) {
            return;
        }

        Scoreboard scoreboard = minecraft.world.getScoreboard();
        ScoreObjective objective = null;
        ScorePlayerTeam team = scoreboard.getPlayersTeam(minecraft.player.getName());
        if (team != null) {
            int slot = team.getColor().getColorIndex();
            if (slot >= 0) {
                objective = scoreboard.getObjectiveInDisplaySlot(3 + slot);
            }
        }
        if (objective == null) {
            objective = scoreboard.getObjectiveInDisplaySlot(1);
        }
        if (objective == null) {
            return;
        }

        int entries = 0;
        for (Score score : scoreboard.getSortedScores(objective)) {
            if (score.getPlayerName() != null && !score.getPlayerName().startsWith("#")) {
                entries++;
            }
        }
        int entriesHeight = Math.min(entries, 15) * minecraft.fontRenderer.FONT_HEIGHT;
        int bottom = resolution.getScaledHeight() / 2 + entriesHeight / 3;
        int offset = VoxelConstants.moveScoreboard(bottom, entriesHeight) - bottom;
        if (offset != 0) {
            scoreboardObjective = objective;
            scoreboardOffset = offset;
            GuiIngameForge.renderObjective = false;
        }
    }

    @SubscribeEvent
    public void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        com.mamiyaotaru.voxelmap.Map.onCameraSetup(event);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld().isRemote) {
            attachWorldListener(event.getWorld());
        }
    }

    private void attachWorldListener(World world) {
        if (world == null || !map.isRunning() || listenedWorld.get() == world) {
            return;
        }
        listenedWorld = new WeakReference<>(world);
        world.addEventListener(map.getWorldUpdateListener());
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        VoxelConstants.onRenderWaypoints(event.getPartialTicks());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onChatReceived(ClientChatReceivedEvent event) {
        if (event.getType() != ChatType.GAME_INFO && event.getMessage() != null) {
            event.setMessage(VoxelConstants.getModifiedChatMessage(event.getMessage()));
        }
    }

    @SubscribeEvent
    public void onChatSend(ClientChatEvent event) {
        String message = event.getMessage();
        if (message.startsWith("/")) {
            VoxelConstants.getLogger().info("Command: " + message.substring(1));
            if (!VoxelConstants.onSendChatMessage(message.substring(1))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        CursorTypes.beginFrame();
        CursorTypes.endFrame();
        if (event.getGui() instanceof GuiScreenMinimap minimapScreen) {
            minimapScreen.added();
        }
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.getGui() instanceof GuiScreenAddServer) {
            int buttonWidth = 120;
            int x = event.getGui().width - buttonWidth - 8;
            int y = event.getGui().height - 28;
            event.getButtonList().add(new GuiButton(ALIAS_BUTTON_ID, x, y, buttonWidth, 20, I18n.format("voxelmap.alias.editButton")));
        }
        ForgePackRegistrar.onInitGui(event.getGui());
    }

    @SubscribeEvent
    public void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.getGui() instanceof GuiScreenAddServer screen && event.getButton().id == ALIAS_BUTTON_ID) {
            ServerData serverData = ForgeReflection.get(SERVER_DATA, screen);
            if (serverData == null) {
                return;
            }
            Minecraft.getMinecraft().displayGuiScreen(new GuiServerAliases(screen, serverData.serverIP));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        registerPending = !event.isLocal() && !"MODDED".equals(event.getConnectionType());
        Minecraft.getMinecraft().addScheduledTask(() -> {
            map.onConfigurationInit();
            map.onJoinServer();
        });
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        registerPending = false;
        Minecraft.getMinecraft().addScheduledTask(map::onDisconnect);
    }

    private void installOpenMapTutorial() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!map.isRunning() || minecraft.world == null || minecraft.gameSettings.tutorialStep != TutorialSteps.NONE
                || !map.getMapOptions().isWelcomeTutorialPending()) {
            return;
        }

        Tutorial tutorial = minecraft.getTutorial();
        if (TUTORIAL_STEP == null) {
            return;
        }

        ITutorialStep instance = ForgeReflection.get(TUTORIAL_STEP, tutorial);
        if (instance instanceof OpenMapTutorialStep) {
            return;
        }

        if (instance != null) {
            instance.onStop();
        }
        ForgeReflection.set(TUTORIAL_STEP, tutorial, new OpenMapTutorialStep(tutorial));
    }
}
