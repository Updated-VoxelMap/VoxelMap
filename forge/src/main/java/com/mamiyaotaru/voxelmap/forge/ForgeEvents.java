package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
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
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.EntityLivingBase;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.world.World;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

public class ForgeEvents implements Events {
    private static final int ALIAS_BUTTON_ID = 0x564D41;
    private static final Field RUNNING = ForgeReflection.field(Minecraft.class, "field_71425_J", "running");
    private static final Field SERVER_DATA = ForgeReflection.field(GuiScreenAddServer.class, "field_146311_h", "serverData");

    private static final Method RENDER_SCOREBOARD = ForgeReflection.method(GuiIngame.class, new String[] {"func_96136_a"}, ScoreObjective.class, int.class, int.class, FontRenderer.class);

    private VoxelMap map;
    private boolean overlayRendered;
    private ScoreObjective scoreboardObjective;
    private int scoreboardOffset;
    private WeakReference<World> listenedWorld = new WeakReference<>(null);
    private volatile boolean registerPending;
    private boolean stopped;
    private boolean cameraOverridden;
    private float savedYaw;
    private float savedPrevYaw;
    private float savedPitch;
    private float savedPrevPitch;

    ForgeEvents() {
    }

    @Override
    public void initEvents(VoxelMap map) {
        this.map = map;
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
    }

    void postInit() {
        Minecraft minecraft = Minecraft.getMinecraft();
        ((IReloadableResourceManager) minecraft.getResourceManager()).registerReloadListener(map);
        ForgePackRegistrar.registerPacks();
        MigrationSaveFormat.install(minecraft);
        ForgeClientCommand.registerAll();
        map.onClientStarted();
        map.onConfigurationInit();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            Legacy.runScheduledTasks();
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        attachWorldListener(minecraft.theWorld);
        VoxelConstants.clientTick();
        attachWorldListener(minecraft.theWorld);
        OpenMapTutorialStep.tick(minecraft, map.isRunning() && map.getMapOptions().isWelcomeTutorialPending());

        if (registerPending && minecraft.thePlayer != null && minecraft.getNetHandler() != null) {
            registerPending = false;
            String channels = String.join("\0", ForgePacketHandler.CHANNELS);
            minecraft.getNetHandler().addToSendQueue(new C17PacketCustomPayload("REGISTER", new PacketBuffer(Unpooled.wrappedBuffer(channels.getBytes(StandardCharsets.UTF_8)))));
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            beginCamera();
            return;
        }
        endCamera();
        if (stopped) {
            return;
        }

        OpenMapTutorialStep.render(Minecraft.getMinecraft());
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
        if (event.type == RenderGameOverlayEvent.ElementType.ALL) {
            overlayRendered = false;
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        RenderGameOverlayEvent.ElementType type = event.type;
        if (type == RenderGameOverlayEvent.ElementType.BOSSHEALTH || type == RenderGameOverlayEvent.ElementType.ALL && !overlayRendered) {
            overlayRendered = true;
            VoxelConstants.renderOverlay(new GuiGraphics(new PoseStack()));
        } else if (type == RenderGameOverlayEvent.ElementType.TEXT) {
            prepareScoreboardMove(event.resolution);
        }
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onRenderChat(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CHAT && scoreboardObjective != null) {
            ScoreObjective objective = scoreboardObjective;
            scoreboardObjective = null;
            GuiIngameForge.renderObjective = true;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, (float) scoreboardOffset, 0.0F);
            try {
                RENDER_SCOREBOARD.invoke(Minecraft.getMinecraft().ingameGUI, objective, event.resolution.getScaledHeight(), event.resolution.getScaledWidth(), Minecraft.getMinecraft().fontRenderer);
            } catch (ReflectiveOperationException | RuntimeException e) {
                VoxelConstants.getLogger().warn("Could not draw the moved scoreboard", e);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    private void beginCamera() {
        EntityLivingBase camera = Minecraft.getMinecraft().renderViewEntity;
        if (camera == null || !com.mamiyaotaru.voxelmap.Map.onCameraSetup(camera.rotationYaw)) {
            return;
        }
        cameraOverridden = true;
        savedYaw = camera.rotationYaw;
        savedPrevYaw = camera.prevRotationYaw;
        savedPitch = camera.rotationPitch;
        savedPrevPitch = camera.prevRotationPitch;
        camera.rotationYaw = camera.prevRotationYaw = com.mamiyaotaru.voxelmap.Map.getCameraYaw();
        camera.rotationPitch = camera.prevRotationPitch = 0.0F;
    }

    private void endCamera() {
        EntityLivingBase camera = Minecraft.getMinecraft().renderViewEntity;
        if (!cameraOverridden || camera == null) {
            cameraOverridden = false;
            return;
        }
        cameraOverridden = false;
        camera.rotationYaw = savedYaw;
        camera.prevRotationYaw = savedPrevYaw;
        camera.rotationPitch = savedPitch;
        camera.prevRotationPitch = savedPrevPitch;
    }

    private void prepareScoreboardMove(ScaledResolution resolution) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (RENDER_SCOREBOARD == null || !GuiIngameForge.renderObjective || !(minecraft.ingameGUI instanceof GuiIngameForge) || minecraft.theWorld == null || minecraft.thePlayer == null || !map.isRunning()) {
            return;
        }

        Scoreboard scoreboard = minecraft.theWorld.getScoreboard();
        ScoreObjective objective = scoreboard.func_96539_a(1);
        if (objective == null || scoreboard.func_96534_i(objective).size() > 15) {
            return;
        }

        int entries = scoreboard.func_96534_i(objective).size();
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
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.world.isRemote) {
            attachWorldListener(event.world);
        }
    }

    private void attachWorldListener(World world) {
        if (world == null || !map.isRunning() || listenedWorld.get() == world) {
            return;
        }
        listenedWorld = new WeakReference<>(world);
        world.addWorldAccess(map.getWorldUpdateListener());
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        VoxelConstants.onRenderWaypoints(event.partialTicks);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onChatReceived(ClientChatReceivedEvent event) {
        if (event.message != null) {
            event.message = VoxelConstants.getModifiedChatMessage(event.message);
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        CursorTypes.beginFrame();
        CursorTypes.endFrame();
        if (event.gui instanceof GuiScreenMinimap minimapScreen) {
            minimapScreen.added();
        }
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.gui instanceof GuiScreenAddServer) {
            int buttonWidth = 120;
            int x = event.gui.width - buttonWidth - 8;
            int y = event.gui.height - 28;
            event.buttonList.add(new GuiButton(ALIAS_BUTTON_ID, x, y, buttonWidth, 20, I18n.format("voxelmap.alias.editButton")));
        }
        ForgePackRegistrar.onInitGui(event.gui);
    }

    @SubscribeEvent
    public void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.gui instanceof GuiScreenAddServer screen && event.button.id == ALIAS_BUTTON_ID) {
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
        registerPending = !event.isLocal && !"MODDED".equals(event.connectionType);
        Legacy.addScheduledTask(() -> {
            map.ensureInitialized();
            map.onConfigurationInit();
            map.onJoinServer();
        });
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        registerPending = false;
        Legacy.addScheduledTask(map::onDisconnect);
    }
}
