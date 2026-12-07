package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.util.DimensionScale;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.gui.GuiAddWaypoint;
import com.mamiyaotaru.voxelmap.gui.GuiMinimapOptions;
import com.mamiyaotaru.voxelmap.gui.GuiSubworldsSelect;
import com.mamiyaotaru.voxelmap.gui.GuiWaypoints;
import com.mamiyaotaru.voxelmap.gui.IGuiWaypoints;
import com.mamiyaotaru.voxelmap.gui.overridden.EnumOptionsMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.MenuStyle;
import com.mamiyaotaru.voxelmap.gui.overridden.Popup;
import com.mamiyaotaru.voxelmap.gui.overridden.PopupGuiButton;
import com.mamiyaotaru.voxelmap.gui.overridden.PopupGuiScreen;
import com.mamiyaotaru.voxelmap.interfaces.AbstractMapData;
import com.mamiyaotaru.voxelmap.map3d.Map3DAutotest;
import com.mamiyaotaru.voxelmap.map3d.ObliqueMapView;
import com.mamiyaotaru.voxelmap.overlay.OverlayCategory;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.overlay.OverlayMarker;
import com.mamiyaotaru.voxelmap.overlay.OverlayRegion;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import com.mamiyaotaru.voxelmap.util.BackgroundImageInfo;
import com.mamiyaotaru.voxelmap.util.BiomeMapData;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import com.mamiyaotaru.voxelmap.util.EasingUtils;
import com.mamiyaotaru.voxelmap.util.GameVariableAccessShim;
import com.mamiyaotaru.voxelmap.util.ImageUtils;
import com.mamiyaotaru.voxelmap.util.MessageUtils;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import com.mamiyaotaru.voxelmap.util.Waypoint;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.awt.image.BufferedImage;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;
import net.minecraft.core.ClientAsset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.border.WorldBorder;
import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;

public class GuiPersistentMap extends PopupGuiScreen implements IGuiWaypoints {
    private final Random generator = new Random();
    private final PersistentMap persistentMap;
    private final WaypointManager waypointManager;
    private final MapSettingsManager mapOptions;
    private final PersistentMapSettingsManager options;
    protected String worldNameDisplay = "";
    protected int worldNameDisplayLength;
    protected int maxWorldNameDisplayLength;
    private String subworldName = "";
    private SpriteIconButton buttonMultiworld;
    private int top;
    private int bottom;
    private boolean oldNorth;
    private boolean lastStill;
    private boolean editingCoordinates;
    private boolean lastEditingCoordinates;
    private EditBox coordinates;
    int centerX;
    int centerY;
    float mapCenterX;
    float mapCenterZ;
    float deltaX;
    float deltaY;
    float deltaXonRelease;
    float deltaYonRelease;
    long timeOfRelease;
    boolean mouseCursorShown = true;
    long timeAtLastTick;
    long timeOfLastKBInput;
    long timeOfLastMouseInput;
    float lastMouseX;
    float lastMouseY;
    protected int mouseX;
    protected int mouseY;
    boolean leftMouseButtonDown;
    float zoom;
    float zoomStart;
    float zoomGoal;
    long timeOfZoom;
    float zoomDirectX;
    float zoomDirectY;
    private float scScale = 1.0F;
    private float guiToMap = 2.0F;
    private float mapToGui = 0.5F;
    private float mouseDirectToMap = 1.0F;
    private float guiToDirectMouse = 2.0F;
    private static Identifier skinSource;
    private static boolean requestingSkin;
    private boolean closed;
    private CachedRegion[] regions = new CachedRegion[0];
    private WorldMapLod worldMapLod;
    BackgroundImageInfo backGroundImageInfo;
    private final BiomeMapData biomeMapData = new BiomeMapData(760, 360);
    private float mapPixelsX;
    private float mapPixelsY;
    private final Object closedLock = new Object();
    int sideMargin = 10;
    int buttonCount = 3;
    int buttonSeparation = 4;
    int buttonWidth = 66;
    public boolean editClicked;
    public boolean deleteClicked;
    public boolean addClicked;
    Waypoint newWaypoint;
    Waypoint selectedWaypoint;
    Waypoint hoverdWaypoint;
    private static boolean overlaySidebarOpen;
    private final List<AbstractWidget> categoryButtons = new ArrayList<>();
    private final List<SpriteIconButton> toolbar = new ArrayList<>();
    private SpriteIconButton buttonOverlays;
    private SpriteIconButton buttonCave;
    private SpriteIconButton button3d;
    private SpriteIconButton buttonGrid;
    private SpriteIconButton buttonExport;
    private WorldMapExportPanel exportPanel;
    private WorldMapExportPanel markingPanel;
    private final FloatArrayList markPoints = new FloatArrayList();
    private boolean markRect;
    private boolean markDrawing;
    private SpriteIconButton buttonRotateLeft;
    private SpriteIconButton buttonRotateRight;
    private ObliqueMapView view3d;
    private int quarterTurns;
    private boolean lastCave3d;
    private int lastCaveY3d;
    private AbstractSliderButton caveSlider;
    private int toolbarBottom;
    private int layersPanelBottom;
    private int categoryCount = -1;
    private OverlayRegion hoveredRegion;
    private String lastSearch = "";
    private int searchIndex;
    private float[] measureStart;
    private boolean playerHovered;
    private boolean playerSelected;
    private static boolean caveView;
    private static int caveY = Integer.MIN_VALUE;
    private final CaveSlice caveSlice = new CaveSlice();
    private PopupGuiButton buttonWaypoints;
    private final Minecraft minecraft = Minecraft.getInstance();
    private final Identifier voxelmapSkinLocation = Identifier.fromNamespaceAndPath(VoxelConstants.MOD_ID, "persistentmap/playerskin");
    private final Identifier crosshairResource = Identifier.parse("textures/gui/sprites/hud/crosshair.png");
    private boolean currentDragging;
    private boolean keySprintPressed;
    private boolean keyUpPressed;
    private boolean keyDownPressed;
    private boolean keyLeftPressed;
    private boolean keyRightPressed;
    private static final int ICON_WIDTH = 16;
    private static final int CHROME_MARGIN = 4;
    private static final int LABEL_HEIGHT = 16;
    private static final int COMPASS_SIZE = 36;
    private static final int TOOLBAR_Y = 24;
    private static final int COORDINATES_WIDTH = 140;
    private int labelCursorX;
    private int labelCursorZ;
    private int buttonsX;
    private int buttonsY;
    private int buttonsWidth;
    private static final int ICON_HEIGHT = 16;

    public GuiPersistentMap(Screen parent) {
        this.lastScreen = parent;

        this.waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
        mapOptions = VoxelConstants.getVoxelMapInstance().getMapOptions();
        this.persistentMap = VoxelConstants.getVoxelMapInstance().getPersistentMap();
        this.options = VoxelConstants.getVoxelMapInstance().getPersistentMapOptions();
        this.zoom = this.options.zoom;
        this.zoomStart = this.options.zoom;
        this.zoomGoal = this.options.zoom;
        this.getSkin();

    }

    private void getSkin() {
        ClientAsset.Texture body = VoxelConstants.getPlayer().getSkin().body();
        Identifier source = body.texturePath();
        if (source.equals(skinSource) || requestingSkin) {
            return;
        }
        BufferedImage skinImage = ImageUtils.createBufferedImageFromIdentifier(source);
        if (skinImage != null) {
            this.createSkinTexture(skinImage, source);
            return;
        }

        requestingSkin = true;
        if (body instanceof ClientAsset.DownloadedTexture downloaded) {
            CompletableFuture.supplyAsync(() -> {
                try {
                    return ImageIO.read(URI.create(downloaded.url()).toURL());
                } catch (IOException | IllegalArgumentException e) {
                    return null;
                }
            }, Util.ioPool()).thenAcceptAsync(image -> this.skinLoaded(image, source), minecraft);
            return;
        }
        RenderUtils.readTextureContentsToBufferedImage(minecraft.getTextureManager().getTexture(source).textureView().texture(), image -> this.skinLoaded(image, source));
    }

    private void skinLoaded(BufferedImage image, Identifier source) {
        requestingSkin = false;
        if (image != null) {
            this.createSkinTexture(image, source);
            return;
        }
        Identifier fallback = DefaultPlayerSkin.get(VoxelConstants.getPlayer().getUUID()).body().texturePath();
        BufferedImage fallbackImage = fallback.equals(skinSource) ? null : ImageUtils.createBufferedImageFromIdentifier(fallback);
        if (fallbackImage != null) {
            this.createSkinTexture(fallbackImage, fallback);
        } else if (VoxelConstants.DEBUG) {
            VoxelConstants.getLogger().warn("Got no player skin!");
        }
    }

    private void createSkinTexture(BufferedImage skinImage, Identifier source) {
        skinSource = source;

        boolean showHat = VoxelConstants.getPlayer().isModelPartShown(PlayerModelPart.HAT);
        if (showHat) {
            skinImage = ImageUtils.addImages(ImageUtils.loadImage(skinImage, 8, 8, 8, 8), ImageUtils.loadImage(skinImage, 40, 8, 8, 8), 0.0F, 0.0F, 8, 8);
        } else {
            skinImage = ImageUtils.loadImage(skinImage, 8, 8, 8, 8);
        }

        float scale = skinImage.getWidth() / 8.0F;
        skinImage = ImageUtils.fillOutline(ImageUtils.pad(ImageUtils.scaleImage(skinImage, 2.0F / scale)), true, 1);

        ConfiguredDynamicTexture texture = new ConfiguredDynamicTexture(() -> "Voxelmap player", ImageUtils.nativeImageFromBufferedImage(skinImage));
        texture.setSampler(RenderUtils.getSampler(true, false));
        texture.register(voxelmapSkinLocation);
    }

    @Override
    public void init() {
        String coordinateValue = this.coordinates == null ? "" : this.coordinates.getValue();

        this.oldNorth = mapOptions.oldNorth;
        this.centerAt(this.options.mapX, this.options.mapZ);
        if (minecraft.gui.screen() == this) {
            this.closed = false;
        }

        this.buildWorldName();
        this.leftMouseButtonDown = false;
        this.sideMargin = CHROME_MARGIN + 4;
        this.buttonCount = 3;
        this.buttonSeparation = 2;
        Component waypointsLabel = Component.translatable("options.minimap.waypoints");
        Component optionsLabel = Component.translatable("menu.options");
        Component closeLabel = Component.translatable("worldmap.close");
        this.buttonWidth = Math.max(40, Math.max(this.getFont().width(waypointsLabel), Math.max(this.getFont().width(optionsLabel), this.getFont().width(closeLabel))) + 10);
        this.buttonsWidth = this.buttonWidth * this.buttonCount + this.buttonSeparation * (this.buttonCount - 1);
        this.buttonsX = this.getWidth() - CHROME_MARGIN - this.buttonsWidth;
        this.buttonsY = this.getHeight() - CHROME_MARGIN - 20;
        int buttonX = this.buttonsX;
        this.buttonWaypoints = new PopupGuiButton(buttonX, this.buttonsY, this.buttonWidth, 20, waypointsLabel, button -> minecraft.gui.setScreen(new GuiWaypoints(this)), this);
        this.addRenderableWidget(this.buttonWaypoints);
        buttonX += this.buttonWidth + this.buttonSeparation;
        this.addRenderableWidget(new PopupGuiButton(buttonX, this.buttonsY, this.buttonWidth, 20, optionsLabel, button -> minecraft.gui.setScreen(new GuiMinimapOptions(this, "general")), this));
        buttonX += this.buttonWidth + this.buttonSeparation;
        this.addRenderableWidget(new PopupGuiButton(buttonX, this.buttonsY, this.buttonWidth, 20, closeLabel, button -> this.onClose(), this));

        this.toolbar.clear();
        this.buttonOverlays = this.toolButton("worldmap.layers", "worldmap/layers", 16, button -> {
            overlaySidebarOpen = !overlaySidebarOpen;
            this.rebuildCategoryButtons();
        });
        this.buttonCave = this.toolButton("worldmap.cave", "worldmap/cave", 16, button -> {
            setCaveView(!caveView, GameVariableAccessShim.yCoord());
            this.rebuildCategoryButtons();
        });
        this.button3d = this.toolButton("worldmap.3d.title", "worldmap/3d", 16, button -> {
            this.options.worldmap3d = !this.options.worldmap3d;
            MapSettingsManager.instance.saveAll();
        });
        this.buttonRotateLeft = this.toolButton("worldmap.3d.rotateLeft", "worldmap/rotate_left", 16, button -> this.rotate3d(1));
        this.buttonRotateRight = this.toolButton("worldmap.3d.rotateRight", "worldmap/rotate_right", 16, button -> this.rotate3d(-1));
        this.buttonGrid = this.toolButton("options.voxelmap.worldmap.grid", "worldmap/grid", 16, button -> {
            this.options.toggleBooleanValue(EnumOptionsMinimap.SHOW_WORLDMAP_GRID);
            MapSettingsManager.instance.saveAll();
        });
        this.buttonExport = this.toolButton("worldmap.export", "worldmap/export", 16, button -> this.openExportPanel());
        this.exportPanel = null;
        this.markingPanel = null;
        this.buttonMultiworld = null;
        if (!minecraft.hasSingleplayerServer() && !VoxelConstants.getVoxelMapInstance().getWaypointManager().receivedAutoSubworldName()) {
            this.buttonMultiworld = this.toolButton(VoxelConstants.isRealmServer() ? "menu.online" : "options.worldmap.multiworld", "minecraft:icon/language", 15, button -> minecraft.gui.setScreen(new GuiSubworldsSelect(this)));
        }
        this.categoryCount = -1;
        this.coordinates = new EditBox(this.getFont(), CHROME_MARGIN, CHROME_MARGIN, COORDINATES_WIDTH, LABEL_HEIGHT, Component.empty());
        this.coordinates.setValue(coordinateValue);
        if (this.editingCoordinates) {
            this.coordinates.setFocused(true);
            this.coordinates.setTextColor(this.isAcceptable(coordinateValue) ? 0xFFFFFFFF : 0xFFFF0000);
        }
        this.top = 0;
        this.bottom = this.getHeight();
        this.layoutToolbar();
        this.centerX = this.getWidth() / 2;
        this.centerY = (this.bottom - this.top) / 2;
        this.scScale = (float) minecraft.getWindow().getGuiScale();
        this.mapPixelsX = minecraft.getWindow().getWidth();
        this.mapPixelsY = minecraft.getWindow().getHeight();
        this.persistentMap.setLightMapArray(VoxelConstants.getVoxelMapInstance().getMap().getLightmapArray());
        this.lastStill = false;
        this.timeAtLastTick = System.currentTimeMillis();
    }

    @Override
    public void added() {
        currentDragging = false;
        super.added();
    }

    private boolean caveViewActive() {
        return caveView && mapOptions.caveViewAllowed && mapOptions.map3dAllowed;
    }

    public static boolean caveViewAllowed() {
        MapSettingsManager options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        return options.caveViewAllowed && options.map3dAllowed;
    }

    public static boolean isCaveView() {
        return caveView && caveViewAllowed();
    }

    public static void setCaveView(boolean enabled, int defaultY) {
        caveView = enabled;
        if (caveY == Integer.MIN_VALUE) {
            caveY = defaultY;
        }
    }

    public static int caveY() {
        return caveY;
    }

    public static void setCaveY(int y) {
        caveY = y;
    }

    private SpriteIconButton toolButton(String key, String sprite, int size, Button.OnPress onPress) {
        Identifier id = sprite.contains(":") ? Identifier.parse(sprite) : Identifier.fromNamespaceAndPath(VoxelConstants.MOD_ID, sprite);
        SpriteIconButton button = SpriteIconButton.builder(Component.translatable(key), onPress, true).sprite(id, size, size).size(20, 20).withTootip().build();
        this.toolbar.add(button);
        return this.addRenderableWidget(button);
    }

    private void layoutToolbar() {
        boolean allowed = mapOptions.worldmapAllowed;
        this.buttonOverlays.setVisible(allowed && (mapOptions.regionsShown() || mapOptions.markersShown()) && !OverlayManager.visibleCategoryList().isEmpty());
        this.buttonCave.setVisible(allowed && caveViewAllowed());
        this.button3d.setVisible(allowed && mapOptions.map3dAllowed);
        this.buttonRotateLeft.setVisible(this.is3d());
        this.buttonRotateRight.setVisible(this.is3d());
        this.buttonGrid.setVisible(allowed && !this.is3d());
        this.buttonExport.setVisible(allowed && !this.is3d());
        int y = TOOLBAR_Y;
        for (SpriteIconButton button : this.toolbar) {
            if (button.isVisible()) {
                button.setPosition(4, y);
                y += 22;
            }
        }
        this.toolbarBottom = y;
    }

    private boolean is3d() {
        return this.options.worldmap3d && mapOptions.map3dAllowed && mapOptions.worldmapAllowed;
    }

    private void rotate3d(int quarterTurns) {
        if (this.view3d != null) {
            this.view3d.rotate(quarterTurns);
            this.quarterTurns = this.view3d.getQuarterTurns();
        }
    }

    private void sync3d() {
        if (!this.is3d()) {
            this.close3d();
            return;
        }
        if (this.view3d == null) {
            this.view3d = new ObliqueMapView(this.worldCenterX(), this.worldCenterZ());
            this.view3d.setZoom(this.zoomGoal);
            this.view3d.rotate(this.quarterTurns);
            this.lastCave3d = isCaveView();
            this.lastCaveY3d = caveY;
        }
        if (this.lastCave3d != isCaveView() || this.lastCaveY3d != caveY) {
            this.lastCave3d = isCaveView();
            this.lastCaveY3d = caveY;
            this.view3d.refresh();
        }
        this.setWorldCenter((float) this.view3d.getCenterX(), (float) this.view3d.getCenterZ());
        this.zoom = this.zoomStart = this.zoomGoal = this.view3d.getZoom();
    }

    private void close3d() {
        if (this.view3d != null) {
            this.view3d.close();
            this.view3d = null;
        }
    }

    private float worldCenterX() {
        return this.oldNorth ? this.mapCenterZ : this.mapCenterX;
    }

    private float worldCenterZ() {
        return this.oldNorth ? -this.mapCenterX : this.mapCenterZ;
    }

    private void setWorldCenter(float x, float z) {
        this.mapCenterX = this.oldNorth ? -z : x;
        this.mapCenterZ = this.oldNorth ? x : z;
    }

    private float[] cursorWorld(double directX, double directY) {
        if (this.view3d != null) {
            Vector3d world = this.view3d.pick(directX / this.scScale, directY / this.scScale);
            return new float[] { (float) world.x, (float) world.z, (float) world.y };
        }
        float cursorX = (float) directX;
        float cursorY = (float) directY - this.top * this.guiToDirectMouse;
        if (this.oldNorth) {
            return new float[] { cursorY * this.mouseDirectToMap + (this.mapCenterZ - this.centerY * this.guiToMap), -(cursorX * this.mouseDirectToMap + (this.mapCenterX - this.centerX * this.guiToMap)) };
        }
        return new float[] { cursorX * this.mouseDirectToMap + (this.mapCenterX - this.centerX * this.guiToMap), cursorY * this.mouseDirectToMap + (this.mapCenterZ - this.centerY * this.guiToMap) };
    }

    private boolean overUi(double x, double y) {
        if (this.exportPanel != null) {
            return true;
        }
        if (x < 26 && y >= TOOLBAR_Y - 2 && y < this.toolbarBottom) {
            return true;
        }
        if (y >= CHROME_MARGIN && y < CHROME_MARGIN + LABEL_HEIGHT && (x >= CHROME_MARGIN && x < CHROME_MARGIN + this.topLeftLabelWidth() || x >= this.worldNameX() && x < this.getWidth() - CHROME_MARGIN)) {
            return true;
        }
        if (x >= this.buttonsX && x < this.buttonsX + this.buttonsWidth && y >= this.buttonsY && y < this.buttonsY + 20) {
            return true;
        }
        if (this.view3d != null && x >= this.getWidth() - CHROME_MARGIN - COMPASS_SIZE && x < this.getWidth() - CHROME_MARGIN && y >= this.compassY() && y < this.compassY() + COMPASS_SIZE) {
            return true;
        }
        if (overlaySidebarOpen && this.layersPanelBottom > 0 && x >= 24 && x < 156 && y < this.layersPanelBottom + 2) {
            return true;
        }
        return this.caveSlider != null && x >= 24 && x < 156 && y >= this.caveSlider.getY() - 4 && y < this.caveSlider.getY() + 24;
    }

    private int compassY() {
        return CHROME_MARGIN + LABEL_HEIGHT + 4;
    }

    private int topLeftLabelWidth() {
        if (!mapOptions.worldmapAllowed) {
            return this.getFont().width(Component.translatable("worldmap.disabled")) + 8;
        }
        if (!this.options.showCoordinates) {
            return 0;
        }
        if (this.editingCoordinates) {
            return COORDINATES_WIDTH;
        }
        return this.sideMargin - CHROME_MARGIN + this.coordinateZOffset() + this.getFont().width(this.coordinateZText()) + 4;
    }

    private String coordinateXText() {
        return "X: " + this.labelCursorX;
    }

    private String coordinateZText() {
        return "Z: " + this.labelCursorZ;
    }

    private int coordinateZOffset() {
        return this.getFont().width(this.coordinateXText()) + 10;
    }

    private int worldNameX() {
        return mapOptions.worldmapAllowed ? this.getWidth() - CHROME_MARGIN - this.worldNameDisplayLength - 8 : this.getWidth();
    }

    private void rebuildCategoryButtons() {
        for (AbstractWidget button : this.categoryButtons) {
            this.removeWidget(button);
        }
        this.categoryButtons.clear();
        this.caveSlider = null;
        this.layersPanelBottom = 0;
        List<OverlayCategory> categories = OverlayManager.visibleCategoryList();
        this.categoryCount = categories.size();
        if (overlaySidebarOpen && this.buttonOverlays.isVisible()) {
            int y = TOOLBAR_Y + 3;
            for (OverlayCategory category : categories) {
                if (y + 20 > this.bottom - 4) {
                    break;
                }
                String id = category.id();
                Button button = Button.builder(categoryLabel(category), b -> {
                    OverlayManager.setVisible(id, !OverlayManager.isVisible(id));
                    b.setMessage(categoryLabel(category));
                }).bounds(31, y, 120, 20).build();
                this.categoryButtons.add(button);
                this.addRenderableWidget(button);
                y += 22;
            }
            if (!this.categoryButtons.isEmpty()) {
                this.layersPanelBottom = y + 1;
            }
        }
        if (this.caveViewActive() && this.buttonCave.isVisible()) {
            int minY = minecraft.level.getMinY();
            int maxY = minecraft.level.getMaxY();
            int y = Math.max(this.buttonCave.getY(), this.layersPanelBottom + 7);
            this.caveSlider = new AbstractSliderButton(31, y, 120, 20, Component.empty(), (caveY - minY) / (double) (maxY - minY)) {
                {
                    this.updateMessage();
                }

                @Override
                protected void updateMessage() {
                    this.setMessage(Component.literal("Y: " + caveY));
                }

                @Override
                protected void applyValue() {
                    caveY = minY + (int) Math.round(this.value * (maxY - minY));
                }
            };
            this.caveSlider.setTooltip(Tooltip.create(Component.translatable("worldmap.cave.sliderHint")));
            this.categoryButtons.add(this.caveSlider);
            this.addRenderableWidget(this.caveSlider);
        }
    }

    private static Component categoryLabel(OverlayCategory category) {
        Component name = category.id().isEmpty() ? Component.translatable("worldmap.overlays.uncategorized") : Component.literal(category.name());
        boolean visible = OverlayManager.isVisible(category.id());
        return Component.empty().append(Component.literal(visible ? "\u2714 " : "\u2718 ").withStyle(visible ? ChatFormatting.GREEN : ChatFormatting.GRAY)).append(name);
    }

    private WorldMapOverlays.View overlayView() {
        return new WorldMapOverlays.View(this.oldNorth, this.mapCenterX, this.mapCenterZ, this.view3d != null ? (float) this.view3d.guiPerBlock() : this.mapToGui, this.centerX, this.top + this.centerY, this.top, this.bottom, this.getWidth(), this.view3d);
    }

    private void centerAt(int x, int z) {
        if (this.oldNorth) {
            this.mapCenterX = (-z);
            this.mapCenterZ = x;
        } else {
            this.mapCenterX = x;
            this.mapCenterZ = z;
        }
        if (this.view3d != null) {
            this.view3d.setCenter(x, z);
        }
    }

    private void buildWorldName() {
        String displayName = mapOptions.serverWorldDisplayName;
        if (displayName != null && !displayName.isBlank()) {
            this.subworldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(true);
            this.worldNameDisplay = "§r" + displayName;
            this.worldNameDisplayLength = this.getFont().width(this.worldNameDisplay);
            return;
        }

        final AtomicReference<String> worldName = new AtomicReference<>();

        VoxelConstants.getIntegratedServer().ifPresentOrElse(integratedServer -> {
            worldName.set(integratedServer.getWorldData().getLevelName());

            if (worldName.get() == null || worldName.get().isBlank()) {
                worldName.set("Singleplayer World");
            }
        }, () -> {
            ServerData info = minecraft.getCurrentServer();

            if (info != null) {
                worldName.set(info.name);
            }
            if (worldName.get() == null || worldName.get().isBlank()) {
                worldName.set("Multiplayer Server");
            }
            if (VoxelConstants.isRealmServer()) {
                worldName.set("Realms");
            }
        });

        StringBuilder worldNameBuilder = (new StringBuilder("§r")).append(worldName.get());
        String subworldName = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(true);
        this.subworldName = subworldName;
        if ((subworldName == null || subworldName.isEmpty()) && VoxelConstants.getVoxelMapInstance().getWaypointManager().isMultiworld()) {
            subworldName = "???";
        }

        if (subworldName != null && !subworldName.isEmpty()) {
            worldNameBuilder.append(" - ").append(subworldName);
        }

        this.worldNameDisplay = worldNameBuilder.toString();
        this.worldNameDisplayLength = this.getFont().width(this.worldNameDisplay);

        for (this.maxWorldNameDisplayLength = this.getWidth() - CHROME_MARGIN * 4 - COORDINATES_WIDTH - 16; this.worldNameDisplayLength > this.maxWorldNameDisplayLength
                && worldName.get().length() > 5; this.worldNameDisplayLength = this.getFont().width(this.worldNameDisplay)) {
            worldName.set(worldName.get().substring(0, worldName.get().length() - 1));
            worldNameBuilder = new StringBuilder(worldName.get());
            worldNameBuilder.append("...");
            if (subworldName != null && !subworldName.isEmpty()) {
                worldNameBuilder.append(" - ").append(subworldName);
            }

            this.worldNameDisplay = worldNameBuilder.toString();
        }

        if (subworldName != null && !subworldName.isEmpty()) {
            while (this.worldNameDisplayLength > this.maxWorldNameDisplayLength && subworldName.length() > 5) {
                worldNameBuilder = new StringBuilder(worldName.get());
                worldNameBuilder.append("...");
                subworldName = subworldName.substring(0, subworldName.length() - 1);
                worldNameBuilder.append(" - ").append(subworldName);
                this.worldNameDisplay = worldNameBuilder.toString();
                this.worldNameDisplayLength = this.getFont().width(this.worldNameDisplay);
            }
        }

    }

    private float bindZoom(float zoom) {
        zoom = Math.max(this.options.minZoom, zoom);
        return Math.min(this.options.maxZoom, zoom);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double amount) {
        if (this.exportPanel != null) {
            return true;
        }
        this.timeOfLastMouseInput = System.currentTimeMillis();
        this.switchToMouseInput();
        float mouseDirectX = (float) getRawMouseX();
        float mouseDirectY = (float) getRawMouseY();
        if (this.view3d != null) {
            this.view3d.zoomAt(mouseX, mouseY, Math.signum(amount));
            return true;
        }
        if (amount != 0.0) {
            if (amount > 0.0) {
                this.zoomGoal *= 1.26F;
            } else if (amount < 0.0) {
                this.zoomGoal /= 1.26F;
            }

            this.zoomStart = this.zoom;
            this.zoomGoal = this.bindZoom(this.zoomGoal);
            this.timeOfZoom = System.currentTimeMillis();
            this.zoomDirectX = mouseDirectX;
            this.zoomDirectY = mouseDirectY;
        }

        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        currentDragging = false;
        if (this.markingPanel != null) {
            if (this.markDrawing && mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                this.addMarkPoint(true);
                this.finishMark();
            }
            return true;
        }
        if (this.exportPanel != null) {
            this.exportPanel.mouseReleased(mouseButtonEvent);
            return true;
        }

        selectedWaypoint = getHoveredWaypoint();
        this.playerSelected = selectedWaypoint == null && this.playerHovered;
        if (mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_RIGHT && !this.overUi(mouseButtonEvent.x(), mouseButtonEvent.y()) && (selectedWaypoint != null || (mouseY > this.top && mouseY < this.bottom))) {
            this.timeOfLastKBInput = 0L;
            int mouseDirectX = (int) getRawMouseX();
            int mouseDirectY = (int) getRawMouseY();
            if (mapOptions.worldmapAllowed) {
                this.createPopup((int) mouseButtonEvent.x(), (int) mouseButtonEvent.y(), mouseDirectX, mouseDirectY);
            }
        }

        return super.mouseReleased(mouseButtonEvent);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleClick) {
        if (this.markingPanel != null) {
            if (mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                this.markRect = !mouseButtonEvent.hasShiftDown();
                this.markPoints.clear();
                this.markDrawing = true;
                this.addMarkPoint(true);
            } else {
                currentDragging = true;
            }
            return true;
        }
        if (this.exportPanel != null) {
            WorldMapExportPanel panel = this.exportPanel;
            if (!panel.mouseClicked(mouseButtonEvent, doubleClick)) {
                panel.setFocused(null);
            }
            return true;
        }
        if (this.popupOpen()) {
            this.coordinates.setFocused(this.coordinates.mouseClicked(mouseButtonEvent, doubleClick) && this.topLeftLabelWidth() > 0 && mapOptions.worldmapAllowed);
            this.editingCoordinates = this.coordinates.isFocused();
            if (this.editingCoordinates && !this.lastEditingCoordinates) {
                int x;
                int z;
                if (this.oldNorth) {
                    x = (int) Math.floor(this.mapCenterZ);
                    z = -((int) Math.floor(this.mapCenterX));
                } else {
                    x = (int) Math.floor(this.mapCenterX);
                    z = (int) Math.floor(this.mapCenterZ);
                }

                this.coordinates.setValue(x + ", " + z);
                this.coordinates.setTextColor(0xFFFFFFFF);
            }

            this.lastEditingCoordinates = this.editingCoordinates;
        }
        if (mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT && !this.overUi(mouseButtonEvent.x(), mouseButtonEvent.y())) {
            currentDragging = true;
        }
        return super.mouseClicked(mouseButtonEvent, doubleClick) || mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double dx, double dy) {
        if (this.markingPanel != null) {
            if (this.markDrawing && mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                this.addMarkPoint(false);
            }
            return true;
        }
        if (this.exportPanel != null) {
            return this.exportPanel.mouseDragged(mouseButtonEvent, dx, dy);
        }
        if (this.view3d != null && this.currentDragging && mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT && this.popupOpen()) {
            this.view3d.pan(dx, dy);
            return true;
        }
        return super.mouseDragged(mouseButtonEvent, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (this.markingPanel != null && keyEvent.key() == InputConstants.KEY_ESCAPE) {
            currentDragging = false;
            this.markDrawing = false;
            this.markPoints.clear();
            this.markingPanel.refreshVisible(this.visibleBounds());
            this.exportPanel = this.markingPanel;
            this.markingPanel = null;
            return true;
        }
        if (this.exportPanel != null) {
            if (keyEvent.key() == InputConstants.KEY_ESCAPE) {
                MapSettingsManager.instance.saveAll();
                this.exportPanel = null;
            } else {
                this.exportPanel.keyPressed(keyEvent);
            }
            return true;
        }
        if (this.editingCoordinates && keyEvent.key() == InputConstants.KEY_ESCAPE) {
            this.coordinates.setFocused(false);
            this.editingCoordinates = false;
            this.lastEditingCoordinates = false;
            return true;
        }
        if (this.caveViewActive() && !this.editingCoordinates && (keyEvent.key() == InputConstants.KEY_PAGEUP || keyEvent.key() == InputConstants.KEY_PAGEDOWN)) {
            int step = keyEvent.hasShiftDown() ? 8 : 1;
            caveY = Math.clamp(caveY + (keyEvent.key() == InputConstants.KEY_PAGEUP ? step : -step), minecraft.level.getMinY(), minecraft.level.getMaxY());
            this.rebuildCategoryButtons();
            return true;
        }
        if (this.view3d != null && !this.editingCoordinates && (keyEvent.key() == InputConstants.KEY_Q || keyEvent.key() == InputConstants.KEY_E)) {
            this.rotate3d(keyEvent.key() == InputConstants.KEY_Q ? 1 : -1);
            return true;
        }
        if (this.view3d != null && !this.editingCoordinates && (minecraft.options.keyJump.matches(keyEvent) || minecraft.options.keyShift.matches(keyEvent))) {
            this.view3d.zoomAt(this.centerX, this.top + this.centerY, minecraft.options.keyJump.matches(keyEvent) ? -1 : 1);
            this.switchToKeyboardInput();
        } else if (!this.editingCoordinates && (minecraft.options.keyJump.matches(keyEvent) || minecraft.options.keyShift.matches(keyEvent))) {
            if (minecraft.options.keyJump.matches(keyEvent)) {
                this.zoomGoal /= 1.26F;
            }

            if (minecraft.options.keyShift.matches(keyEvent)) {
                this.zoomGoal *= 1.26F;
            }

            this.zoomStart = this.zoom;
            this.zoomGoal = this.bindZoom(this.zoomGoal);
            this.timeOfZoom = System.currentTimeMillis();
            this.zoomDirectX = (minecraft.getWindow().getWidth() / 2f);
            this.zoomDirectY = (minecraft.getWindow().getHeight() - minecraft.getWindow().getHeight() / 2f);
            this.switchToKeyboardInput();
        }

        this.clearPopups();
        if (this.editingCoordinates) {
            this.coordinates.keyPressed(keyEvent);
            boolean isGood = this.isAcceptable(this.coordinates.getValue()) || !this.searchTargets(this.coordinates.getValue()).isEmpty();
            this.coordinates.setTextColor(isGood ? 0xFFFFFFFF : 0xFFFF0000);
            if ((keyEvent.key() == InputConstants.KEY_RETURN || keyEvent.key() == InputConstants.KEY_NUMPADENTER) && this.coordinates.isFocused() && isGood) {
                this.submitCoordinates();
            }

            if (keyEvent.key() == InputConstants.KEY_TAB && this.coordinates.isFocused()) {
                this.editingCoordinates = false;
                this.lastEditingCoordinates = false;
                this.switchToKeyboardInput();
            }
        }

        if (VoxelConstants.getVoxelMapInstance().getMapOptions().keyBindMenu.matches(keyEvent)) {
            keyEvent = new KeyEvent(InputConstants.KEY_ESCAPE, -1, -1, false);
        }

        keySprintPressed = minecraft.options.keySprint.matches(keyEvent) || keySprintPressed;
        keyUpPressed = minecraft.options.keyUp.matches(keyEvent) || keyUpPressed;
        keyDownPressed = minecraft.options.keyDown.matches(keyEvent) || keyDownPressed;
        keyLeftPressed = minecraft.options.keyLeft.matches(keyEvent) || keyLeftPressed;
        keyRightPressed = minecraft.options.keyRight.matches(keyEvent) || keyRightPressed;

        return super.keyPressed(keyEvent);
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        keySprintPressed = !minecraft.options.keySprint.matches(keyEvent) && keySprintPressed;
        keyUpPressed = !minecraft.options.keyUp.matches(keyEvent) && keyUpPressed;
        keyDownPressed = !minecraft.options.keyDown.matches(keyEvent) && keyDownPressed;
        keyLeftPressed = !minecraft.options.keyLeft.matches(keyEvent) && keyLeftPressed;
        keyRightPressed = !minecraft.options.keyRight.matches(keyEvent) && keyRightPressed;

        return super.keyReleased(keyEvent);
    }

    @Override
    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.exportPanel != null) {
            return this.exportPanel.charTyped(characterEvent);
        }
        this.clearPopups();
        if (this.editingCoordinates) {
            this.coordinates.charTyped(characterEvent);
            boolean isGood = this.isAcceptable(this.coordinates.getValue()) || !this.searchTargets(this.coordinates.getValue()).isEmpty();
            this.coordinates.setTextColor(isGood ? 0xFFFFFFFF : 0xFFFF0000);
            if (characterEvent.codepoint() == '\r' && this.coordinates.isFocused() && isGood) {
                this.submitCoordinates();
            }
        }

        return super.charTyped(characterEvent);
    }

    private int[] visibleBounds() {
        float[] a = this.cursorWorld(0, 0);
        float[] b = this.cursorWorld(minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
        return new int[] { (int) Math.floor(Math.min(a[0], b[0])), (int) Math.floor(Math.min(a[1], b[1])), (int) Math.ceil(Math.max(a[0], b[0])) - 1, (int) Math.ceil(Math.max(a[1], b[1])) - 1 };
    }

    private void openExportPanel() {
        if (this.is3d()) {
            return;
        }
        int[] visible = this.visibleBounds();
        String[] files = this.exportCacheDir().list();
        int[] explored = files == null ? null : WorldMapExport.exploredBounds(files);
        boolean overlays = mapOptions.regionsShown() && !OverlayManager.regions().isEmpty() || mapOptions.markersShown() && !OverlayManager.markers().isEmpty();
        this.exportPanel = new WorldMapExportPanel(this.options, this.getFont(), this.getWidth(), this.getHeight(), visible, explored, overlays, () -> this.exportPanel = null, this::startExport, this::startMarking);
    }

    private void startMarking() {
        this.markingPanel = this.exportPanel;
        this.exportPanel = null;
        this.markDrawing = false;
        this.markPoints.clear();
    }

    private void finishMark() {
        this.markDrawing = false;
        float[] shape = WorldMapExport.simplify(this.markShape(), Math.max(0.5F, 1.5F / this.mapToGui));
        this.markPoints.clear();
        if (shape != null) {
            this.markingPanel.refreshVisible(this.visibleBounds());
            this.markingPanel.setShape(shape);
            this.exportPanel = this.markingPanel;
            this.markingPanel = null;
        }
    }

    private void addMarkPoint(boolean force) {
        float[] point = this.cursorWorld(this.getRawMouseX(), this.getRawMouseY());
        int size = this.markPoints.size();
        if (this.markRect && size >= 4) {
            this.markPoints.set(2, point[0]);
            this.markPoints.set(3, point[1]);
            return;
        }
        float min = 2.0F / this.mapToGui;
        if (force || size < 2 || this.markRect || Math.hypot(point[0] - this.markPoints.getFloat(size - 2), point[1] - this.markPoints.getFloat(size - 1)) >= min) {
            this.markPoints.add(point[0]);
            this.markPoints.add(point[1]);
        }
    }

    private float[] markShape() {
        if (this.markRect && this.markPoints.size() >= 4) {
            float x1 = this.markPoints.getFloat(0);
            float z1 = this.markPoints.getFloat(1);
            float x2 = this.markPoints.getFloat(2);
            float z2 = this.markPoints.getFloat(3);
            return new float[] { x1, z1, x2, z1, x2, z2, x1, z2 };
        }
        return this.markPoints.toFloatArray();
    }

    private void drawShape(GuiGraphicsExtractor graphics, float[] shape) {
        if (shape.length < 4) {
            return;
        }
        int fill = 0x50FFC832;
        int stroke = 0xFFFFC832;
        int n = shape.length / 2;
        if (n >= 3) {
            double step = 2.0 / this.mapToGui;
            float radius = this.overlayView().worldRadius();
            double minZ = Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;
            for (int i = 1; i < shape.length; i += 2) {
                minZ = Math.min(minZ, shape[i]);
                maxZ = Math.max(maxZ, shape[i]);
            }
            minZ = Math.max(minZ, this.worldCenterZ() - radius);
            maxZ = Math.min(maxZ, this.worldCenterZ() + radius);
            double[] crossings = new double[n];
            for (int row = 0; minZ + row * step < maxZ; row++) {
                double z = minZ + row * step;
                double bottom = Math.min(z + step, maxZ);
                int count = WorldMapExport.crossings(shape, (z + bottom) / 2.0, crossings);
                for (int i = 0; i + 1 < count; i += 2) {
                    VoxelMapGuiGraphics.fillGradient(graphics, (float) crossings[i], (float) z, (float) crossings[i + 1], (float) bottom, fill, fill, fill, fill);
                }
            }
        }
        float width = 2.0F / this.mapToGui;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            VoxelMapGuiGraphics.line(graphics, shape[j * 2], shape[j * 2 + 1], shape[i * 2], shape[i * 2 + 1], width, stroke);
        }
    }

    public long[] autotestStats() {
        long unloaded = 0;
        for (CachedRegion region : this.regions) {
            if (!region.isLoaded()) {
                unloaded++;
            }
        }
        long[] lod = this.worldMapLod == null ? new long[] { -1, 0, 0 } : this.worldMapLod.stats();
        return new long[] { this.regions.length, unloaded, lod[0], lod[1], lod[2] };
    }

    private WorldMapLod lod() {
        File dir = this.exportCacheDir();
        String style = Integer.toHexString(java.util.Objects.hash(mapOptions.biomeOverlay, mapOptions.biomes, mapOptions.heightmap, mapOptions.slopemap, mapOptions.waterTransparency, mapOptions.blockTransparency, mapOptions.chunkGrid, mapOptions.slimeChunks));
        if (this.worldMapLod == null || !this.worldMapLod.cacheDir.equals(dir) || !this.worldMapLod.style.equals(style)) {
            if (this.worldMapLod != null) {
                this.worldMapLod.close();
            }
            String dimension = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(minecraft.level).getStorageName();
            this.worldMapLod = new WorldMapLod(this.persistentMap, minecraft.level, dir, style, CachedRegion.isUnderground(minecraft.level, dimension));
        }
        return this.worldMapLod;
    }

    private int lodTint(WorldMapLod worldMapLod) {
        if (!mapOptions.dynamicLighting || worldMapLod.underground) {
            return 0xFFFFFFFF;
        }
        return ARGB.fromABGR(this.persistentMap.getLightmapColors()[0xF0]) | 0xFF000000;
    }

    private File exportCacheDir() {
        String subworld = this.waypointManager.getCurrentSubworldDescriptor(false);
        String dimension = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(minecraft.level).getStorageName();
        return VoxelConstants.getVoxelMapInstance().getDataStore().getWorldCacheDir((subworld == null || subworld.isEmpty() ? "" : TextUtils.scrubNameFile(subworld) + "/") + TextUtils.scrubNameFile(dimension));
    }

    private boolean startExport() {
        int[] area = this.exportPanel == null ? null : this.exportPanel.area();
        ClientLevel level = minecraft.level;
        if (area == null || level == null || this.is3d() || !WorldMapExport.fits(WorldMapExport.pixels(area[0], area[2], this.options.exportScale), WorldMapExport.pixels(area[1], area[3], this.options.exportScale))) {
            return false;
        }
        List<WorldMapExport.Mark> marks = new ArrayList<>();
        if (this.options.exportWaypoints && mapOptions.waypointsAllowed) {
            for (Waypoint waypoint : this.waypointManager.getWaypoints()) {
                if (waypoint.inWorld && waypoint.inDimension) {
                    marks.add(new WorldMapExport.Mark(waypoint.name, waypoint.getX(), waypoint.getZ(), waypoint.getUnifiedColor()));
                }
            }
        }
        List<OverlayRegion> overlayRegions = new ArrayList<>();
        List<OverlayMarker> overlayMarkers = new ArrayList<>();
        if (this.options.exportOverlays) {
            if (mapOptions.regionsShown()) {
                OverlayManager.regions().stream().filter(region -> OverlayManager.isVisible(region.categoryId())).forEach(overlayRegions::add);
            }
            if (mapOptions.markersShown()) {
                OverlayManager.markers().stream().filter(marker -> OverlayManager.isVisible(marker.categoryId())).forEach(overlayMarkers::add);
            }
        }
        String dimension = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(level).getStorageName();
        File dir = new File(minecraft.gameDirectory, "voxelmap/exports");
        String base = TextUtils.scrubNameFile(this.waypointManager.getCurrentWorldName()) + "_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        String name = base + ".png";
        for (int i = 2; new File(dir, name).exists(); i++) {
            name = base + "_" + i + ".png";
        }
        WorldMapExport.Job job = new WorldMapExport.Job(level, this.exportCacheDir(), CachedRegion.isUnderground(level, dimension), area[0], area[1], area[2], area[3], this.options.exportScale,
                WorldMapExport.UNEXPLORED_COLORS[this.options.exportUnexplored], this.options.exportGrid, marks, overlayRegions, overlayMarkers, this.exportPanel.shape(), new File(dir, name));
        if (!WorldMapExport.start(this.persistentMap, job)) {
            return false;
        }
        MessageUtils.chatInfo(I18n.get("worldmap.export.started"));
        return true;
    }

    private void submitCoordinates() {
        String value = this.coordinates.getValue();
        if (this.isAcceptable(value)) {
            String[] xz = value.split(",");
            this.centerAt(Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim()));
            this.editingCoordinates = false;
            this.lastEditingCoordinates = false;
        } else {
            List<int[]> targets = this.searchTargets(value);
            if (!value.equalsIgnoreCase(this.lastSearch)) {
                this.lastSearch = value;
                this.searchIndex = 0;
            } else {
                this.searchIndex++;
            }
            int[] target = targets.get(this.searchIndex % targets.size());
            this.centerAt(target[0], target[1]);
        }
        this.switchToKeyboardInput();
    }

    private List<int[]> searchTargets(String query) {
        List<int[]> targets = new ArrayList<>();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return targets;
        }
        if (mapOptions.waypointsAllowed) {
            for (Waypoint waypoint : this.waypointManager.getWaypoints()) {
                if (waypoint.inWorld && waypoint.inDimension && waypoint.name.toLowerCase(Locale.ROOT).contains(needle)) {
                    targets.add(new int[] { waypoint.getX(), waypoint.getZ() });
                }
            }
        }
        if (mapOptions.markersShown()) {
            for (OverlayMarker marker : OverlayManager.markers()) {
                if (OverlayManager.isVisible(marker.categoryId()) && marker.label().toLowerCase(Locale.ROOT).contains(needle)) {
                    targets.add(new int[] { marker.x(), marker.z() });
                }
            }
        }
        if (mapOptions.regionsShown()) {
            for (OverlayRegion region : OverlayManager.regions()) {
                if (OverlayManager.isVisible(region.categoryId()) && region.label().toLowerCase(Locale.ROOT).contains(needle)) {
                    targets.add(new int[] { (int) region.labelX(), (int) region.labelZ() });
                }
            }
        }
        return targets;
    }

    private boolean isAcceptable(String input) {
        try {
            String[] xz = this.coordinates.getValue().split(",");
            Integer.valueOf(xz[0].trim());
            Integer.valueOf(xz[1].trim());
            return true;
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException var3) {
            return false;
        }
    }

    private double getRawMouseX() {
        return minecraft.mouseHandler.xpos * RenderUtils.getRetinaScaleX();
    }

    private double getRawMouseY() {
        return minecraft.mouseHandler.ypos * RenderUtils.getRetinaScaleY();
    }

    private void switchToMouseInput() {
        this.timeOfLastKBInput = 0L;
        if (!this.mouseCursorShown) {
            minecraft.mouseHandler.releaseMouse();
        }

        this.mouseCursorShown = true;
    }

    private void switchToKeyboardInput() {
        this.timeOfLastKBInput = System.currentTimeMillis();
        this.mouseCursorShown = false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float delta = graphics.partialTicks();
        this.buttonWaypoints.active = mapOptions.waypointsAllowed;
        this.layoutToolbar();
        if (this.is3d() && (this.exportPanel != null || this.markingPanel != null)) {
            MapSettingsManager.instance.saveAll();
            currentDragging = false;
            this.markDrawing = false;
            this.markPoints.clear();
            this.exportPanel = null;
            this.markingPanel = null;
        }
        this.sync3d();
        this.zoomGoal = this.bindZoom(this.zoomGoal);
        if (this.mouseX != mouseX || this.mouseY != mouseY) {
            this.timeOfLastMouseInput = System.currentTimeMillis();
            this.switchToMouseInput();
        }

        this.mouseX = mouseX;
        this.mouseY = mouseY;
        boolean overUi = this.overUi(mouseX, mouseY);
        int hoverX = overUi ? -10000 : mouseX;
        int hoverY = overUi ? -10000 : mouseY;
        float mouseDirectX = (float) getRawMouseX();
        float mouseDirectY = (float) getRawMouseY();
        if (this.view3d != null) {
            this.extract3d(graphics, mouseX, mouseY, hoverX, hoverY, delta);
            return;
        }
        graphics.pose().pushMatrix();
        if (this.caveViewActive()) {
            float floor = this.options.fullResMinZoom();
            this.zoomGoal = Math.max(this.zoomGoal, floor);
            this.zoomStart = Math.max(this.zoomStart, floor);
            this.zoom = Math.max(this.zoom, floor);
        }
        if (this.zoom != this.zoomGoal) {
            float previousZoom = this.zoom;
            long timeSinceZoom = System.currentTimeMillis() - this.timeOfZoom;
            if (timeSinceZoom < 700.0F) {
                this.zoom = EasingUtils.easeOutExpo(this.zoomStart, this.zoomGoal, timeSinceZoom, 700.0F);
            } else {
                this.zoom = this.zoomGoal;
            }

            float scaledZoom = this.zoom;
            if (minecraft.getWindow().getWidth() > 1600) {
                scaledZoom = this.zoom * minecraft.getWindow().getWidth() / 1600.0F;
            }

            float zoomDelta = this.zoom / previousZoom;
            float zoomOffsetX = this.centerX * this.guiToDirectMouse - this.zoomDirectX;
            float zoomOffsetY = (this.top + this.centerY) * this.guiToDirectMouse - this.zoomDirectY;
            float zoomDeltaX = zoomOffsetX - zoomOffsetX * zoomDelta;
            float zoomDeltaY = zoomOffsetY - zoomOffsetY * zoomDelta;
            this.mapCenterX += zoomDeltaX / scaledZoom;
            this.mapCenterZ += zoomDeltaY / scaledZoom;
        }

        this.options.zoom = this.zoomGoal;
        float scaledZoom = this.zoom;
        if (minecraft.getWindow().getScreenWidth() > 1600) {
            scaledZoom = this.zoom * minecraft.getWindow().getScreenWidth() / 1600.0F;
        }

        this.guiToMap = this.scScale / scaledZoom;
        this.mapToGui = 1.0F / this.scScale * scaledZoom;
        this.mouseDirectToMap = 1.0F / scaledZoom;
        this.guiToDirectMouse = this.scScale;
        this.renderBackground(graphics);
        graphics.enableScissor(0, this.top, this.getWidth(), this.bottom);
        if (currentDragging) {
            if (!this.leftMouseButtonDown && this.overPopup(mouseX, mouseY)) {
                this.deltaX = 0.0F;
                this.deltaY = 0.0F;
                this.lastMouseX = mouseDirectX;
                this.lastMouseY = mouseDirectY;
                this.leftMouseButtonDown = true;
            } else if (this.leftMouseButtonDown) {
                this.deltaX = (this.lastMouseX - mouseDirectX) * this.mouseDirectToMap;
                this.deltaY = (this.lastMouseY - mouseDirectY) * this.mouseDirectToMap;
                this.lastMouseX = mouseDirectX;
                this.lastMouseY = mouseDirectY;
                this.deltaXonRelease = this.deltaX;
                this.deltaYonRelease = this.deltaY;
                this.timeOfRelease = System.currentTimeMillis();
            }
        } else {
            long timeSinceRelease = System.currentTimeMillis() - this.timeOfRelease;
            if (timeSinceRelease < 700.0F) {
                this.deltaX = EasingUtils.easeOutExpo(this.deltaXonRelease, 0.0F, timeSinceRelease, 700.0F);
                this.deltaY = EasingUtils.easeOutExpo(this.deltaYonRelease, 0.0F, timeSinceRelease, 700.0F);
            } else {
                this.deltaX = 0.0F;
                this.deltaY = 0.0F;
                this.deltaXonRelease = 0.0F;
                this.deltaYonRelease = 0.0F;
            }

            this.leftMouseButtonDown = false;
        }

        long timeSinceLastTick = System.currentTimeMillis() - this.timeAtLastTick;
        this.timeAtLastTick = System.currentTimeMillis();
        if (!this.editingCoordinates) {
            int kbDelta = 5;
            if (keySprintPressed) {
                kbDelta = 10;
            }

            if (keyUpPressed) {
                this.deltaY -= kbDelta / scaledZoom * timeSinceLastTick / 12.0F;
                this.switchToKeyboardInput();
            }

            if (keyDownPressed) {
                this.deltaY += kbDelta / scaledZoom * timeSinceLastTick / 12.0F;
                this.switchToKeyboardInput();
            }

            if (keyLeftPressed) {
                this.deltaX -= kbDelta / scaledZoom * timeSinceLastTick / 12.0F;
                this.switchToKeyboardInput();
            }

            if (keyRightPressed) {
                this.deltaX += kbDelta / scaledZoom * timeSinceLastTick / 12.0F;
                this.switchToKeyboardInput();
            }
        }

        this.mapCenterX += this.deltaX;
        this.mapCenterZ += this.deltaY;
        if (this.oldNorth) {
            this.options.mapX = (int) this.mapCenterZ;
            this.options.mapZ = -((int) this.mapCenterX);
        } else {
            this.options.mapX = (int) this.mapCenterX;
            this.options.mapZ = (int) this.mapCenterZ;
        }

        this.centerX = this.getWidth() / 2;
        this.centerY = (this.bottom - this.top) / 2;
        int left;
        int right;
        int top;
        int bottom;
        if (this.oldNorth) {
            left = (int) Math.floor((this.mapCenterZ - this.centerY * this.guiToMap) / 256.0F);
            right = (int) Math.floor((this.mapCenterZ + this.centerY * this.guiToMap) / 256.0F);
            top = (int) Math.floor((-this.mapCenterX - this.centerX * this.guiToMap) / 256.0F);
            bottom = (int) Math.floor((-this.mapCenterX + this.centerX * this.guiToMap) / 256.0F);
        } else {
            left = (int) Math.floor((this.mapCenterX - this.centerX * this.guiToMap) / 256.0F);
            right = (int) Math.floor((this.mapCenterX + this.centerX * this.guiToMap) / 256.0F);
            top = (int) Math.floor((this.mapCenterZ - this.centerY * this.guiToMap) / 256.0F);
            bottom = (int) Math.floor((this.mapCenterZ + this.centerY * this.guiToMap) / 256.0F);
        }

        float fullResMinZoom = this.options.fullResMinZoom();
        boolean lod = this.zoom < fullResMinZoom;
        if (!lod && this.worldMapLod != null) {
            this.worldMapLod.close();
            this.worldMapLod = null;
        }
        synchronized (this.closedLock) {
            if (this.closed) {
                graphics.disableScissor();
                return;
            }

            this.regions = lod ? new CachedRegion[0] : this.persistentMap.getRegions(left - 1, right + 1, top - 1, bottom + 1);
        }

        this.backGroundImageInfo = this.waypointManager.getBackgroundImageInfo();
        if (this.backGroundImageInfo != null) {
            graphics.blitSprite(GuiPipeline.TEXTURED, backGroundImageInfo.getImageLocation(), backGroundImageInfo.left, backGroundImageInfo.top + this.top, 0, 0, backGroundImageInfo.width, backGroundImageInfo.height, backGroundImageInfo.width, backGroundImageInfo.height);
        }

        graphics.pose().translate(this.centerX - this.mapCenterX * this.mapToGui, (this.top + this.centerY) - this.mapCenterZ * this.mapToGui);
        if (this.oldNorth) {
            graphics.pose().rotate(90.0F * Mth.DEG_TO_RAD);
        }

        float cursorCoordZ = 0.0f;
        float cursorCoordX = 0.0f;
        graphics.pose().scale(this.mapToGui, this.mapToGui);
        if (mapOptions.worldmapAllowed && lod && !this.persistentMap.subworldPending()) {
            WorldMapLod worldMapLod = this.lod();
            worldMapLod.draw(graphics, left * 256.0F, top * 256.0F, (right + 1) * 256.0F, (bottom + 1) * 256.0F, scaledZoom, this.lodTint(worldMapLod));
            for (CachedRegion region : this.persistentMap.unsavedRegions(left, right, top, bottom)) {
                Identifier resource = region.getTextureLocation(this.zoom);
                if (resource != null) {
                    graphics.blit(GuiPipeline.TEXTURED, resource, region.getX() * 256, region.getZ() * 256, 0, 0, 256, 256, 256, 256);
                    Identifier fog = region.getFogLocation();
                    if (fog != null) {
                        graphics.blit(GuiPipeline.TEXTURED, fog, region.getX() * 256, region.getZ() * 256, 0, 0, 256, 256, 256, 256);
                    }
                }
            }
        }
        if (mapOptions.worldmapAllowed) {
            boolean slicing = this.caveViewActive();
            boolean[] drawn = new boolean[this.regions.length];
            for (int i = 0; i < this.regions.length; i++) {
                CachedRegion region = this.regions[i];
                Identifier resource = slicing ? this.caveSlice.texture(this.persistentMap.getColumnStore(), region.getX(), region.getZ(), caveY) : region.getTextureLocation(this.zoom);
                if (resource != null) {
                    graphics.blit(GuiPipeline.TEXTURED, resource, region.getX() * 256, region.getZ() * 256, 0, 0, 256, 256, 256, 256);
                    drawn[i] = true;
                    Identifier fog = slicing ? this.caveSlice.fog(region.getX(), region.getZ()) : region.getFogLocation();
                    if (fog != null) {
                        graphics.blit(GuiPipeline.TEXTURED, fog, region.getX() * 256, region.getZ() * 256, 0, 0, 256, 256, 256, 256);
                    }
                }
            }
            this.drawFogFringes(graphics, drawn, bottom - top + 3);

            if (mapOptions.worldBorder) {
                WorldBorder worldBorder = minecraft.level.getWorldBorder();
                float scale = 1.0f / (float) minecraft.getWindow().getGuiScale() / mapToGui;

                float x1 = (float) (worldBorder.getMinX());
                float z1 = (float) (worldBorder.getMinZ());
                float x2 = (float) (worldBorder.getMaxX());
                float z2 = (float) (worldBorder.getMaxZ());

                VoxelMapGuiGraphics.fillGradient(graphics, x1 - scale, z1 - scale, x2 + scale, z1 + scale, 0xffff0000, 0xffff0000, 0xffff0000, 0xffff0000);
                VoxelMapGuiGraphics.fillGradient(graphics, x1 - scale, z2 - scale, x2 + scale, z2 + scale, 0xffff0000, 0xffff0000, 0xffff0000, 0xffff0000);

                VoxelMapGuiGraphics.fillGradient(graphics, x1 - scale, z1 - scale, x1 + scale, z2 + scale, 0xffff0000, 0xffff0000, 0xffff0000, 0xffff0000);
                VoxelMapGuiGraphics.fillGradient(graphics, x2 - scale, z1 - scale, x2 + scale, z2 + scale, 0xffff0000, 0xffff0000, 0xffff0000, 0xffff0000);
            }

            if (this.options.showGrid) {
                WorldMapOverlays.drawGrid(graphics, this.overlayView());
            }
            WorldMapOverlays.drawRegions(graphics, this.overlayView(), mapOptions);
            if (mapOptions.pathTrail) {
                PathTrail.draw(graphics, 2.0F / this.mapToGui, null);
            }

            float cursorX;
            float cursorY;
            if (this.mouseCursorShown) {
                cursorX = mouseDirectX;
                cursorY = mouseDirectY - this.top * this.guiToDirectMouse;
            } else {
                cursorX = (minecraft.getWindow().getWidth() / 2f);
                cursorY = (minecraft.getWindow().getHeight() - minecraft.getWindow().getHeight() / 2f) - this.top * this.guiToDirectMouse;
            }

            float[] cursorCoord = this.cursorWorld(cursorX, cursorY + this.top * this.guiToDirectMouse);
            cursorCoordX = cursorCoord[0];
            cursorCoordZ = cursorCoord[1];

            this.hoveredRegion = this.mouseCursorShown && !overUi && mouseY > this.top && mouseY < this.bottom ? WorldMapOverlays.hoveredRegion(mapOptions, cursorCoordX, cursorCoordZ) : null;

            if (measureStart != null) {
                float width = 2.0F / this.mapToGui;
                VoxelMapGuiGraphics.line(graphics, measureStart[0], measureStart[1], cursorCoordX, cursorCoordZ, width, 0xFFFFFFFF);
                float dot = 3.0F / this.mapToGui;
                VoxelMapGuiGraphics.fillGradient(graphics, measureStart[0] - dot, measureStart[1] - dot, measureStart[0] + dot, measureStart[1] + dot, 0xFFFF4040, 0xFFFF4040, 0xFFFF4040, 0xFFFF4040);
            }
            if (this.markingPanel != null) {
                this.drawShape(graphics, this.markShape());
            } else if (this.exportPanel != null && this.exportPanel.shape() != null) {
                this.drawShape(graphics, this.exportPanel.shape());
            }

            if (this.oldNorth) {
                graphics.pose().rotate(-90.0F * Mth.DEG_TO_RAD);
            }

            graphics.pose().scale(this.guiToMap, this.guiToMap);
            graphics.pose().translate(-(this.centerX - this.mapCenterX * this.mapToGui), -((this.top + this.centerY) - this.mapCenterZ * this.mapToGui));
            if (mapOptions.biomeOverlay != 0 && !lod) {
                float biomeScaleX = this.mapPixelsX / 760.0F;
                float biomeScaleY = this.mapPixelsY / 360.0F;
                boolean still = !this.leftMouseButtonDown;
                still = still && this.zoom == this.zoomGoal;
                still = still && this.deltaX == 0.0F && this.deltaY == 0.0F;
                still = still && ThreadManager.executorService.getActiveCount() == 0;
                if (still && !this.lastStill) {
                    int column;
                    if (this.oldNorth) {
                        column = (int) Math.floor(Math.floor(this.mapCenterZ - this.centerY * this.guiToMap) / 256.0) - (left - 1);
                    } else {
                        column = (int) Math.floor(Math.floor(this.mapCenterX - this.centerX * this.guiToMap) / 256.0) - (left - 1);
                    }

                    for (int x = 0; x < this.biomeMapData.getWidth(); ++x) {
                        for (int z = 0; z < this.biomeMapData.getHeight(); ++z) {
                            float floatMapX;
                            float floatMapZ;
                            if (this.oldNorth) {
                                floatMapX = z * biomeScaleY * this.mouseDirectToMap + (this.mapCenterZ - this.centerY * this.guiToMap);
                                floatMapZ = -(x * biomeScaleX * this.mouseDirectToMap + (this.mapCenterX - this.centerX * this.guiToMap));
                            } else {
                                floatMapX = x * biomeScaleX * this.mouseDirectToMap + (this.mapCenterX - this.centerX * this.guiToMap);
                                floatMapZ = z * biomeScaleY * this.mouseDirectToMap + (this.mapCenterZ - this.centerY * this.guiToMap);
                            }

                            int mapX = (int) Math.floor(floatMapX);
                            int mapZ = (int) Math.floor(floatMapZ);
                            int regionX = (int) Math.floor(mapX / 256.0F) - (left - 1);
                            int regionZ = (int) Math.floor(mapZ / 256.0F) - (top - 1);
                            if (!this.oldNorth && regionX != column || this.oldNorth && regionZ != column) {
                                this.persistentMap.compress();
                            }

                            column = !this.oldNorth ? regionX : regionZ;
                            CachedRegion region = this.regions[regionZ * (right + 1 - (left - 1) + 1) + regionX];
                            Biome biome = null;
                            if (region.getMapData() != null && region.isLoaded() && !region.isEmpty()) {
                                int inRegionX = mapX - region.getX() * region.getWidth();
                                int inRegionZ = mapZ - region.getZ() * region.getWidth();
                                int height = region.getMapData().getHeight(inRegionX, inRegionZ);
                                int light = region.getMapData().getLight(inRegionX, inRegionZ);
                                if (height != Short.MIN_VALUE || light != 0) {
                                    biome = region.getMapData().getBiome(inRegionX, inRegionZ);
                                }
                            }

                            this.biomeMapData.setBiome(x, z, biome);
                        }
                    }

                    this.persistentMap.compress();
                    this.biomeMapData.segmentBiomes();
                    this.biomeMapData.findCenterOfSegments(true);
                }

                this.lastStill = still;
                boolean displayStill = !this.leftMouseButtonDown;
                displayStill = displayStill && this.zoom == this.zoomGoal;
                displayStill = displayStill && this.deltaX == 0.0F && this.deltaY == 0.0F;
                if (displayStill) {
                    int minimumSize = (int) (20.0F * this.scScale / biomeScaleX);
                    minimumSize *= minimumSize;
                    ArrayList<AbstractMapData.BiomeLabel> labels = this.biomeMapData.getBiomeLabels();
                    for (AbstractMapData.BiomeLabel biomeLabel : labels) {
                        if (biomeLabel.segmentSize > minimumSize) {
                            String label = biomeLabel.name; // + " (" + biomeLabel.x + "," + biomeLabel.z + ")";
                            float x = biomeLabel.x * biomeScaleX / this.scScale;
                            float z = biomeLabel.z * biomeScaleY / this.scScale;

                            this.writeCentered(graphics, label, x, this.top + z - 3.0F, 0xFFFFFFFF, true);
                        }
                    }
                }
            }
        }
        graphics.pose().popMatrix();

        this.drawLabelsAndMeasure(graphics, mouseX, mouseY, cursorCoordX, cursorCoordZ);
        if (Map3DAutotest.ENABLED) {
            Map3DAutotest.frame2d(this);
        }
        this.extractOverlays(graphics, mouseX, mouseY, hoverX, hoverY, cursorCoordX, cursorCoordZ, delta);
    }

    private void drawLabelsAndMeasure(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float cursorCoordX, float cursorCoordZ) {
        this.labelCursorX = (int) Math.floor(cursorCoordX);
        this.labelCursorZ = (int) Math.floor(cursorCoordZ);
        if (mapOptions.worldmapAllowed) {
            WorldMapOverlays.drawRegionLabels(graphics, this.getFont(), this.overlayView(), mapOptions);
            if (measureStart != null) {
                double dx = cursorCoordX - measureStart[0];
                double dz = cursorCoordZ - measureStart[1];
                String distance = I18n.get("worldmap.measure.distance", (int) Math.round(Math.sqrt(dx * dx + dz * dz)), (int) Math.round(Math.abs(dx)), (int) Math.round(Math.abs(dz)));
                int distanceWidth = this.getFont().width(distance);
                graphics.text(this.getFont(), distance, Math.min(mouseX + 10, this.getWidth() - distanceWidth - 4), Math.max(this.top + 2, mouseY - 12), 0xFFFFFFFF, true);
            }
        }
    }

    private void extract3d(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int hoverX, int hoverY, float delta) {
        long timeSinceLastTick = System.currentTimeMillis() - this.timeAtLastTick;
        this.timeAtLastTick = System.currentTimeMillis();
        if (!this.editingCoordinates) {
            float step = (keySprintPressed ? 10 : 5) * timeSinceLastTick / 12.0F / this.scScale;
            float dx = (keyLeftPressed ? step : 0.0F) - (keyRightPressed ? step : 0.0F);
            float dy = (keyUpPressed ? step : 0.0F) - (keyDownPressed ? step : 0.0F);
            if (dx != 0.0F || dy != 0.0F) {
                this.view3d.pan(dx, dy);
                this.switchToKeyboardInput();
            }
        }
        this.centerX = this.getWidth() / 2;
        this.centerY = (this.bottom - this.top) / 2;
        this.view3d.render(graphics, 0, this.top, this.getWidth(), this.bottom - this.top);
        if (Map3DAutotest.ENABLED) {
            Map3DAutotest.frame(this.view3d, this.getWidth(), this.bottom - this.top);
        }
        this.setWorldCenter((float) this.view3d.getCenterX(), (float) this.view3d.getCenterZ());
        this.options.mapX = (int) Math.floor(this.view3d.getCenterX());
        this.options.mapZ = (int) Math.floor(this.view3d.getCenterZ());
        this.options.zoom = this.view3d.getZoom();
        Vector3d cursor = this.mouseCursorShown ? this.view3d.pick(mouseX, mouseY) : this.view3d.pick(this.centerX, this.top + this.centerY);
        boolean overUi = this.overUi(mouseX, mouseY);
        this.hoveredRegion = this.mouseCursorShown && !overUi && mouseY > this.top && mouseY < this.bottom ? WorldMapOverlays.hoveredRegion(mapOptions, cursor.x, cursor.z) : null;
        graphics.enableScissor(0, this.top, this.getWidth(), this.bottom);
        WorldBorder border = minecraft.level.getWorldBorder();
        WorldMapOverlays.drawWorldBorder(graphics, this.overlayView(), mapOptions, border.getMinX(), border.getMinZ(), border.getMaxX(), border.getMaxZ());
        WorldMapOverlays.drawRegions(graphics, this.overlayView(), mapOptions);
        if (mapOptions.pathTrail) {
            PathTrail.draw(graphics, 2.0F, this.view3d);
        }
        if (measureStart != null) {
            Vector2d start = this.view3d.worldToScreen(measureStart[0], measureStart.length > 2 ? measureStart[2] : this.view3d.groundY(measureStart[0], measureStart[1]), measureStart[1]);
            Vector2d end = this.view3d.worldToScreen(cursor.x, cursor.y, cursor.z);
            VoxelMapGuiGraphics.line(graphics, (float) start.x, (float) start.y, (float) end.x, (float) end.y, 2.0F, 0xFFFFFFFF);
            VoxelMapGuiGraphics.fillGradient(graphics, (float) start.x - 3, (float) start.y - 3, (float) start.x + 3, (float) start.y + 3, 0xFFFF4040, 0xFFFF4040, 0xFFFF4040, 0xFFFF4040);
        }
        graphics.disableScissor();
        this.drawLabelsAndMeasure(graphics, mouseX, mouseY, (float) cursor.x, (float) cursor.z);
        if (this.view3d.isBuilding()) {
            graphics.centeredText(this.getFont(), Component.translatable("worldmap.3d.building"), this.centerX, this.bottom - 40, 0xFFFFFF80);
        } else if (this.view3d.quads() == 0) {
            graphics.centeredText(this.getFont(), Component.translatable("worldmap.3d.empty"), this.centerX, this.bottom - 40, 0xFFFF8080);
        }
        graphics.enableScissor(0, this.top, this.getWidth(), this.bottom);
        this.extractOverlays(graphics, mouseX, mouseY, hoverX, hoverY, (float) cursor.x, (float) cursor.z, delta);
    }

    private void extractOverlays(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int hoverX, int hoverY, float cursorCoordX, float cursorCoordZ, float delta) {
        if (options.showDistantWaypoints) {
            graphics.disableScissor();
        }

        Waypoint currentlyHovered = null;
        if (mapOptions.waypointsAllowed && options.showWaypoints) {
            TextureAtlas textureAtlas = VoxelConstants.getVoxelMapInstance().getWaypointManager().getTextureAtlas();

            if (mapOptions.showOtherDimensionWaypoints) {
                for (Waypoint waypoint : waypointManager.getWaypoints()) {
                    if (waypoint.inWorld && !waypoint.inDimension && this.isPairedDimension(waypoint)) {
                        drawWaypoint(graphics, waypoint, textureAtlas, null, false, waypoint.getUnifiedColor(0.35F), -10000, -10000);
                    }
                }
            }

            for (Waypoint waypoint : waypointManager.getWaypoints()) {
                if (!waypoint.inWorld || !waypoint.inDimension) continue;

                boolean isHighlighted = waypointManager.isHighlightedWaypoint(waypoint);
                boolean isHovered = drawWaypoint(graphics, waypoint, textureAtlas, null, isHighlighted, -1, hoverX, hoverY);
                if (isHovered) {
                    currentlyHovered = waypoint;
                }
            }

            Waypoint highlightedPoint = waypointManager.getHighlightedWaypoint();
            if (highlightedPoint != null) {
                boolean isHovered = drawWaypoint(graphics, highlightedPoint, textureAtlas, textureAtlas.getAtlasSprite("marker/target"), true, 0xFFFF0000, hoverX, hoverY);
                if (isHovered) {
                    currentlyHovered = highlightedPoint;
                }
            }
        }
        hoverdWaypoint = currentlyHovered;

        OverlayMarker hoveredMarker = mapOptions.worldmapAllowed ? WorldMapOverlays.drawMarkers(graphics, this.getFont(), this.overlayView(), mapOptions, options.showWaypointNames, hoverX, hoverY) : null;
        LivePlayers.Entry hoveredPlayer = mapOptions.worldmapAllowed ? WorldMapOverlays.drawLivePlayers(graphics, this.getFont(), this.overlayView(), mapOptions, hoverX, hoverY) : null;
        if (currentlyHovered == null && this.overPopup(mouseX, mouseY)) {
            if (hoveredPlayer != null) {
                long now = System.currentTimeMillis();
                String text = hoveredPlayer.name();
                if (options.showCoordinates) {
                    text += "\nX: " + (int) Math.floor(hoveredPlayer.x(now)) + ", Y: " + (int) Math.floor(hoveredPlayer.y(now)) + ", Z: " + (int) Math.floor(hoveredPlayer.z(now));
                }
                renderTooltip(graphics, Component.literal(text), mouseX, mouseY);
            } else if (hoveredMarker != null) {
                String text = hoveredMarker.label();
                if (!hoveredMarker.tooltip().isEmpty()) {
                    text = text.isEmpty() ? hoveredMarker.tooltip() : text + "\n" + hoveredMarker.tooltip();
                }
                if (options.showCoordinates) {
                    text = (text.isEmpty() ? "" : text + "\n") + "X: " + hoveredMarker.x() + ", Y: " + hoveredMarker.y() + ", Z: " + hoveredMarker.z();
                }
                renderTooltip(graphics, Component.literal(text), mouseX, mouseY);
            } else if (this.hoveredRegion != null) {
                String text = this.hoveredRegion.label();
                if (!this.hoveredRegion.tooltip().isEmpty()) {
                    text = text.isEmpty() ? this.hoveredRegion.tooltip() : text + "\n" + this.hoveredRegion.tooltip();
                }
                renderTooltip(graphics, Component.literal(text), mouseX, mouseY);
            }
        }

        if (!this.buttonOverlays.isVisible() && overlaySidebarOpen) {
            overlaySidebarOpen = false;
            this.rebuildCategoryButtons();
        } else if (OverlayManager.visibleCategoryList().size() != this.categoryCount || (this.caveSlider != null) != (this.caveViewActive() && this.buttonCave.isVisible())) {
            this.rebuildCategoryButtons();
        }
        if (this.layersPanelBottom > 0) {
            MenuStyle.panel(graphics, 28, TOOLBAR_Y, 126, this.layersPanelBottom - TOOLBAR_Y);
        }
        if (this.caveSlider != null) {
            this.caveSlider.setY(Math.max(this.buttonCave.getY(), this.layersPanelBottom + 7));
            MenuStyle.panel(graphics, 28, this.caveSlider.getY() - 3, 126, 26);
        }

        if (!options.showDistantWaypoints) {
            graphics.disableScissor();
        }

        this.playerHovered = false;
        if (skinSource != null) {
            float playerX = (float) GameVariableAccessShim.xCoordDouble();
            float playerZ = (float) GameVariableAccessShim.zCoordDouble();
            this.playerHovered = drawPlayer(graphics, voxelmapSkinLocation, playerX, playerZ, hoverX, hoverY);
        }

        if (System.currentTimeMillis() - this.timeOfLastKBInput < 2000L) {
            int scWidth = minecraft.getWindow().getGuiScaledWidth();
            int scHeight = minecraft.getWindow().getGuiScaledHeight();
            graphics.blit(GuiPipeline.CROSSHAIR, crosshairResource, scWidth / 2 - 8, scHeight / 2 - 8, 0, 0, 15, 15, 15, 15);
        } else {
            this.switchToMouseInput();
        }

        MenuStyle.label(graphics, 2, TOOLBAR_Y - 2, 24, this.toolbarBottom - TOOLBAR_Y + 2);
        MenuStyle.label(graphics, this.buttonsX - 2, this.buttonsY - 2, this.buttonsWidth + 4, 24);
        if (!this.editingCoordinates || !mapOptions.worldmapAllowed) {
            MenuStyle.label(graphics, CHROME_MARGIN, CHROME_MARGIN, this.topLeftLabelWidth(), LABEL_HEIGHT);
        }
        int textY = CHROME_MARGIN + 4;
        if (mapOptions.worldmapAllowed) {
            int x = (int) Math.floor(cursorCoordX);
            int z = (int) Math.floor(cursorCoordZ);
            if (options.showCoordinates) {
                if (!this.editingCoordinates) {
                    graphics.text(this.getFont(), this.coordinateXText(), this.sideMargin, textY, 0xFFFFFFFF);
                    graphics.text(this.getFont(), this.coordinateZText(), this.sideMargin + this.coordinateZOffset(), textY, 0xFFFFFFFF);
                } else {
                    this.coordinates.extractRenderState(graphics);
                }
            }

            if (this.subworldName != null && !this.subworldName.equals(VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(true))
                    || VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(true) != null && !VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(true).equals(this.subworldName)) {
                this.buildWorldName();
            }

            MenuStyle.label(graphics, this.worldNameX(), CHROME_MARGIN, this.worldNameDisplayLength + 8, LABEL_HEIGHT);
            graphics.text(this.getFont(), this.worldNameDisplay, this.worldNameX() + 4, textY, 0xFFFFFFFF);
            if (this.view3d != null) {
                int compassX = this.getWidth() - CHROME_MARGIN - COMPASS_SIZE;
                MenuStyle.label(graphics, compassX, this.compassY(), COMPASS_SIZE, COMPASS_SIZE);
                this.view3d.drawCompass(graphics, compassX + COMPASS_SIZE / 2, this.compassY() + COMPASS_SIZE / 2);
            }
        } else {
            graphics.text(this.getFont(), Component.translatable("worldmap.disabled"), this.sideMargin, textY, 0xFFFFFFFF);
        }
        this.markToggle(graphics, this.buttonOverlays, overlaySidebarOpen, 0xFFFFC832);
        this.markToggle(graphics, this.buttonCave, caveView, 0xFFFFC832);
        this.markToggle(graphics, this.button3d, this.view3d != null, 0xFFFFC832);
        this.markToggle(graphics, this.buttonGrid, this.options.showGrid, 0xFFFFC832);
        this.markToggle(graphics, this.buttonExport, this.exportPanel != null || this.markingPanel != null || WorldMapExport.isRunning(), 0xFFFFC832);
        this.markToggle(graphics, this.buttonMultiworld, (this.subworldName == null || this.subworldName.isEmpty()) && this.waypointManager.isMultiworld() && System.currentTimeMillis() / 1000L % 2L == 0L, 0xFFFF5555);
        WorldMapExportPanel panel = this.exportPanel;
        boolean modal = panel != null || this.markingPanel != null;
        if (modal) {
            graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
        } else {
            super.extractRenderState(graphics);
        }
        if (panel != null) {
            panel.extract(graphics, this.getWidth(), this.getHeight(), mouseX, mouseY, delta);
        } else if (this.markingPanel != null) {
            Component hint = Component.translatable("worldmap.export.markHint");
            int hintWidth = this.getFont().width(hint) + 12;
            int hintY = CHROME_MARGIN + LABEL_HEIGHT + 4;
            MenuStyle.label(graphics, (this.getWidth() - hintWidth) / 2, hintY, hintWidth, LABEL_HEIGHT);
            graphics.centeredText(this.getFont(), hint, this.getWidth() / 2, hintY + 4, 0xFFFFFFFF);
        }
    }

    private void drawFogFringes(GuiGraphicsExtractor graphics, boolean[] drawn, int rows) {
        int columns = this.regions.length / rows;
        float edge = CachedRegion.FOG_EDGE;
        int fog = CachedRegion.FOG_COLOR;
        int clear = fog & 0x00FFFFFF;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!drawn[row * columns + column]) {
                    continue;
                }
                float x0 = this.regions[row * columns + column].getX() * 256;
                float z0 = this.regions[row * columns + column].getZ() * 256;
                float x1 = x0 + 256;
                float z1 = z0 + 256;
                if (column > 0 && !drawn[row * columns + column - 1]) {
                    VoxelMapGuiGraphics.fillGradient(graphics, x0, z0, x0 + edge, z1, fog, clear, fog, clear);
                }
                if (column < columns - 1 && !drawn[row * columns + column + 1]) {
                    VoxelMapGuiGraphics.fillGradient(graphics, x1 - edge, z0, x1, z1, clear, fog, clear, fog);
                }
                if (row > 0 && !drawn[(row - 1) * columns + column]) {
                    VoxelMapGuiGraphics.fillGradient(graphics, x0, z0, x1, z0 + edge, fog, fog, clear, clear);
                }
                if (row < rows - 1 && !drawn[(row + 1) * columns + column]) {
                    VoxelMapGuiGraphics.fillGradient(graphics, x0, z1 - edge, x1, z1, clear, clear, fog, fog);
                }
            }
        }
    }

    private void markToggle(GuiGraphicsExtractor graphics, SpriteIconButton button, boolean on, int color) {
        if (button != null && button.isVisible() && on) {
            graphics.outline(button.getX() - 1, button.getY() - 1, button.getWidth() + 2, button.getHeight() + 2, color);
        }
    }

    private boolean isPairedDimension(Waypoint waypoint) {
        String current = minecraft.level.dimension().identifier().getPath();
        if (!current.equals("overworld") && !current.equals("the_nether")) {
            return false;
        }
        for (DimensionContainer dimension : waypoint.dimensions) {
            String path = dimension.Identifier.getPath();
            if (!path.equals(current) && (path.equals("overworld") || path.equals("the_nether"))) {
                return true;
            }
        }
        return false;
    }

    private boolean drawPlayer(GuiGraphicsExtractor graphics, Identifier skin, float playerX, float playerZ, int mouseX, int mouseY) {
        float headWidth = ICON_WIDTH * 0.75F;
        float headHeight = ICON_HEIGHT * 0.75F;

        int x = this.width / 2;
        int y = this.top + this.centerY;
        int borderX = x - 10;
        int borderY = this.centerY - 10;

        Vector2d way = this.screenOffset(playerX, GameVariableAccessShim.yCoordDouble(), playerZ);
        float locate = (float) Math.atan2(way.x, way.y);
        float hypot = (float) way.length();

        double dispX = hypot * Math.sin(locate);
        double dispY = hypot * Math.cos(locate);
        boolean far = Math.abs(dispX) > borderX || Math.abs(dispY) > borderY;
        if (far) {
            hypot *= (float) Math.min(borderX / Math.abs(dispX), borderY / Math.abs(dispY));
        }

        graphics.pose().pushMatrix();

        if (far) {
            graphics.pose().translate(x, y);
            graphics.pose().rotate(-locate);
            graphics.pose().translate(0.0F, -hypot);
            graphics.pose().rotate(locate);
            graphics.pose().translate(-x, -y);
        } else {
            graphics.pose().rotate(-locate);
            graphics.pose().translate(0.0F, -hypot);
            graphics.pose().rotate(locate);
        }

        Vector2f guiVector = graphics.pose().transformPosition(new Vector2f(x, y));
        float screenX = guiVector.x();
        float screenY = guiVector.y();

        boolean isHovered = mouseX >= screenX - ICON_WIDTH / 2.0F && mouseX <= screenX + ICON_WIDTH / 2.0F
                && mouseY >= screenY - ICON_HEIGHT / 2.0F && mouseY <= screenY + ICON_HEIGHT / 2.0F;
        if (isHovered) {
            graphics.requestCursor(CursorTypes.CROSSHAIR);
            if (options.showCoordinates) {
                renderTooltip(graphics, Component.literal("X: " + GameVariableAccessShim.xCoord() + ", Y: " + GameVariableAccessShim.yCoord() + ", Z: " + GameVariableAccessShim.zCoord()), this.mouseX, this.mouseY);
            }
        }

        VoxelMapGuiGraphics.blitFloat(graphics, GuiPipeline.TEXTURED, skin, x - headWidth / 2.0F, y - headHeight / 2.0F, headWidth, headHeight, 0, 1, 0, 1, 0xFFFFFFFF);

        graphics.pose().popMatrix();

        return isHovered;
    }

    private boolean drawWaypoint(GuiGraphicsExtractor graphics, Waypoint waypoint, TextureAtlas textureAtlas, Sprite icon, boolean isHighlighted, int color, int mouseX, int mouseY) {
        float ptX = waypoint.getX() + 0.5F;
        float ptZ = waypoint.getZ() + 0.5F;

        int x = this.width / 2;
        int y = this.top + this.centerY;

        int borderOffsetX = options.showDistantWaypoints ? -10 : ICON_WIDTH / 2;
        int borderOffsetY = options.showDistantWaypoints ? -10 : ICON_HEIGHT / 2;
        int borderX = x + borderOffsetX;
        int borderY = this.centerY + borderOffsetY;

        Vector2d way = this.screenOffset(ptX, waypoint.getY() + 1.0, ptZ);
        float locate = (float) Math.atan2(way.x, way.y);
        float hypot = (float) way.length();

        double dispX = hypot * Math.sin(locate);
        double dispY = hypot * Math.cos(locate);
        boolean far = Math.abs(dispX) > borderX || Math.abs(dispY) > borderY;
        if (far) {
            if (!options.showDistantWaypoints) {
                return false;
            }

            hypot *= (float) Math.min(borderX / Math.abs(dispX), borderY / Math.abs(dispY));
        }

        boolean uprightIcon = icon != null;

        String name = waypoint.name;
        if (waypointManager.isCoordinateHighlight(waypoint)) {
            name = "X:" + waypoint.getX() + ", Y:" + waypoint.getY() + ", Z:" + waypoint.getZ();
        }

        if (icon == null) {
            String iconLocation = (far ? "marker/" : "selectable/") + waypoint.imageSuffix;
            String fallbackLocation = far ? "marker/arrow" : WaypointManager.fallbackIconLocation;

            icon = textureAtlas.getAtlasSprite(iconLocation);
            if (icon == textureAtlas.getMissingImage()) {
                icon = textureAtlas.getAtlasSprite(fallbackLocation);
            }
        }

        graphics.pose().pushMatrix();

        if (far) {
            graphics.pose().translate(x, y);
            graphics.pose().rotate(-locate);
            if (uprightIcon) {
                graphics.pose().translate(0.0F, -hypot);
                graphics.pose().rotate(locate);
                graphics.pose().translate(-x, -y);
            } else {
                graphics.pose().translate(-x, -y);
                graphics.pose().translate(0.0F, -hypot);
            }
        } else {
            graphics.pose().rotate(-locate);
            graphics.pose().translate(0.0F, -hypot);
            graphics.pose().rotate(locate);
        }

        Vector2f guiVector = graphics.pose().transformPosition(new Vector2f(x, y));
        float screenX = guiVector.x();
        float screenY = guiVector.y();

        boolean isHovered = mouseX >= screenX - ICON_WIDTH / 2.0F && mouseX <= screenX + ICON_WIDTH / 2.0F
                && mouseY >= screenY - ICON_HEIGHT / 2.0F && mouseY <= screenY + ICON_HEIGHT / 2.0F;
        if (isHovered) {
            graphics.requestCursor(CursorTypes.CROSSHAIR);
            if (options.showCoordinates) {
                renderTooltip(graphics, Component.literal("X: " + waypoint.getX() + ", Y: " + waypoint.getY() + ", Z: " + waypoint.getZ()), this.mouseX, this.mouseY);
            }
        }

        int iconColor = color == -1 ? waypoint.getUnifiedColor(!waypoint.enabled && !isHighlighted && !isHovered ? 0.3F : 1.0F) : color;
        int textColor = !waypoint.enabled && !isHighlighted && !isHovered ? 0x55FFFFFF : 0xFFFFFFFF;

        icon.blit(graphics, GuiPipeline.TEXTURED, x - ICON_WIDTH / 2.0F, y - ICON_HEIGHT / 2.0F, ICON_WIDTH, ICON_HEIGHT, iconColor);

        boolean textOverFrame = screenY + ICON_HEIGHT > this.bottom;
        if (options.showWaypointNames && !far && !textOverFrame) {
            graphics.pose().pushMatrix();
            float fontScale = 1.0F;
            graphics.pose().scale(fontScale, fontScale);
            writeCentered(graphics, name, x / fontScale, (y + ICON_HEIGHT / 2.0F) / fontScale, textColor, true);
            graphics.pose().popMatrix();
        }

        graphics.pose().popMatrix();

        return isHovered;
    }

    private Vector2d screenOffset(double x, double y, double z) {
        if (this.view3d != null) {
            Vector2d point = this.view3d.worldToScreen(x, y, z);
            return new Vector2d(this.width / 2.0 - point.x, this.top + this.centerY - point.y);
        }
        return new Vector2d(this.mapCenterX - (this.oldNorth ? -z : x), this.mapCenterZ - (this.oldNorth ? x : z)).mul(this.mapToGui);
    }

    public void renderBackground(GuiGraphicsExtractor graphics) {
        graphics.fill(0, this.top, this.getWidth(), this.bottom, CachedRegion.FOG_COLOR);
    }

    @Override
    public void tick() {
    }

    @Override
    public void removed() {
        this.caveSlice.close();
        if (this.worldMapLod != null) {
            this.worldMapLod.close();
            this.worldMapLod = null;
        }
        this.close3d();
        synchronized (this.closedLock) {
            this.closed = true;
            this.persistentMap.getRegions(0, -1, 0, -1);
            this.regions = new CachedRegion[0];
        }
    }

    private void createPopup(int x, int y, int directX, int directY) {
        ArrayList<Popup.PopupEntry> entries = new ArrayList<>();
        float[] cursorCoord = this.cursorWorld(directX, directY);

        Popup.PopupEntry entry;
        if (selectedWaypoint != null && this.waypointManager.getWaypoints().contains(selectedWaypoint)) {
            entry = new Popup.PopupEntry(I18n.get("selectServer.edit"), 4, true, true);
            entries.add(entry);
            entry = new Popup.PopupEntry(I18n.get("selectServer.delete"), 5, true, true);
            entries.add(entry);
            entry = new Popup.PopupEntry(I18n.get(selectedWaypoint != this.waypointManager.getHighlightedWaypoint() ? "minimap.waypoints.highlight" : "minimap.waypoints.removeHighlight"), 1, true, true);
        } else {
            entry = new Popup.PopupEntry(I18n.get("minimap.waypoints.newWaypoint"), 0, true, mapOptions.waypointsAllowed);
            entries.add(entry);
            entry = new Popup.PopupEntry(I18n.get(selectedWaypoint == null ? "minimap.waypoints.highlight" : "minimap.waypoints.removeHighlight"), 1, true, mapOptions.waypointsAllowed);
        }
        entries.add(entry);
        entry = new Popup.PopupEntry(I18n.get("minimap.waypoints.teleportTo"), 3, true, true);
        entries.add(entry);
        entry = new Popup.PopupEntry(I18n.get("minimap.waypoints.share"), 2, true, true);
        entries.add(entry);
        entry = new Popup.PopupEntry(I18n.get(measureStart == null ? "worldmap.measure.start" : "worldmap.measure.stop"), 6, true, true);
        entries.add(entry);

        this.createPopup(x, y, directX, directY, 60, entries);
        if (VoxelConstants.DEBUG) {
            persistentMap.debugLog((int) cursorCoord[0], (int) cursorCoord[1]);
        }
    }

    private Waypoint getHoveredWaypoint() {
        if (!mapOptions.waypointsAllowed) {
            return null;
        }

        return hoverdWaypoint;
    }

    @Override
    public void popupAction(Popup popup, int action) {
        float[] cursorCoord = this.cursorWorld(popup.getClickedDirectX(), popup.getClickedDirectY());
        float cursorCoordX = cursorCoord[0];
        float cursorCoordZ = cursorCoord[1];

        int x = (int) Math.floor(cursorCoordX);
        int z = (int) Math.floor(cursorCoordZ);
        int y = this.persistentMap.getHeightAt(x, z);
        this.editClicked = false;
        this.addClicked = false;
        this.deleteClicked = false;
        double dimensionScale = DimensionScale.of(VoxelConstants.getPlayer().level().dimensionType());
        switch (action) {
            case 6 -> {
                if (measureStart != null) {
                    measureStart = null;
                } else if (selectedWaypoint != null) {
                    measureStart = new float[] { selectedWaypoint.getX() + 0.5F, selectedWaypoint.getZ() + 0.5F, selectedWaypoint.getY() + 1.0F };
                } else if (this.playerSelected) {
                    measureStart = new float[] { (float) GameVariableAccessShim.xCoordDouble(), (float) GameVariableAccessShim.zCoordDouble(), (float) GameVariableAccessShim.yCoordDouble() };
                } else {
                    measureStart = cursorCoord;
                }
            }
            case 0 -> {
                if (selectedWaypoint != null) {
                    x = selectedWaypoint.getX();
                    z = selectedWaypoint.getZ();
                }
                this.addClicked = true;
                float r;
                float g;
                float b;
                if (this.waypointManager.getWaypoints().isEmpty()) {
                    r = 0.0F;
                    g = 1.0F;
                    b = 0.0F;
                } else {
                    r = this.generator.nextFloat();
                    g = this.generator.nextFloat();
                    b = this.generator.nextFloat();
                }
                TreeSet<DimensionContainer> dimensions = new TreeSet<>();
                dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().level()));
                y = y > VoxelConstants.getPlayer().level().getMinY() ? y : 64;
                this.newWaypoint = new Waypoint("", (int) (x * dimensionScale), (int) (z * dimensionScale), y, true, r, g, b, "", VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false), dimensions);
                minecraft.gui.setScreen(new GuiAddWaypoint(this, this.newWaypoint, false));
            }
            case 1 -> {
                if (selectedWaypoint != null) {
                    this.waypointManager.setHighlightedWaypoint(selectedWaypoint, true);
                } else {
                    y = y > VoxelConstants.getPlayer().level().getMinY() ? y : 64;
                    TreeSet<DimensionContainer> dimensions2 = new TreeSet<>();
                    dimensions2.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().level()));
                    Waypoint fakePoint = new Waypoint("", (int) (x * dimensionScale), (int) (z * dimensionScale), y, true, 1.0F, 0.0F, 0.0F, "", VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false), dimensions2);
                    this.waypointManager.setHighlightedWaypoint(fakePoint, true);
                }
            }
            case 2 -> {
                if (selectedWaypoint != null) {
                    CommandUtils.sendWaypoint(selectedWaypoint);
                } else {
                    y = y > VoxelConstants.getPlayer().level().getMinY() ? y : 64;
                    CommandUtils.sendCoordinate(x, y, z);
                }
            }
            case 3 -> {
                if (selectedWaypoint == null) {
                    if (y < VoxelConstants.getPlayer().level().getMinY()) {
                        y = (!(VoxelConstants.getPlayer().level().dimensionType().hasCeiling()) ? VoxelConstants.getPlayer().level().getMaxY() : 64);
                    }
                    VoxelConstants.playerRunTeleportCommand(x, y, z);
                    break;
                }

                y = selectedWaypoint.getY() > VoxelConstants.getPlayer().level().getMinY() ? selectedWaypoint.getY() : (!(VoxelConstants.getPlayer().level().dimensionType().hasCeiling()) ? VoxelConstants.getPlayer().level().getMaxY() : 64);
                VoxelConstants.playerRunTeleportCommand(selectedWaypoint.getX(), y, selectedWaypoint.getZ());
            }
            case 4 -> {
                if (selectedWaypoint != null) {
                    this.editClicked = true;
                    minecraft.gui.setScreen(new GuiAddWaypoint(this, selectedWaypoint, true));
                }
            }
            case 5 -> {
                if (selectedWaypoint != null) {
                    this.deleteClicked = true;
                    Component title = Component.translatable("minimap.waypoints.deleteConfirm");
                    Component explanation = Component.translatable("selectServer.deleteWarning", selectedWaypoint.name);
                    Component affirm = Component.translatable("selectServer.deleteButton");
                    Component deny = Component.translatable("gui.cancel");
                    ConfirmScreen confirmScreen = new ConfirmScreen(this, title, explanation, affirm, deny);
                    minecraft.gui.setScreen(confirmScreen);
                }
            }
            default -> VoxelConstants.getLogger().warn("unimplemented command");
        }

    }

    @Override
    public boolean isEditing() {
        return this.editClicked;
    }

    @Override
    public void accept(boolean b) {
        if (this.deleteClicked) {
            this.deleteClicked = false;
            if (b) {
                this.waypointManager.deleteWaypoint(this.selectedWaypoint);
                this.selectedWaypoint = null;
            }
        }

        if (this.editClicked) {
            this.editClicked = false;
            if (b) {
                this.waypointManager.saveWaypoints();
            }
        }

        if (this.addClicked) {
            this.addClicked = false;
            if (b) {
                this.waypointManager.addWaypoint(this.newWaypoint);
            }
        }

        minecraft.gui.setScreen(this);
    }

    private int textWidth(String string) {
        return minecraft.font.width(string);
    }

    private int textWidth(Component text) {
        return minecraft.font.width(text);
    }

    private void write(GuiGraphicsExtractor graphics, String text, float x, float y, int color, boolean shadow) {
        write(graphics, Component.nullToEmpty(text), x, y, color, shadow);
    }

    private void write(GuiGraphicsExtractor graphics, Component text, float x, float y, int color, boolean shadow) {
        graphics.text(minecraft.font, text, (int) x, (int) y, color, shadow);
    }

    private void writeCentered(GuiGraphicsExtractor graphics, String text, float x, float y, int color, boolean shadow) {
        writeCentered(graphics, Component.nullToEmpty(text), x, y, color, shadow);
    }

    private void writeCentered(GuiGraphicsExtractor graphics, Component text, float x, float y, int color, boolean shadow) {
        graphics.text(minecraft.font, text, (int) x - (textWidth(text) / 2), (int) y, color, shadow);
    }
}
