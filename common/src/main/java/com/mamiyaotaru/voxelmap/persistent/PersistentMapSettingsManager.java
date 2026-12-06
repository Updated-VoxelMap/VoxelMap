package com.mamiyaotaru.voxelmap.persistent;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.util.MathHelper;
import com.mamiyaotaru.voxelmap.gui.overridden.EnumOptionsMinimap;
import com.mamiyaotaru.voxelmap.interfaces.ISubSettingsManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;

public class PersistentMapSettingsManager implements ISubSettingsManager {
    protected int mapX;
    protected int mapZ;
    public static final int MIN_ZOOM_POWER = -7;
    public static final int MAX_ZOOM_POWER = 5;
    static final int FULL_RES_MIN_POWER = -3;
    protected float zoom = 1.0F;
    private float minZoomPower = -7.0F;
    private float maxZoomPower = 5.0F;
    protected float minZoom = 0.0078125F;
    protected float maxZoom = 32.0F;
    protected int cacheSize = 5000;
    protected boolean outputImages;
    public boolean showCoordinates = true;
    public boolean showWaypoints = true;
    public boolean showWaypointNames = true;
    public boolean showDistantWaypoints = true;
    public boolean showGrid = false;
    public boolean realisticNight = false;
    public boolean worldmap3d = false;
    public int exportArea = 0;
    public int exportScale = 1;
    public int exportUnexplored = 0;
    public boolean exportWaypoints = true;
    public boolean exportGrid = false;
    public boolean exportOverlays = true;
    public int threads = 0;

    @Override
    public void loadAll(File settingsFile) {
        try {
            BufferedReader in = new BufferedReader(new FileReader(settingsFile));

            String sCurrentLine;
            while ((sCurrentLine = in.readLine()) != null) {
                String[] curLine = sCurrentLine.split(":");
                switch (curLine[0]) {
                    case "Worldmap Zoom" -> zoom = Float.parseFloat(curLine[1]);
                    case "Worldmap Minimum Zoom" -> minZoom = Float.parseFloat(curLine[1]);
                    case "Worldmap Maximum Zoom" -> maxZoom = Float.parseFloat(curLine[1]);
                    case "Worldmap Cache Size" -> cacheSize = Integer.parseInt(curLine[1]);
                    case "Show Worldmap Coordinates" -> showCoordinates = Boolean.parseBoolean(curLine[1]);
                    case "Show Worldmap Waypoints" -> showWaypoints = Boolean.parseBoolean(curLine[1]);
                    case "Show Worldmap Waypoint Names" -> showWaypointNames = Boolean.parseBoolean(curLine[1]);
                    case "Show Worldmap Distant Waypoints" -> showDistantWaypoints = Boolean.parseBoolean(curLine[1]);
                    case "Show Worldmap Grid" -> showGrid = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap Realistic Night" -> realisticNight = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap 3D" -> worldmap3d = Boolean.parseBoolean(curLine[1]);
                    case "Output Images" -> outputImages = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap Export Area" -> exportArea = Integer.parseInt(curLine[1]);
                    case "Worldmap Export Scale" -> exportScale = Integer.parseInt(curLine[1]);
                    case "Worldmap Export Unexplored" -> exportUnexplored = Integer.parseInt(curLine[1]);
                    case "Worldmap Export Waypoints" -> exportWaypoints = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap Export Grid" -> exportGrid = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap Export Overlays" -> exportOverlays = Boolean.parseBoolean(curLine[1]);
                    case "Worldmap Threads" -> threads = Math.max(0, Integer.parseInt(curLine[1]));
                }
            }

            in.close();
        } catch (IOException ignored) {}

        minZoomPower = powerOf(minZoom);
        maxZoomPower = Math.max(minZoomPower, powerOf(maxZoom));
        minZoom = (float) Math.pow(2.0, minZoomPower);
        maxZoom = (float) Math.pow(2.0, maxZoomPower);

        bindCacheSize();
        bindZoom();
        ThreadManager.setThreads(threads);
    }

    public void setThreads(int threads) {
        this.threads = Math.max(0, threads);
        ThreadManager.setThreads(this.threads);
    }

    @Override
    public void saveAll(PrintWriter out) {
        out.println("Worldmap Zoom:" + zoom);
        out.println("Worldmap Minimum Zoom:" + minZoom);
        out.println("Worldmap Maximum Zoom:" + maxZoom);
        out.println("Worldmap Cache Size:" + cacheSize);
        out.println("Show Worldmap Coordinates:" + showCoordinates);
        out.println("Show Worldmap Waypoints:" + showWaypoints);
        out.println("Show Worldmap Waypoint Names:" + showWaypointNames);
        out.println("Show Worldmap Distant Waypoints:" + showDistantWaypoints);
        out.println("Show Worldmap Grid:" + showGrid);
        out.println("Worldmap Realistic Night:" + realisticNight);
        out.println("Worldmap 3D:" + worldmap3d);
        out.println("Worldmap Export Area:" + exportArea);
        out.println("Worldmap Export Scale:" + exportScale);
        out.println("Worldmap Export Unexplored:" + exportUnexplored);
        out.println("Worldmap Export Waypoints:" + exportWaypoints);
        out.println("Worldmap Export Grid:" + exportGrid);
        out.println("Worldmap Export Overlays:" + exportOverlays);
        out.println("Worldmap Threads:" + threads);
    }

    @Override
    public boolean getBooleanValue(EnumOptionsMinimap option) {
        return switch (option) {
            case SHOW_WORLDMAP_COORDS -> showCoordinates;
            case SHOW_WAYPOINTS -> showWaypoints && VoxelConstants.getVoxelMapInstance().getMapOptions().waypointsAllowed;
            case SHOW_WAYPOINT_NAMES -> showWaypointNames && VoxelConstants.getVoxelMapInstance().getMapOptions().waypointsAllowed;
            case SHOW_DISTANT_WAYPOINTS -> showDistantWaypoints && VoxelConstants.getVoxelMapInstance().getMapOptions().waypointsAllowed;
            case SHOW_WORLDMAP_GRID -> showGrid;

            default -> throw new IllegalArgumentException("Invalid boolean value! Add code to handle EnumOptionMinimap: " + option.getName());
        };
    }

    @Override
    public void toggleBooleanValue(EnumOptionsMinimap option) {
        switch (option) {
            case SHOW_WORLDMAP_COORDS -> showCoordinates = !showCoordinates;
            case SHOW_WAYPOINTS -> showWaypoints = !showWaypoints;
            case SHOW_WAYPOINT_NAMES -> showWaypointNames = !showWaypointNames;
            case SHOW_DISTANT_WAYPOINTS -> showDistantWaypoints = !showDistantWaypoints;
            case SHOW_WORLDMAP_GRID -> showGrid = !showGrid;

            default -> throw new IllegalArgumentException("Invalid boolean value! Add code to handle EnumOptionMinimap: " + option.getName());
        }
    }

    @Override
    public String getListValue(EnumOptionsMinimap option) {
        throw new IllegalArgumentException("Invalid list value! Add code to handle EnumOptionMinimap: " + option.getName());
    }

    @Override
    public void cycleListValue(EnumOptionsMinimap option) {
        throw new IllegalArgumentException("Invalid list value! Add code to handle EnumOptionMinimap: " + option.getName());
    }

    @Override
    public float getFloatValue(EnumOptionsMinimap option) {
        return switch (option) {
            case MIN_ZOOM -> minZoomPower;
            case MAX_ZOOM -> maxZoomPower;
            case CACHE_SIZE -> cacheSize;

            default -> throw new IllegalArgumentException("Invalid float value! Add code to handle EnumOptionMinimap: " + option.getName());
        };
    }

    @Override
    public void setFloatValue(EnumOptionsMinimap option, float value) {
        switch (option) {
            case MIN_ZOOM -> {
                minZoomPower = sliderToPower(value);
                minZoom = (float) Math.pow(2.0, minZoomPower);
                if (maxZoom < minZoom) {
                    maxZoom = minZoom;
                    maxZoomPower = minZoomPower;
                }
            }
            case MAX_ZOOM -> {
                maxZoomPower = sliderToPower(value);
                maxZoom = (float) Math.pow(2.0, maxZoomPower);
                if (minZoom > maxZoom) {
                    minZoom = maxZoom;
                    minZoomPower = maxZoomPower;
                }
            }
            case CACHE_SIZE -> {
                cacheSize = (int) (value * 5000.0F);
                cacheSize = Math.max(cacheSize, 30);
            }

            default -> throw new IllegalArgumentException("Invalid float value! Add code to handle EnumOptionMinimap: " + option.getName());
        }

        bindZoom();
        bindCacheSize();
    }

    public static float powerToSlider(int power) {
        return (power - MIN_ZOOM_POWER) / (float) (MAX_ZOOM_POWER - MIN_ZOOM_POWER);
    }

    public static int sliderToPower(float value) {
        return MathHelper.clamp_int(Math.round(value * (MAX_ZOOM_POWER - MIN_ZOOM_POWER)) + MIN_ZOOM_POWER, MIN_ZOOM_POWER, MAX_ZOOM_POWER);
    }

    static int powerOf(float zoom) {
        if (!(zoom > 0.0F)) {
            return FULL_RES_MIN_POWER;
        }
        return MathHelper.clamp_int(Math.round((float) (Math.log(zoom) / Math.log(2.0))), MIN_ZOOM_POWER, MAX_ZOOM_POWER);
    }

    static int minCacheSize(float zoom) {
        return (int) ((1600.0F / zoom / 256.0F + 4.0F) * (1100.0F / zoom / 256.0F + 3.0F) * 1.35F);
    }

    public float fullResMinZoom() {
        for (int power = FULL_RES_MIN_POWER; power < MAX_ZOOM_POWER; power++) {
            float zoom = (float) Math.pow(2.0, power);
            if (minCacheSize(zoom) <= cacheSize) {
                return zoom;
            }
        }
        return (float) Math.pow(2.0, MAX_ZOOM_POWER);
    }

    private void bindCacheSize() {
        cacheSize = Math.max(cacheSize, 30);
    }

    private void bindZoom() {
        zoom = Math.max(zoom, minZoom);
        zoom = Math.min(zoom, maxZoom);
    }
}
