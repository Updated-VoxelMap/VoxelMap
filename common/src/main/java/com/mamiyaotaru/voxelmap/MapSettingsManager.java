package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.gui.overridden.EnumOptionsMinimap;
import com.mamiyaotaru.voxelmap.interfaces.ISettingsManager;
import com.mamiyaotaru.voxelmap.interfaces.ISubSettingsManager;
import com.mamiyaotaru.voxelmap.util.MessageUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MathHelper;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public class MapSettingsManager implements ISettingsManager {
    public static final String ERROR_STRING = "§c???";
    public static MapSettingsManager instance;

    private File settingsFile;
    private final Map<String, String> fileLines = new LinkedHashMap<>();
    private final List<ISubSettingsManager> subSettingsManagers = new ArrayList<>();
    private boolean somethingChanged;

    private final int availableProcessors = Runtime.getRuntime().availableProcessors();
    public final boolean multicore = availableProcessors > 1;

    protected boolean welcome = true;
    public int zoom = 2;
    public boolean oldNorth;
    public int colorPickerMode = 0;
    protected boolean realTimeTorches;

    public boolean hide = false;
    public boolean updateNotifier = true;
    public boolean showBiome = false;
    public int coordsMode = 1;
    public int mapCorner = 1;
    public int sizeModifier = 1;
    public boolean squareMap = false;
    public boolean rotates = true;
    public boolean showWaypointBeacons = false;
    public boolean showWaypointSigns = true;
    private boolean lastWaypointBeacons = false;
    private boolean lastWaypointSigns = true;
    protected boolean showCaves = true;
    public boolean moveMapBelowStatusEffectIcons = true;
    public boolean moveScoreboardBelowMap = true;

    public boolean dynamicLighting = true;
    public boolean heightmap = multicore;
    public boolean slopemap = true;
    public boolean waterTransparency = multicore;
    public boolean blockTransparency = multicore;
    public boolean biomes = multicore;
    public int biomeOverlay = 0;
    public boolean chunkGrid = false;
    public boolean slimeChunks = false;
    public boolean worldBorder = true;
    public boolean filtering = false;
    public String teleportCommand = "tp %p %x %y %z";
    public String serverTeleportCommand;
    public String serverWorldDisplayName;

    public int waypointSort = 1;
    public int maxWaypointDisplayDistance = -1;
    public float waypointSignScale = 1.0F;
    public int deathpoints = 1;
    public int deathpointsKeep = 1;
    public int deathpointsShown = -1;
    public boolean showRegions = true;
    public boolean showMarkers = true;
    public boolean showLivePlayers = true;
    public boolean showLivePlayerNames = true;
    public boolean minimapFromCache = true;
    public double netherScale = 0.0;
    public boolean showOtherDimensionWaypoints = false;
    public boolean pathTrail = false;
    public int map3dCapture = 1;
    public boolean map3dTextured = true;
    public int map3dRadius = 8;
    public int waypointDistanceConversion = 1;
    public int waypointSignLayout = 1;
    public boolean highlightSignOnFocus = true;

    public boolean showUnderMenus;
    public Boolean cavesAllowed = true;
    public boolean worldmapAllowed = true;
    public boolean minimapAllowed = true;
    public boolean waypointsAllowed = true;
    public boolean deathWaypointAllowed = true;
    public boolean regionsAllowed = true;
    public boolean markersAllowed = true;
    public boolean minimapCacheAllowed = true;
    public boolean caveViewAllowed = true;
    public boolean map3dAllowed = true;
    public Double serverNetherScale;

    public KeyBinding keyBindZoom;
    public KeyBinding keyBindFullscreen;
    public KeyBinding keyBindMenu;
    public KeyBinding keyBindWaypointMenu;
    public KeyBinding keyBindWaypoint;
    public KeyBinding keyBindMobToggle;
    public KeyBinding keyBindWaypointToggle;
    public KeyBinding keyBindMinimapToggle;
    public final KeyBinding[] keyBindings;

    public MapSettingsManager() {
        instance = this;
        String category = "key.category.voxelmap.controls.title";

        keyBindings = new KeyBinding[] {
                keyBindZoom = new KeyBinding("key.minimap.zoom", Keyboard.KEY_Z, category),
                keyBindFullscreen = new KeyBinding("key.minimap.toggleFullscreen", Keyboard.KEY_X, category),
                keyBindMenu = new KeyBinding("key.minimap.voxelmapMenu", Keyboard.KEY_M, category),
                keyBindWaypointMenu = new KeyBinding("key.minimap.waypointMenu", Keyboard.KEY_U, category),
                keyBindWaypoint = new KeyBinding("key.minimap.waypointHotkey", Keyboard.KEY_N, category),
                keyBindMobToggle = new KeyBinding("key.minimap.toggleMobs", Keyboard.KEY_NONE, category),
                keyBindWaypointToggle = new KeyBinding("key.minimap.toggleInGameWaypoints", Keyboard.KEY_NONE, category),
                keyBindMinimapToggle = new KeyBinding("key.minimap.toggleMinimap", Keyboard.KEY_H, category)
        };
        for (KeyBinding keyBinding : keyBindings) {
            ClientRegistry.registerKeyBinding(keyBinding);
        }
        VoxelConstants.getMinecraft().gameSettings.loadOptions();
    }

    public void addSubSettingsManager(ISubSettingsManager subSettingsManager) {
        subSettingsManagers.add(subSettingsManager);
    }

    @Override
    public void loadAll() {
        settingsFile = new File(VoxelConstants.getMinecraft().mcDataDir, "config/voxelmap.properties");

        try {
            if (settingsFile.exists()) {
                BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(settingsFile), StandardCharsets.UTF_8.newDecoder()));
                String sCurrentLine;
                fileLines.clear();
                while ((sCurrentLine = in.readLine()) != null) {
                    int separator = sCurrentLine.indexOf(':');
                    if (separator > 0) {
                        fileLines.put(sCurrentLine.substring(0, separator), sCurrentLine.substring(separator + 1));
                    }
                    String[] curLine = sCurrentLine.split(":");
                    switch (curLine[0]) {
                        case "Welcome Message" -> welcome = Boolean.parseBoolean(curLine[1]);
                        case "Zoom Level" -> zoom = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 4);
                        case "Old North" -> oldNorth = Boolean.parseBoolean(curLine[1]);
                        case "Color Picker Mode" -> colorPickerMode = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 1);
                        case "Real Time Torch Flicker" -> realTimeTorches = Boolean.parseBoolean(curLine[1]);

                        case "Hide Minimap" -> hide = Boolean.parseBoolean(curLine[1]);
                        case "Update Notifier" -> updateNotifier = Boolean.parseBoolean(curLine[1]);
                        case "Display Biome" -> showBiome = Boolean.parseBoolean(curLine[1]);
                        case "Display Coordinates" -> coordsMode = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 2);
                        case "Map Corner" -> mapCorner = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 3);
                        case "Map Size" -> sizeModifier = MathHelper.clamp_int(Integer.parseInt(curLine[1]), -1, 4);
                        case "Square Map" -> squareMap = Boolean.parseBoolean(curLine[1]);
                        case "Rotation" -> rotates = Boolean.parseBoolean(curLine[1]);
                        case "Waypoint Beacons" -> showWaypointBeacons = Boolean.parseBoolean(curLine[1]);
                        case "Waypoint Signs" -> showWaypointSigns = Boolean.parseBoolean(curLine[1]);
                        case "Enable Cave Mode" -> showCaves = Boolean.parseBoolean(curLine[1]);
                        case "Move Map Below Status Effect Icons" -> moveMapBelowStatusEffectIcons = Boolean.parseBoolean(curLine[1]);
                        case "Move Scoreboard Below Map" -> moveScoreboardBelowMap = Boolean.parseBoolean(curLine[1]);

                        case "Dynamic Lighting" -> dynamicLighting = Boolean.parseBoolean(curLine[1]);
                        case "Height Map" -> heightmap = Boolean.parseBoolean(curLine[1]);
                        case "Slope Map" -> slopemap = Boolean.parseBoolean(curLine[1]);
                        case "Water Transparency" -> waterTransparency = Boolean.parseBoolean(curLine[1]);
                        case "Block Transparency" -> blockTransparency = Boolean.parseBoolean(curLine[1]);
                        case "Biomes" -> biomes = Boolean.parseBoolean(curLine[1]);
                        case "Biome Overlay" -> biomeOverlay = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 2);
                        case "Chunk Grid" -> chunkGrid = Boolean.parseBoolean(curLine[1]);
                        case "Slime Chunks" -> slimeChunks = Boolean.parseBoolean(curLine[1]);
                        case "World Border" -> worldBorder = Boolean.parseBoolean(curLine[1]);
                        case "Filtering" -> filtering = Boolean.parseBoolean(curLine[1]);
                        case "Teleport Command" -> teleportCommand = curLine[1];

                        case "Waypoint Sort By" -> waypointSort = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 1, 4);
                        case "Waypoint Max Distance" -> maxWaypointDisplayDistance = MathHelper.clamp_int(Integer.parseInt(curLine[1]), -1, 10000);
                        case "Waypoint Sign Scale" -> waypointSignScale = MathHelper.clamp_float(Float.parseFloat(curLine[1]), 0.5F, 1.5F);
                        case "Deathpoints" -> {
                            deathpoints = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 2);
                            if (deathpoints == 2) {
                                deathpoints = 1;
                                deathpointsKeep = -1;
                            }
                        }
                        case "Deathpoints Keep" -> deathpointsKeep = MathHelper.clamp_int(Integer.parseInt(curLine[1]), -1, 100);
                        case "Deathpoints Shown" -> deathpointsShown = MathHelper.clamp_int(Integer.parseInt(curLine[1]), -1, 100);
                        case "Show Server Regions" -> showRegions = Boolean.parseBoolean(curLine[1]);
                        case "Show Server Markers" -> showMarkers = Boolean.parseBoolean(curLine[1]);
                        case "Show Live Players" -> showLivePlayers = Boolean.parseBoolean(curLine[1]);
                        case "Show Live Player Names" -> showLivePlayerNames = Boolean.parseBoolean(curLine[1]);
                        case "Minimap From Cache" -> minimapFromCache = Boolean.parseBoolean(curLine[1]);
                        case "Nether Scale" -> netherScale = MathHelper.clamp_double(Double.parseDouble(curLine[1]), 0.0, 1024.0);
                        case "Show Other Dimension Waypoints" -> showOtherDimensionWaypoints = Boolean.parseBoolean(curLine[1]);
                        case "Path Trail" -> pathTrail = Boolean.parseBoolean(curLine[1]);
                        case "3D Capture" -> map3dCapture = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 3);
                        case "3D Textured" -> map3dTextured = Boolean.parseBoolean(curLine[1]);
                        case "3D Radius" -> map3dRadius = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 2, 16);
                        case "Waypoint Distance Unit Conversion" -> waypointDistanceConversion = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 2);
                        case "Waypoint Sign Layout" -> waypointSignLayout = MathHelper.clamp_int(Integer.parseInt(curLine[1]), 0, 3);
                        case "Highlight Sign on Focus" -> highlightSignOnFocus = Boolean.parseBoolean(curLine[1]);

                    }
                }
                for (ISubSettingsManager subSettingsManager : subSettingsManagers) {
                    subSettingsManager.loadAll(settingsFile);
                }

                in.close();
            }

            saveAll();
        } catch (IOException exception) {
            VoxelConstants.getLogger().error(exception);
        }

    }

    @Override
    public void saveAll() {
        File settingsFileDir = new File(VoxelConstants.getMinecraft().mcDataDir, "/config/");
        if (!settingsFileDir.exists()) {
            settingsFileDir.mkdirs();
        }

        settingsFile = new File(settingsFileDir, "voxelmap.properties");

        try {
            StringWriter written = new StringWriter();
            PrintWriter out = new PrintWriter(written);

            out.println("Welcome Message:" + welcome);
            out.println("Zoom Level:" + zoom);
            out.println("Old North:" + oldNorth);
            out.println("Color Picker Mode:" + colorPickerMode);

            out.println("Hide Minimap:" + hide);
            out.println("Update Notifier:" + updateNotifier);
            out.println("Display Biome:" + showBiome);
            out.println("Display Coordinates:" + coordsMode);
            out.println("Map Corner:" + mapCorner);
            out.println("Map Size:" + sizeModifier);
            out.println("Square Map:" + squareMap);
            out.println("Rotation:" + rotates);
            out.println("Waypoint Beacons:" + showWaypointBeacons);
            out.println("Waypoint Signs:" + showWaypointSigns);
            out.println("Enable Cave Mode:" + showCaves);
            out.println("Move Map Below Status Effect Icons:" + moveMapBelowStatusEffectIcons);
            out.println("Move Scoreboard Below Map:" + moveScoreboardBelowMap);

            out.println("Dynamic Lighting:" + dynamicLighting);
            out.println("Height Map:" + heightmap);
            out.println("Slope Map:" + slopemap);
            out.println("Water Transparency:" + waterTransparency);
            out.println("Block Transparency:" + blockTransparency);
            out.println("Biomes:" + biomes);
            out.println("Biome Overlay:" + biomeOverlay);
            out.println("Chunk Grid:" + chunkGrid);
            out.println("Slime Chunks:" + slimeChunks);
            out.println("World Border:" + worldBorder);
            out.println("Filtering:" + filtering);
            out.println("Teleport Command:" + teleportCommand);

            out.println("Waypoint Sort By:" + waypointSort);
            out.println("Waypoint Max Distance:" + maxWaypointDisplayDistance);
            out.println("Waypoint Sign Scale:" + waypointSignScale);
            out.println("Deathpoints:" + deathpoints);
            out.println("Deathpoints Keep:" + deathpointsKeep);
            out.println("Deathpoints Shown:" + deathpointsShown);
            out.println("Show Server Regions:" + showRegions);
            out.println("Show Server Markers:" + showMarkers);
            out.println("Show Live Players:" + showLivePlayers);
            out.println("Show Live Player Names:" + showLivePlayerNames);
            out.println("Minimap From Cache:" + minimapFromCache);
            out.println("Nether Scale:" + netherScale);
            out.println("Show Other Dimension Waypoints:" + showOtherDimensionWaypoints);
            out.println("Path Trail:" + pathTrail);
            out.println("3D Capture:" + map3dCapture);
            out.println("3D Textured:" + map3dTextured);
            out.println("3D Radius:" + map3dRadius);
            out.println("Waypoint Distance Unit Conversion:" + waypointDistanceConversion);
            out.println("Waypoint Sign Layout:" + waypointSignLayout);
            out.println("Highlight Sign on Focus:" + highlightSignOnFocus);

            for (ISubSettingsManager subSettingsManager : subSettingsManagers) {
                subSettingsManager.saveAll(out);
            }

            out.flush();
            Set<String> writtenKeys = new HashSet<>();
            for (String line : written.toString().split("\\R")) {
                int separator = line.indexOf(':');
                if (separator > 0) {
                    writtenKeys.add(line.substring(0, separator));
                }
            }
            for (Map.Entry<String, String> entry : fileLines.entrySet()) {
                if (!writtenKeys.contains(entry.getKey())) {
                    out.println(entry.getKey() + ":" + entry.getValue());
                }
            }

            out.close();
            PrintWriter fileOut = new PrintWriter(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(settingsFile), StandardCharsets.UTF_8.newEncoder())));
            fileOut.print(written);
            fileOut.close();
        } catch (FileNotFoundException exception) {
            VoxelConstants.getLogger().error(exception);
            MessageUtils.chatInfo("§EError Saving Settings " + exception.getLocalizedMessage());
        }
    }

    @Override
    public boolean getBooleanValue(EnumOptionsMinimap option) {
        return switch (option) {
            case WELCOME_SCREEN -> welcome;
            case OLD_NORTH -> oldNorth;

            case HIDE_MINIMAP -> hide || !minimapAllowed;
            case UPDATE_NOTIFIER -> updateNotifier;
            case SHOW_BIOME -> showBiome;
            case SQUARE_MAP -> squareMap;
            case ROTATES -> rotates;
            case CAVE_MODE -> cavesAllowed && showCaves;
            case MOVE_MAP_BELOW_STATUS_EFFECT_ICONS -> moveMapBelowStatusEffectIcons;
            case MOVE_SCOREBOARD_BELOW_MAP -> moveScoreboardBelowMap;

            case DYNAMIC_LIGHTING -> dynamicLighting;
            case WATER_TRANSPARENCY -> waterTransparency;
            case BLOCK_TRANSPARENCY -> blockTransparency;
            case BIOMES -> biomes;
            case CHUNK_GRID -> chunkGrid;
            case SLIME_CHUNKS -> slimeChunks;
            case WORLD_BORDER -> worldBorder;
            case FILTERING -> filtering;

            case HIGHLIGHT_SIGN_ON_FOCUS -> highlightSignOnFocus;

            default -> throw new IllegalArgumentException("Invalid boolean value! Add code to handle EnumOptionMinimap: " + option.getName());
        };
    }

    @Override
    public void toggleBooleanValue(EnumOptionsMinimap option) {
        switch (option) {
            case WELCOME_SCREEN -> welcome = !welcome;
            case OLD_NORTH -> oldNorth = !oldNorth;

            case HIDE_MINIMAP -> hide = !hide;
            case UPDATE_NOTIFIER -> updateNotifier = !updateNotifier;
            case SHOW_BIOME -> showBiome = !showBiome;
            case SQUARE_MAP -> squareMap = !squareMap;
            case ROTATES -> rotates = !rotates;
            case CAVE_MODE -> showCaves = !showCaves;
            case MOVE_MAP_BELOW_STATUS_EFFECT_ICONS -> moveMapBelowStatusEffectIcons = !moveMapBelowStatusEffectIcons;
            case MOVE_SCOREBOARD_BELOW_MAP -> moveScoreboardBelowMap = !moveScoreboardBelowMap;

            case DYNAMIC_LIGHTING -> dynamicLighting = !dynamicLighting;
            case WATER_TRANSPARENCY -> waterTransparency = !waterTransparency;
            case BLOCK_TRANSPARENCY -> blockTransparency = !blockTransparency;
            case BIOMES -> biomes = !biomes;
            case CHUNK_GRID -> chunkGrid = !chunkGrid;
            case SLIME_CHUNKS -> slimeChunks = !slimeChunks;
            case WORLD_BORDER -> worldBorder = !worldBorder;
            case FILTERING -> filtering = !filtering;

            case HIGHLIGHT_SIGN_ON_FOCUS -> highlightSignOnFocus = !highlightSignOnFocus;

            default -> throw new IllegalArgumentException("Invalid boolean value! Add code to handle EnumOptionMinimap: " + option.getName());
        }

        somethingChanged = true;
    }

    @Override
    public String getListValue(EnumOptionsMinimap option) {
        switch (option) {
            case COLOR_PICKER_MODE -> {
                return parseListValue(0, colorPickerMode,
                        I18n.format("options.minimap.colorPickerMode.simple"),
                        I18n.format("options.minimap.colorPickerMode.full"));
            }

            case SHOW_COORDS -> {
                return parseListValue(0, coordsMode,
                        I18n.format("options.off"),
                        I18n.format("options.minimap.showCoordinates.classic"),
                        I18n.format("options.minimap.showCoordinates.horizontal"));
            }
            case LOCATION -> {
                return parseListValue(0, mapCorner,
                        I18n.format("options.minimap.location.topLeft"),
                        I18n.format("options.minimap.location.topRight"),
                        I18n.format("options.minimap.location.bottomRight"),
                        I18n.format("options.minimap.location.bottomLeft"));
            }
            case SIZE -> {
                return parseListValue(-1, sizeModifier,
                        I18n.format("options.minimap.size.small"),
                        I18n.format("options.minimap.size.medium"),
                        I18n.format("options.minimap.size.large"),
                        I18n.format("options.minimap.size.xl"),
                        I18n.format("options.minimap.size.xxl"),
                        I18n.format("options.minimap.size.xxxl"));
            }
            case IN_GAME_WAYPOINTS -> {
                if (waypointsAllowed && showWaypointBeacons && showWaypointSigns) {
                    return I18n.format("options.minimap.inGameWaypoints.both");
                } else if (waypointsAllowed && showWaypointBeacons) {
                    return I18n.format("options.minimap.inGameWaypoints.beacons");
                } else if (waypointsAllowed && showWaypointSigns) {
                    return I18n.format("options.minimap.inGameWaypoints.signs");
                }
                return I18n.format("options.off");
            }

            case TERRAIN_DEPTH -> {
                if (slopemap && heightmap) {
                    return I18n.format("options.minimap.terrain.both");
                } else if (heightmap) {
                    return I18n.format("options.minimap.terrain.height");
                } else if (slopemap) {
                    return I18n.format("options.minimap.terrain.slope");
                }
                return I18n.format("options.off");
            }
            case BIOME_OVERLAY -> {
                return parseListValue(0, biomeOverlay,
                        I18n.format("options.off"),
                        I18n.format("options.minimap.biomeOverlay.solid"),
                        I18n.format("options.minimap.biomeOverlay.transparent"));
            }

            case DEATHPOINTS -> {
                return parseListValue(0, deathpoints,
                        I18n.format("options.off"),
                        I18n.format("options.minimap.waypoints.deathpoints.mostRecent"),
                        I18n.format("options.minimap.waypoints.deathpoints.all"));
            }
            case WAYPOINT_DISTANCE_UNIT_CONVERSION -> {
                return parseListValue(0, waypointDistanceConversion,
                        I18n.format("options.off"),
                        I18n.format("options.minimap.waypoints.distanceUnitConversion.from1000m"),
                        I18n.format("options.minimap.waypoints.distanceUnitConversion.from10000m"));
            }
            case WAYPOINT_SIGN_LAYOUT -> {
                return parseListValue(0, waypointSignLayout,
                        I18n.format("options.off"),
                        I18n.format("test_default"),
                        I18n.format("test_classic_top"),
                        I18n.format("test_classic_bottom"));
            }

            default -> throw new IllegalArgumentException("Invalid list value! Add code to handle EnumOptionMinimap: " + option.getName());
        }
    }

    @Override
    public void cycleListValue(EnumOptionsMinimap option) {
        switch (option) {
            case COLOR_PICKER_MODE -> colorPickerMode = cycleInRange(colorPickerMode, 0, 1);

            case SHOW_COORDS -> coordsMode = cycleInRange(coordsMode, 0, 2);
            case LOCATION -> mapCorner = cycleInRange(mapCorner, 0, 3);
            case SIZE -> sizeModifier = cycleInRange(sizeModifier, -1, 4);
            case IN_GAME_WAYPOINTS -> {
                if (showWaypointBeacons && showWaypointSigns) {
                    showWaypointBeacons = false;
                    showWaypointSigns = false;
                } else if (showWaypointBeacons) {
                    showWaypointBeacons = false;
                    showWaypointSigns = true;
                } else if (showWaypointSigns) {
                    showWaypointBeacons = true;
                } else {
                    showWaypointBeacons = true;
                }
            }

            case TERRAIN_DEPTH -> {
                if (slopemap && heightmap) {
                    slopemap = false;
                    heightmap = false;
                } else if (slopemap) {
                    slopemap = false;
                    heightmap = true;
                } else if (heightmap) {
                    slopemap = true;
                } else {
                    slopemap = true;
                }
            }
            case BIOME_OVERLAY -> biomeOverlay = cycleInRange(biomeOverlay, 0, 2);

            case DEATHPOINTS -> deathpoints = cycleInRange(deathpoints, 0, 2);
            case WAYPOINT_DISTANCE_UNIT_CONVERSION -> waypointDistanceConversion = cycleInRange(waypointDistanceConversion, 0, 2);
            case WAYPOINT_SIGN_LAYOUT -> waypointSignLayout = cycleInRange(waypointSignLayout, 0, 3);

            default -> throw new IllegalArgumentException("Invalid list value! Add code to handle EnumOptionMinimap: " + option.getName());
        }

        somethingChanged = true;
    }

    @Override
    public float getFloatValue(EnumOptionsMinimap option) {
        return switch (option) {
            case ZOOM -> zoom;

            case WAYPOINT_DISTANCE -> maxWaypointDisplayDistance;
            case WAYPOINT_SIGN_SCALE -> waypointSignScale;

            default -> throw new IllegalArgumentException("Invalid float value! Add code to handle EnumOptionMinimap: " + option.getName());
        };
    }

    @Override
    public void setFloatValue(EnumOptionsMinimap option, float value) {
        switch (option) {
            case WAYPOINT_DISTANCE -> {
                float distance = 50.0F + value * (10001.0F - 50.0F);
                if (distance > 10000.0F) {
                    distance = -1.0F;
                }

                maxWaypointDisplayDistance = (int) distance;
            }
            case WAYPOINT_SIGN_SCALE -> {
                int stepCount = 100;
                float value2 = Math.round(value * stepCount) / (float) stepCount;

                waypointSignScale = 0.5F + value2 * (1.5F - 0.5F);
            }

            default -> throw new IllegalArgumentException("Invalid float value! Add code to handle EnumOptionMinimap: " + option.getName());
        }

        somethingChanged = true;
    }

    public static int cycleInRange(int current, int min, int max) {
        return current >= max ? min : current + 1;
    }

    public static String parseListValue(int base, int value, String... names) {
        int i = value - base;
        if (i >= 0 && i < names.length) {
            return names[i];
        }
        return ERROR_STRING;
    }

    public void toggleIngameWaypoints() {
        if (!showWaypointBeacons && !showWaypointSigns) {
            showWaypointBeacons = lastWaypointBeacons;
            showWaypointSigns = lastWaypointSigns;
        } else {
            lastWaypointBeacons = showWaypointBeacons;
            lastWaypointSigns = showWaypointSigns;
            showWaypointBeacons = false;
            showWaypointSigns = false;
        }
    }

    public void setKeyBinding(KeyBinding keyBinding, int keyCode) {
        keyBinding.setKeyCode(sanitizeKey(keyCode));
        VoxelConstants.getMinecraft().gameSettings.saveOptions();
        saveAll();
    }

    static int sanitizeKey(int keyCode) {
        if (keyCode >= Keyboard.KEYBOARD_SIZE || keyCode < -100) {
            return Keyboard.KEY_NONE;
        }

        return keyCode;
    }

    public String getKeyBindingDescription(int keybindIndex) {
        String rawName = keyBindings[keybindIndex].getKeyDescription();
        if (rawName.equals("key.minimap.voxelmapMenu")) {
            return I18n.format("key.minimap.menu");
        }

        return I18n.format(rawName);
    }

    public IChatComponent getKeybindDisplayString(int keybindIndex) {
        KeyBinding keyBinding = keyBindings[keybindIndex];
        return getKeybindDisplayString(keyBinding);
    }

    public IChatComponent getKeybindDisplayString(KeyBinding keyBinding) {
        return new ChatComponentText(net.minecraft.client.settings.GameSettings.getKeyDisplayString(keyBinding.getKeyCode()));
    }

    public boolean isWelcomeTutorialPending() {
        return welcome;
    }

    public void completeWelcomeTutorial() {
        if (welcome) {
            welcome = false;
            saveAll();
        }
    }

    public void setWaypointSort(int sort) {
        if (sort != waypointSort && sort != -waypointSort) {
            waypointSort = sort;
        } else {
            waypointSort = -waypointSort;
        }

    }

    public boolean isChanged() {
        if (somethingChanged) {
            somethingChanged = false;
            return true;
        } else {
            return false;
        }
    }

    /** Marks settings changed when a typed UI adapter updates a public setting directly. */
    public void markChanged() {
        somethingChanged = true;
    }

    public double netherScaleOverride() {
        if (serverNetherScale != null && serverNetherScale > 0.0) {
            return serverNetherScale;
        }
        return netherScale;
    }

    public boolean regionsShown() {
        return regionsAllowed && showRegions;
    }

    public boolean markersShown() {
        return markersAllowed && showMarkers;
    }

    public boolean minimapCacheShown() {
        return minimapCacheAllowed && minimapFromCache;
    }

    public boolean isCaveModeShown() {
        return showCaves;
    }

    public void setCaveModeShown(boolean showCaves) {
        this.showCaves = showCaves;
        markChanged();
    }
}
