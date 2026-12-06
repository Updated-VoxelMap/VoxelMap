package com.mamiyaotaru.voxelmap.server.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OverlayConfigReloadTest {
    private static final String WORLD = "minecraft:overworld";

    @TempDir
    Path dir;

    @Test
    void singleYBecomesFlatRange() throws Exception {
        Path file = dir.resolve("overlays.json");
        write(file, "{\"worlds\":{\"" + WORLD + "\":{\"regions\":[{\"id\":\"flat\",\"rect\":[0,0,4,4],\"y\":70},{\"id\":\"box\",\"rect\":[0,0,4,4],\"y\":1,\"minY\":60,\"maxY\":80}]}}}");
        OverlayStore live = new OverlayStore();
        OverlayConfigLoader.reload(live, new OverlayStore(), file, Files.createDirectories(dir.resolve("icons")));
        List<Object> state = OverlayTestDecoder.decodeAll(live.createFullSync(WORLD));
        assertTrue(state.stream().anyMatch(op -> op instanceof OverlayRegion r && r.id().equals("flat") && new OverlayRegion.YRange(70, 70).equals(r.yRange())));
        assertTrue(state.stream().anyMatch(op -> op instanceof OverlayRegion r && r.id().equals("box") && new OverlayRegion.YRange(60, 80).equals(r.yRange())));
    }

    @Test
    void reloadAppliesDiffAndKeepsApiOverlays() throws Exception {
        Path file = dir.resolve("overlays.json");
        Path icons = Files.createDirectories(dir.resolve("icons"));
        Files.write(icons.resolve("shop.png"), png(1));
        write(file, "{\"categories\":[{\"id\":\"towns\"},{\"id\":\"old\"}],\"worlds\":{\"" + WORLD + "\":{"
                + "\"regions\":[{\"id\":\"spawn\",\"rect\":[0,0,10,10]},{\"id\":\"gone\",\"circle\":[0,0,5]}],"
                + "\"markers\":[{\"id\":\"shop\",\"x\":1,\"z\":2,\"icon\":\"shop\"},{\"id\":\"drop\",\"x\":3,\"z\":4}]}}}");

        OverlayStore live = new OverlayStore();
        OverlayStore fromFile = OverlayConfigLoader.reload(live, new OverlayStore(), file, icons);
        assertEquals("2 categories, 2 regions, 2 markers", fromFile.summary());
        live.putMarker(WORLD, new OverlayMarker("api", "", "", "", 0, 64, 0, "", -1));
        live.putCategory(new OverlayCategory("apiCat", "Api", -1, true, 0));

        List<Object> fired = new ArrayList<>();
        live.addListener((worldId, payload) -> fired.addAll(OverlayTestDecoder.decode(payload)));
        Files.write(icons.resolve("shop.png"), png(2));
        String newHash = new OverlayIcon(png(2)).hash();
        write(file, "{\"categories\":[{\"id\":\"towns\"}],\"worlds\":{\"" + WORLD + "\":{"
                + "\"regions\":[{\"id\":\"spawn\",\"rect\":[5,5,20,20]}],"
                + "\"markers\":[{\"id\":\"shop\",\"x\":1,\"z\":2,\"icon\":\"shop\"},{\"id\":\"new\",\"x\":7,\"z\":8}]}}}");
        fromFile = OverlayConfigLoader.reload(live, fromFile, file, icons);
        assertEquals("1 categories, 1 regions, 2 markers", fromFile.summary());

        assertTrue(fired.contains(new OverlayTestDecoder.Remove(2, "old")));
        assertTrue(fired.contains(new OverlayTestDecoder.Remove(4, "gone")));
        assertTrue(fired.contains(new OverlayTestDecoder.Remove(6, "drop")));
        assertTrue(fired.stream().anyMatch(op -> op instanceof OverlayTestDecoder.Manifest m && m.hashes().contains(newHash)));

        List<Object> state = OverlayTestDecoder.decodeAll(live.createFullSync(WORLD));
        assertTrue(state.contains(new OverlayRegion("spawn", "", "", "", 0x4000FF00, 0xFF00FF00, new OverlayRegion.Rectangle(5, 5, 20, 20), null)));
        assertTrue(state.contains(new OverlayMarker("shop", "", "", "", 1, 64, 2, newHash, -1)));
        assertTrue(state.contains(new OverlayMarker("new", "", "", "", 7, 64, 8, "", -1)));
        assertTrue(state.contains(new OverlayMarker("api", "", "", "", 0, 64, 0, "", -1)));
        assertTrue(state.contains(new OverlayCategory("apiCat", "Api", -1, true, 0)));
        assertFalse(state.stream().anyMatch(op -> op instanceof OverlayMarker m && m.id().equals("drop")));
        assertFalse(state.stream().anyMatch(op -> op instanceof OverlayRegion r && r.id().equals("gone")));

        fired.clear();
        write(file, "{\"categories\":[");
        OverlayStore previous = fromFile;
        assertThrows(Exception.class, () -> OverlayConfigLoader.reload(live, previous, file, icons));
        assertTrue(fired.isEmpty());
        assertEquals(state, OverlayTestDecoder.decodeAll(live.createFullSync(WORLD)));
    }

    private static void write(Path file, String json) throws Exception {
        Files.writeString(file, json, StandardCharsets.UTF_8);
    }

    private static byte[] png(int variant) {
        ByteBuffer buffer = ByteBuffer.allocate(25);
        buffer.put(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'});
        buffer.putInt(16).putInt(16).put((byte) variant);
        return buffer.array();
    }
}
