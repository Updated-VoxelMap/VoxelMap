package com.mamiyaotaru.voxelmap.persistent;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.gui.overridden.MenuStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;

final class WorldMapExportPanel extends AbstractContainerEventHandler {
    static final int WIDTH = 280;
    static final int HEIGHT = 208;
    private static final String[] AREA_KEYS = { "worldmap.export.area.visible", "worldmap.export.area.explored", "worldmap.export.area.custom", "worldmap.export.area.shape" };
    private static final String[] UNEXPLORED_KEYS = { "worldmap.export.unexplored.transparent", "worldmap.export.unexplored.gray", "worldmap.export.unexplored.black" };
    private final PersistentMapSettingsManager options;
    private final Font font;
    private final int[] visible;
    private final int[] explored;
    private final boolean overlaysAvailable;
    private final Runnable onClose;
    private final Supplier<Boolean> onExport;
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private final EditBox[] bounds = new EditBox[4];
    private final Button export;
    private final Button areaButton;
    private final Button markButton;
    static float[] shape;
    final int x;
    final int y;

    WorldMapExportPanel(PersistentMapSettingsManager options, Font font, int screenWidth, int screenHeight, int[] visible, int[] explored, boolean overlaysAvailable, Runnable onClose, Supplier<Boolean> onExport, Runnable onMark) {
        this.options = options;
        this.font = font;
        this.visible = visible;
        this.explored = explored;
        this.overlaysAvailable = overlaysAvailable;
        this.onClose = onClose;
        this.onExport = onExport;
        this.x = (screenWidth - WIDTH) / 2;
        this.y = Math.max(2, (screenHeight - HEIGHT) / 2);
        options.exportArea = Math.floorMod(options.exportArea, AREA_KEYS.length);
        options.exportUnexplored = Math.floorMod(options.exportUnexplored, UNEXPLORED_KEYS.length);
        if (scaleIndex() < 0) {
            options.exportScale = 1;
        }
        int left = this.x + 8;
        int full = WIDTH - 16;
        int row = this.y + 20;
        int markWidth = Math.max(font.width(Component.translatable("worldmap.export.mark")), font.width(Component.translatable("worldmap.export.remark"))) + 12;
        this.areaButton = this.cycle(left, row, full - markWidth - 4, () -> Component.translatable("worldmap.export.area", Component.translatable(AREA_KEYS[options.exportArea])), () -> {
            options.exportArea = (options.exportArea + 1) % AREA_KEYS.length;
            this.fillBounds();
        });
        this.markButton = Button.builder(this.markLabel(), b -> onMark.run()).bounds(left + full - markWidth, row, markWidth, 20).build();
        this.widgets.add(this.markButton);
        row += 24;
        int labelWidth = Math.max(font.width(Component.translatable("worldmap.export.from")), font.width(Component.translatable("worldmap.export.to"))) + 4;
        int boxWidth = (full - 2 * labelWidth - 10) / 4;
        for (int i = 0; i < 4; i++) {
            EditBox box = new EditBox(font, left + labelWidth + (i / 2) * (labelWidth + 2 * boxWidth + 6) + (i % 2) * (boxWidth + 2), row + 1, boxWidth, 18, Component.literal(i % 2 == 0 ? "X" : "Z")) {
                @Override
                public ComponentPath nextFocusPath(FocusNavigationEvent event) {
                    return options.exportArea == WorldMapExport.AREA_CUSTOM ? super.nextFocusPath(event) : null;
                }
            };
            box.setMaxLength(9);
            this.bounds[i] = box;
            this.widgets.add(box);
        }
        this.fillBounds();
        row += 22;
        this.cycle(left, row, full, () -> Component.translatable("worldmap.export.scale", scaleLabel(options.exportScale)), () -> options.exportScale = WorldMapExport.SCALES[(scaleIndex() + 1) % WorldMapExport.SCALES.length]);
        row += 22;
        this.cycle(left, row, full, () -> Component.translatable("worldmap.export.unexplored", Component.translatable(UNEXPLORED_KEYS[options.exportUnexplored])), () -> options.exportUnexplored = (options.exportUnexplored + 1) % UNEXPLORED_KEYS.length);
        row += 22;
        int half = (full - 4) / 2;
        this.cycle(left, row, half, () -> toggle("worldmap.export.waypoints", options.exportWaypoints), () -> options.exportWaypoints = !options.exportWaypoints);
        this.cycle(left + half + 4, row, half, () -> toggle("worldmap.export.grid", options.exportGrid), () -> options.exportGrid = !options.exportGrid);
        row += 22;
        this.cycle(left, row, full, () -> toggle("worldmap.export.overlays", options.exportOverlays && overlaysAvailable), () -> options.exportOverlays = !options.exportOverlays).active = overlaysAvailable;
        row += 50;
        this.export = Button.builder(Component.translatable("worldmap.export.start"), b -> {
            MapSettingsManager.instance.saveAll();
            if (this.onExport.get()) {
                this.onClose.run();
            }
        }).bounds(left, row, half, 20).build();
        this.widgets.add(this.export);
        this.widgets.add(Button.builder(Component.translatable("gui.cancel"), b -> {
            MapSettingsManager.instance.saveAll();
            this.onClose.run();
        }).bounds(left + half + 4, row, half, 20).build());
    }

    private Button cycle(int x, int y, int width, Supplier<Component> label, Runnable action) {
        Button button = Button.builder(label.get(), b -> {
            action.run();
            b.setMessage(label.get());
        }).bounds(x, y, width, 20).build();
        this.widgets.add(button);
        return button;
    }

    private Component markLabel() {
        return Component.translatable(shape == null ? "worldmap.export.mark" : "worldmap.export.remark");
    }

    void refreshVisible(int[] bounds) {
        System.arraycopy(bounds, 0, this.visible, 0, 4);
        this.fillBounds();
    }

    void setShape(float[] newShape) {
        shape = newShape;
        this.options.exportArea = WorldMapExport.AREA_SHAPE;
        this.areaButton.setMessage(Component.translatable("worldmap.export.area", Component.translatable(AREA_KEYS[this.options.exportArea])));
        this.markButton.setMessage(this.markLabel());
        this.fillBounds();
    }

    private static Component toggle(String key, boolean on) {
        return Component.empty().append(Component.literal(on ? "✔ " : "✘ ").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY)).append(Component.translatable(key));
    }

    private int scaleIndex() {
        for (int i = 0; i < WorldMapExport.SCALES.length; i++) {
            if (WorldMapExport.SCALES[i] == this.options.exportScale) {
                return i;
            }
        }
        return -1;
    }

    private static Component scaleLabel(int scale) {
        return scale > 0 ? Component.translatable("worldmap.export.scale.up", scale) : Component.translatable("worldmap.export.scale.down", -scale);
    }

    private void fillBounds() {
        boolean custom = this.options.exportArea == WorldMapExport.AREA_CUSTOM;
        int[] preset = this.options.exportArea == WorldMapExport.AREA_EXPLORED && this.explored != null ? this.explored : this.options.exportArea == WorldMapExport.AREA_SHAPE && shape != null ? WorldMapExport.shapeBounds(shape) : this.visible;
        for (int i = 0; i < 4; i++) {
            if (!custom || this.bounds[i].getValue().isEmpty()) {
                this.bounds[i].setValue(String.valueOf(preset[i]));
            }
            this.bounds[i].setEditable(custom);
        }
    }

    float[] shape() {
        return this.options.exportArea == WorldMapExport.AREA_SHAPE ? shape : null;
    }

    int[] area() {
        if (this.options.exportArea == WorldMapExport.AREA_EXPLORED && this.explored == null || this.options.exportArea == WorldMapExport.AREA_SHAPE && shape == null) {
            return null;
        }
        int[] area = new int[4];
        for (int i = 0; i < 4; i++) {
            try {
                area[i] = Integer.parseInt(this.bounds[i].getValue().trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new int[] { Math.min(area[0], area[2]), Math.min(area[1], area[3]), Math.max(area[0], area[2]), Math.max(area[1], area[3]) };
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + WIDTH && mouseY >= this.y && mouseY < this.y + HEIGHT;
    }

    void extract(GuiGraphics graphics, int screenWidth, int screenHeight, int mouseX, int mouseY, float delta) {
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        graphics.fill(0, 0, screenWidth, screenHeight, 0x90000000);
        graphics.fill(this.x, this.y, this.x + WIDTH, this.y + HEIGHT, 0xFF000000);
        MenuStyle.panel(graphics, this.x, this.y, WIDTH, HEIGHT);
        graphics.drawCenteredString(this.font, Component.translatable("worldmap.export.title"), this.x + WIDTH / 2, this.y + 8, 0xFFFFFFFF);
        int left = this.x + 8;
        int boxesY = this.y + 45;
        graphics.drawString(this.font, Component.translatable("worldmap.export.from"), left, boxesY + 5, 0xFFA0A0A0);
        graphics.drawString(this.font, Component.translatable("worldmap.export.to"), this.bounds[2].getX() - this.bounds[0].getX() + left, boxesY + 5, 0xFFA0A0A0);
        int[] area = this.area();
        int infoY = this.y + 157;
        Component info;
        int color = 0xFFFFFFFF;
        boolean ok = false;
        if (area == null) {
            info = Component.translatable(this.options.exportArea == WorldMapExport.AREA_EXPLORED ? "worldmap.export.noExplored" : this.options.exportArea == WorldMapExport.AREA_SHAPE ? "worldmap.export.noShape" : "worldmap.export.invalid");
            color = 0xFFFF6060;
        } else {
            long width = WorldMapExport.pixels(area[0], area[2], this.options.exportScale);
            long height = WorldMapExport.pixels(area[1], area[3], this.options.exportScale);
            info = Component.translatable("worldmap.export.size", width, height, formatBytes(WorldMapExport.estimatedBytes(width, height)));
            ok = WorldMapExport.fits(width, height);
            if (!ok && !WorldMapExport.isRunning()) {
                graphics.drawCenteredString(this.font, Component.translatable("worldmap.export.tooLarge", WorldMapExport.MAX_SIDE), this.x + WIDTH / 2, infoY + 12, 0xFFFF6060);
            } else if (width * height > WorldMapExport.WARN_PIXELS && !WorldMapExport.isRunning()) {
                graphics.drawCenteredString(this.font, Component.translatable("worldmap.export.large"), this.x + WIDTH / 2, infoY + 12, 0xFFFFC832);
            }
        }
        graphics.drawCenteredString(this.font, info, this.x + WIDTH / 2, infoY, color);
        if (WorldMapExport.isRunning()) {
            graphics.drawCenteredString(this.font, Component.translatable("worldmap.export.progress", Math.round(WorldMapExport.progress() * 100.0F)), this.x + WIDTH / 2, infoY + 12, 0xFFFFFF80);
        }
        this.export.active = ok && !WorldMapExport.isRunning();
        for (AbstractWidget widget : this.widgets) {
            widget.render(graphics, mouseX, mouseY, delta);
        }
    }

    static String formatBytes(long bytes) {
        return bytes >= 1024L * 1024L ? String.format(Locale.ROOT, "~%.1f MB", bytes / (1024.0 * 1024.0)) : String.format(Locale.ROOT, "~%d KB", Math.max(1L, bytes / 1024L));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_TAB) {
            FocusNavigationEvent.TabNavigation tab = new FocusNavigationEvent.TabNavigation(!((modifiers & GLFW.GLFW_MOD_SHIFT) != 0));
            ComponentPath path = this.nextFocusPath(tab);
            if (path == null) {
                this.setFocused(null);
                path = this.nextFocusPath(tab);
            }
            if (path != null) {
                this.setFocused(null);
                path.applyFocus(true);
            }
            return true;
        }
        if ((keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) && !(this.getFocused() instanceof Button) && this.export.active) {
            this.export.onPress();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.widgets;
    }
}
