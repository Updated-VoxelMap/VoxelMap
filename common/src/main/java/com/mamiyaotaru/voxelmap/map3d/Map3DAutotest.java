package com.mamiyaotaru.voxelmap.map3d;

import org.lwjgl.input.Keyboard;
import com.github.bsideup.jabel.Desugar;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.overridden.ContainerEventHandler;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.util.DimensionManager;
import com.mamiyaotaru.voxelmap.persistent.GuiPersistentMap;
import com.mamiyaotaru.voxelmap.persistent.PersistentMapSettingsManager;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ScreenShotHelper;

public final class Map3DAutotest {
    private static final Properties CONFIG = load();
    public static final boolean ENABLED = CONFIG.getProperty("voxelmap.autotest") != null;
    private static final File OUT = new File(CONFIG.getProperty("voxelmap.autotest.out", "."));
    private static final double START_X = Double.parseDouble(CONFIG.getProperty("voxelmap.autotest.x", "0"));
    private static final double START_Z = Double.parseDouble(CONFIG.getProperty("voxelmap.autotest.z", "300"));
    private static final long SETTLE_TIMEOUT = 45000L;
    private static final Step[] STEPS = {
        new Step("cold", 0, 0, 0, 0, 0),
        new Step("pan_slow", 0, -300, 6000, 0, 0),
        new Step("pan_fast_back", 0, 1500, 2000, 0, 0),
        new Step("pan_side", 1000, 0, 3000, 0, 0),
        new Step("pan_side_back", -1000, 0, 3000, 0, 0),
        new Step("zoom_out", 0, 0, 0, -4, 0),
        new Step("zoom_in", 0, 0, 0, 4, 0),
        new Step("rotate", 0, 0, 0, 0, 1),
        new Step("pan_fast_rotated", 0, -1500, 2000, 0, 0),
        new Step("pan_diag_zoomed_out", 400, 600, 4000, -3, 0),
    };


    private static Properties load() {
        Properties properties = new Properties();
        properties.putAll(System.getProperties());
        File file = new File("voxelmap/autotest.properties");
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath())) {
                properties.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return properties;
    }

    @Desugar
    private record Step(String name, double panX, double panY, long millis, int zoomNotches, int rotate) {
    }

    private static final boolean UI = "ui".equals(CONFIG.getProperty("voxelmap.autotest.mode"));
    private static long uiStart;
    private static int uiPhase;

    private static void uiTick(Minecraft minecraft) {
        long elapsed = System.currentTimeMillis() - uiStart;
        if (uiPhase == 0 && elapsed > 6000) {
            uiPhase = 1;
            shot("ui_2d");
        } else if (uiPhase == 1 && elapsed > 8000) {
            uiPhase = 2;
            VoxelConstants.getVoxelMapInstance().getPersistentMapOptions().worldmap3d = true;
        } else if (uiPhase == 2 && elapsed > 20000) {
            uiPhase = 3;
            shot("ui_3d");
        } else if (uiPhase == 3 && elapsed > 23000) {
            finished = true;
            minecraft.shutdown();
        }
    }

    private static final boolean ZOOM = "zoom".equals(CONFIG.getProperty("voxelmap.autotest.mode"));
    private static final float[] ZOOM_LEVELS = { 0.125F, 1.0F / 32.0F, 1.0F / 128.0F, 1.0F / 128.0F, 1.0F / 32.0F, 0.125F, 1.0F / 12.0F };
    private static final String[] ZOOM_NAMES = { "z0125", "z1_32", "z1_128", "z1_128_reopen", "z1_32_grid", "z0125_back", "z1_12" };
    private static int zoomStep = -1;
    private static int zoomPhase;
    private static long zoomPhaseStart;
    private static long zoomFilledSince;
    private static long zoomFillMs;
    private static boolean zoomShotMid;
    private static final java.util.List<Long> zoomStill = new java.util.ArrayList<>();
    private static final java.util.List<Long> zoomPan = new java.util.ArrayList<>();

    private static void setField(Object target, String name, float value) {
        try {
            java.lang.reflect.Field f = GuiPersistentMap.class.getDeclaredField(name);
            f.setAccessible(true);
            f.setFloat(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static long pct(java.util.List<Long> values, double p) {
        if (values.isEmpty()) {
            return -1;
        }
        java.util.List<Long> sorted = new java.util.ArrayList<>(values);
        java.util.Collections.sort(sorted);
        return sorted.get(Math.min(sorted.size() - 1, (int) (sorted.size() * p)));
    }

    private static void startZoomStep(Minecraft minecraft, GuiPersistentMap gui, long now) {
        zoomStep++;
        if (zoomStep >= ZOOM_LEVELS.length) {
            finished = true;
            summary.close();
            csv.close();
            tell(minecraft::shutdown);
            return;
        }
        PersistentMapSettingsManager options = VoxelConstants.getVoxelMapInstance().getPersistentMapOptions();
        options.showGrid = ZOOM_NAMES[zoomStep].endsWith("grid");
        if (ZOOM_NAMES[zoomStep].endsWith("reopen")) {
            minecraft.displayGuiScreen(new GuiPersistentMap(null));
            zoomPhase = -1;
            return;
        }
        applyZoom(gui, now);
    }

    private static void applyZoom(GuiPersistentMap gui, long now) {
        setField(gui, "zoom", ZOOM_LEVELS[zoomStep]);
        setField(gui, "zoomStart", ZOOM_LEVELS[zoomStep]);
        setField(gui, "zoomGoal", ZOOM_LEVELS[zoomStep]);
        setField(gui, "mapCenterX", (float) START_X);
        setField(gui, "mapCenterZ", (float) START_Z);
        zoomPhase = 0;
        zoomPhaseStart = now;
        zoomFilledSince = -1;
        zoomShotMid = false;
        zoomStill.clear();
        zoomPan.clear();
    }

    public static void frame2d(GuiPersistentMap gui) {
        if (!ZOOM || finished || !opened) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        long now = System.currentTimeMillis();
        long dt = now - lastFrame;
        lastFrame = now;
        if (zoomStep < 0) {
            start = now;
            startZoomStep(minecraft, gui, now);
            return;
        }
        if (zoomPhase == -1) {
            applyZoom(gui, now);
            return;
        }
        long[] stats = gui.autotestStats();
        boolean full = ZOOM_LEVELS[zoomStep] >= 0.125F;
        boolean filled = full ? stats[0] > 0 && stats[1] == 0 : stats[2] == 0 && stats[4] == 0 && stats[3] > 0;
        long heap = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20;
        csv.println((now - start) + "," + ZOOM_NAMES[zoomStep] + "," + zoomPhase + "," + dt + "," + stats[0] + "," + stats[1] + "," + stats[2] + "," + stats[3] + "," + stats[4] + "," + heap);
        String name = ZOOM_NAMES[zoomStep];
        if (zoomPhase == 0) {
            if (filled && zoomFilledSince < 0) {
                zoomFilledSince = now;
            } else if (!filled) {
                zoomFilledSince = -1;
            }
            if (filled && now - zoomFilledSince > 500 || now - zoomPhaseStart > 300000L) {
                zoomFillMs = filled ? zoomFilledSince - zoomPhaseStart : -1;
                frameShot(name + "_filled");
                zoomPhase = 1;
                zoomPhaseStart = now;
            }
        } else if (zoomPhase == 1) {
            zoomStill.add(dt);
            if (now - zoomPhaseStart > 3000) {
                zoomPhase = 2;
                zoomPhaseStart = now;
            }
        } else {
            zoomPan.add(dt);
            float zoom = ZOOM_LEVELS[zoomStep];
            float x = (float) START_X + (now - zoomPhaseStart) * 0.15F / zoom;
            setField(gui, "mapCenterX", x);
            if (!zoomShotMid && now - zoomPhaseStart > 2000) {
                zoomShotMid = true;
                frameShot(name + "_pan_mid");
            }
            if (now - zoomPhaseStart > 4000) {
                long heapAfterGc = 0;
                for (java.lang.management.MemoryPoolMXBean pool : java.lang.management.ManagementFactory.getMemoryPoolMXBeans()) {
                    if (pool.getType() == java.lang.management.MemoryType.HEAP && pool.getCollectionUsage() != null) {
                        heapAfterGc += pool.getCollectionUsage().getUsed();
                    }
                }
                heapAfterGc >>= 20;
                summary.println(name + "," + zoom + "," + zoomFillMs + "," + pct(zoomStill, 0.5) + "," + pct(zoomStill, 0.95) + "," + pct(zoomPan, 0.5) + "," + pct(zoomPan, 0.95) + "," + pct(zoomPan, 1.0) + "," + heap + "," + heapAfterGc + "," + stats[0] + "," + stats[3]);
                summary.flush();
                csv.flush();
                startZoomStep(minecraft, gui, now);
            }
        }
    }

    private static final boolean SCEN = "scenario".equals(CONFIG.getProperty("voxelmap.autotest.mode"));
    private static final double NX = Double.parseDouble(CONFIG.getProperty("voxelmap.autotest.nx", "300"));
    private static final double NZ = Double.parseDouble(CONFIG.getProperty("voxelmap.autotest.nz", "300"));
    private static final double NY = Double.parseDouble(CONFIG.getProperty("voxelmap.autotest.ny", "80"));
    private static long scenAt;
    private static int scenStep;
    private static PrintWriter scenLog;

    private static void log(String line) {
        scenLog.println(System.currentTimeMillis() + " " + line);
        scenLog.flush();
    }

    private static void listing(String tag) {
        File root = new File(Minecraft.getMinecraft().mcDataDir, "saves/" + CONFIG.getProperty("voxelmap.autotest.world", "map3dtest") + "/data/voxelmap");
        try (java.util.stream.Stream<java.nio.file.Path> walk = Files.walk(root.toPath())) {
            walk.filter(Files::isRegularFile).sorted().forEach(path -> {
                try {
                    log("LIST " + tag + " " + root.toPath().relativize(path) + " " + Files.size(path) + " " + Files.getLastModifiedTime(path).toMillis());
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object field(Object target, String name) {
        try {
            java.lang.reflect.Field f = GuiPersistentMap.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void key(Minecraft minecraft, int code, int mods) {
        ((GuiScreenMinimap) minecraft.currentScreen).keyPressed(code, 0, mods);
    }

    private static void panelState(Minecraft minecraft, String tag) {
        Object panel = field(minecraft.currentScreen, "exportPanel");
        Object focused = panel == null ? null : ((ContainerEventHandler) panel).getFocused();
        log("STATE " + tag + " panel=" + (panel != null) + " focused=" + (focused == null ? "none" : focused.getClass().getSimpleName() + ":" + focused));
    }

    private static void command(Minecraft minecraft, String cmd) {
        minecraft.thePlayer.sendChatMessage("/" + cmd);
    }

    private static void openMap(Minecraft minecraft, boolean threeD) {
        VoxelConstants.getVoxelMapInstance().getPersistentMapOptions().worldmap3d = threeD;
        minecraft.displayGuiScreen(new GuiPersistentMap(null));
    }

    private static void scenTick(Minecraft minecraft) {
        long now = System.currentTimeMillis();
        if (now < scenAt) {
            return;
        }
        long wait = 1500;
        log("POS step=" + scenStep + " dim=" + DimensionManager.identifier(minecraft.theWorld) + " " + (minecraft.thePlayer.posX + "," + minecraft.thePlayer.boundingBox.minY + "," + minecraft.thePlayer.posZ) + " chunks=" + minecraft.theWorld.getChunkProvider().makeString());
        try {
            switch (scenStep) {
                case 0 -> { listing("start"); openMap(minecraft, false); wait = 6000; }
                case 1 -> { shot("s4_2d"); wait = 500; }
                case 2 -> { try { java.lang.reflect.Method m = GuiPersistentMap.class.getDeclaredMethod("openExportPanel"); m.setAccessible(true); m.invoke(minecraft.currentScreen); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } wait = 1500; }
                case 3 -> { panelState(minecraft, "opened"); shot("s4_export_open"); wait = 800; }
                case 4 -> { key(minecraft, Keyboard.KEY_TAB, 0); wait = 600; }
                case 5 -> { panelState(minecraft, "tab1"); shot("s4_export_tab1"); key(minecraft, Keyboard.KEY_TAB, 0); wait = 600; }
                case 6 -> { panelState(minecraft, "tab2"); key(minecraft, Keyboard.KEY_TAB, 0); wait = 600; }
                case 7 -> { panelState(minecraft, "tab3"); shot("s4_export_tab3"); key(minecraft, Keyboard.KEY_TAB, 1); wait = 600; }
                case 8 -> { panelState(minecraft, "shifttab"); VoxelConstants.getVoxelMapInstance().getPersistentMapOptions().worldmap3d = true; wait = 2500; }
                case 9 -> { panelState(minecraft, "after3d"); shot("s4_3d_after_export"); VoxelConstants.getVoxelMapInstance().getPersistentMapOptions().worldmap3d = false; wait = 2000; }
                case 10 -> { panelState(minecraft, "back2d"); minecraft.displayGuiScreen(null); wait = 3000; }
                case 11 -> { shot("s3_overworld_minimap_before"); command(minecraft, "forge setdimension @s -1 " + NX + " " + NY + " " + NZ); wait = 1000; }
                case 12 -> { shot("s3_nether_minimap_1s"); wait = 2000; }
                case 13 -> { shot("s3_nether_minimap_3s"); wait = 6000; }
                case 14 -> { shot("s2_nether_minimap_9s"); wait = 12000; }
                case 15 -> { shot("s2_nether_minimap_21s"); wait = 20000; }
                case 16 -> { shot("s2_nether_minimap_41s"); listing("nether_41s"); openMap(minecraft, false); wait = 6000; }
                case 17 -> { shot("s2_nether_2d"); openMap(minecraft, true); wait = 15000; }
                case 18 -> { shot("s2_nether_3d_15s"); minecraft.displayGuiScreen(null); command(minecraft, "forge setdimension @s 0 " + START_X + " 200 " + START_Z); wait = 1000; }
                case 19 -> { shot("s3_overworld_minimap_1s"); wait = 2000; }
                case 20 -> { shot("s3_overworld_minimap_3s"); wait = 9000; }
                case 21 -> { shot("s3_overworld_minimap_12s"); wait = 20000; }
                case 22 -> { shot("s3_overworld_minimap_32s"); listing("back_overworld"); wait = 1000; }
                default -> { listing("end"); finished = true; scenLog.close(); minecraft.shutdown(); return; }
            }
        } catch (RuntimeException e) {
            log("ERROR step " + scenStep + " " + e);
        }
        scenStep++;
        scenAt = System.currentTimeMillis() + wait;
    }

    private static int ticks;
    private static boolean opened;
    private static boolean finished;
    private static int step = -1;
    private static boolean settling;
    private static long phaseStart;
    private static long lastFrame;
    private static long start;
    private static long stableSince;
    private static int shots;
    private static boolean shotMotionEnd;
    private static boolean shotSettle3;
    private static PrintWriter csv;
    private static PrintWriter summary;
    private static long peakHoles;

    private static final List<Runnable> DEFERRED = new ArrayList<>();

    private Map3DAutotest() {
    }

    private static void tell(Runnable task) {
        DEFERRED.add(task);
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getMinecraft();
        while (!DEFERRED.isEmpty()) {
            DEFERRED.remove(0).run();
        }
        if (finished || minecraft.theWorld == null || minecraft.thePlayer == null) {
            return;
        }
        if (UI && opened) {
            uiTick(minecraft);
            return;
        }
        if (SCEN && opened) {
            scenTick(minecraft);
            return;
        }
        if (++ticks < 300 || opened || minecraft.currentScreen != null) {
            return;
        }
        opened = true;
        PersistentMapSettingsManager options = VoxelConstants.getVoxelMapInstance().getPersistentMapOptions();
        options.worldmap3d = !UI && !SCEN && !ZOOM;
        if (ZOOM) {
            options.setFloatValue(com.mamiyaotaru.voxelmap.gui.overridden.EnumOptionsMinimap.MIN_ZOOM, PersistentMapSettingsManager.powerToSlider(PersistentMapSettingsManager.MIN_ZOOM_POWER));
            try {
                Files.createDirectories(OUT.toPath());
                csv = new PrintWriter(new File(OUT, "frames2d.csv"));
                summary = new PrintWriter(new File(OUT, "summary2d.csv"));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            csv.println("t_ms,step,phase,dt_ms,regions,unloaded,lod_pending,lod_resident,lod_scanning,heap_mb");
            summary.println("step,zoom,fill_ms,still_p50,still_p95,pan_p50,pan_p95,pan_max,heap_mb,heap_after_gc_mb,regions,lod_tiles");
            lastFrame = System.currentTimeMillis();
            minecraft.displayGuiScreen(new GuiPersistentMap(null));
            return;
        }
        if (SCEN) {
            OUT.mkdirs();
            try {
                scenLog = new PrintWriter(new File(OUT, "scenario.log"));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            scenAt = System.currentTimeMillis() + 2000;
            return;
        }
        if (UI) {
            OUT.mkdirs();
            uiStart = System.currentTimeMillis();
            minecraft.displayGuiScreen(new GuiPersistentMap(null));
            return;
        }
        try {
            Files.createDirectories(OUT.toPath());
            csv = new PrintWriter(new File(OUT, "frames.csv"));
            summary = new PrintWriter(new File(OUT, "summary.csv"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        csv.println("t_ms,step,phase,dt_ms,cx,cz,wanted,any,exact,holes,stale,inflight,coarse,queue,quads");
        summary.println("step,motion_ms,time_to_filled_ms,peak_holes_during_motion,holes_at_motion_end,wanted_at_end");
        minecraft.displayGuiScreen(new GuiPersistentMap(null));
    }

    public static void frame(ObliqueMapView view, int width, int height) {
        if (finished || UI || SCEN) {
            return;
        }
        long now = System.currentTimeMillis();
        if (step < 0) {
            start = now;
            lastFrame = now;
            view.setCenter(START_X, START_Z);
            view.setZoom(4.0F);
            nextStep(view, now, width, height);
            return;
        }
        long dt = now - lastFrame;
        lastFrame = now;
        Step current = STEPS[step];
        long[] stats = view.autotestStats();
        long holes = stats[0] - stats[1];
        if (!settling) {
            if (now - phaseStart < current.millis) {
                view.pan(current.panX * dt / 1000.0, current.panY * dt / 1000.0);
                peakHoles = Math.max(peakHoles, holes);
                if (!shotMotionEnd && now - phaseStart > current.millis / 2) {
                    shotMotionEnd = true;
                    frameShot(current.name + "_mid");
                }
            } else {
                frameShot(current.name + "_motion_end");
                summary.print(current.name + "," + current.millis + ",");
                settling = true;
                phaseStart = now;
                stableSince = -1L;
                shotSettle3 = false;
                motionEndHoles = holes;
                motionEndWanted = stats[0];
            }
        } else {
            boolean filled = stats[0] > 0 && stats[6] > 0 && stats[2] == stats[0] && stats[3] == 0 && stats[4] == 0 && stats[5] == 0;
            if (filled && stableSince < 0) {
                stableSince = now;
            } else if (!filled) {
                stableSince = -1L;
            }
            if (!shotSettle3 && now - phaseStart > 3000) {
                shotSettle3 = true;
                frameShot(current.name + "_settle3s");
            }
            boolean done = filled && now - stableSince > 600;
            if (done || now - phaseStart > SETTLE_TIMEOUT) {
                long filledMs = done ? stableSince - phaseStart : -1L;
                frameShot(current.name + "_filled");
                summary.println(filledMs + "," + peakHoles + "," + motionEndHoles + "," + motionEndWanted);
                summary.flush();
                nextStep(view, now, width, height);
                if (finished) {
                    return;
                }
            }
        }
        csv.println((now - start) + "," + current.name + "," + (settling ? "settle" : "move") + "," + dt + "," + String.format("%.1f,%.1f", view.getCenterX(), view.getCenterZ()) + "," + stats[0] + "," + stats[1] + "," + stats[2] + "," + holes + "," + (stats[1] - stats[2]) + "," + stats[3] + "," + stats[4] + "," + stats[5] + "," + stats[6]);
    }

    private static long motionEndHoles;
    private static long motionEndWanted;

    private static void nextStep(ObliqueMapView view, long now, int width, int height) {
        step++;
        if (step >= STEPS.length) {
            finished = true;
            csv.close();
            summary.close();
            tell(Minecraft.getMinecraft()::shutdown);
            return;
        }
        Step next = STEPS[step];
        settling = false;
        phaseStart = now;
        peakHoles = 0;
        shotMotionEnd = false;
        if (next.zoomNotches != 0) {
            view.zoomAt(width / 2.0, height / 2.0, next.zoomNotches);
        }
        if (next.rotate != 0) {
            view.rotate(next.rotate);
        }
        if (next.millis == 0) {
            phaseStart = now - 1;
        }
    }

    private static void shot(String name) {
        Minecraft minecraft = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(OUT, String.format("%02d_%s.png", shots++, name), minecraft.displayWidth, minecraft.displayHeight, minecraft.getFramebuffer());
    }

    private static void frameShot(String name) {
        Minecraft minecraft = Minecraft.getMinecraft();
        String file = String.format("%02d_%s.png", shots++, name);
        tell(() -> ScreenShotHelper.saveScreenshot(OUT, file, minecraft.displayWidth, minecraft.displayHeight, minecraft.getFramebuffer()));
    }
}
