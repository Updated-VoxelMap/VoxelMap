package com.mamiyaotaru.voxelmap.persistent;

import org.lwjgl.input.Keyboard;


import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.MenuStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.gui.FontRenderer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.AbstractWidget;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import com.mamiyaotaru.voxelmap.gui.overridden.AbstractContainerEventHandler;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiEventListener;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

final class WorldMapExportPanel extends AbstractContainerEventHandler {
    static final int WIDTH = 280;
    static final int HEIGHT = 208;
    private static final String[] AREA_KEYS = { "worldmap.export.area.visible", "worldmap.export.area.explored", "worldmap.export.area.custom", "worldmap.export.area.shape" };
    private static final String[] UNEXPLORED_KEYS = { "worldmap.export.unexplored.transparent", "worldmap.export.unexplored.gray", "worldmap.export.unexplored.black" };
    private final PersistentMapSettingsManager options;
    private final FontRenderer font;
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

    WorldMapExportPanel(PersistentMapSettingsManager options, FontRenderer font, int screenWidth, int screenHeight, int[] visible, int[] explored, boolean overlaysAvailable, Runnable onClose, Supplier<Boolean> onExport, Runnable onMark) {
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
        int markWidth = Math.max(font.getStringWidth(new TextComponentTranslation("worldmap.export.mark").getFormattedText()), font.getStringWidth(new TextComponentTranslation("worldmap.export.remark").getFormattedText())) + 12;
        this.areaButton = this.cycle(left, row, full - markWidth - 4, () -> new TextComponentTranslation("worldmap.export.area", new TextComponentTranslation(AREA_KEYS[options.exportArea])), () -> {
            options.exportArea = (options.exportArea + 1) % AREA_KEYS.length;
            this.fillBounds();
        });
        this.markButton = Button.builder(this.markLabel(), b -> onMark.run()).bounds(left + full - markWidth, row, markWidth, 20).build();
        this.widgets.add(this.markButton);
        row += 24;
        int labelWidth = Math.max(font.getStringWidth(new TextComponentTranslation("worldmap.export.from").getFormattedText()), font.getStringWidth(new TextComponentTranslation("worldmap.export.to").getFormattedText())) + 4;
        int boxWidth = (full - 2 * labelWidth - 10) / 4;
        for (int i = 0; i < 4; i++) {
            EditBox box = new EditBox(font, left + labelWidth + (i / 2) * (labelWidth + 2 * boxWidth + 6) + (i % 2) * (boxWidth + 2), row + 1, boxWidth, 18, new TextComponentString(i % 2 == 0 ? "X" : "Z")) {
                @Override
                public boolean changeFocus(boolean forward) {
                    return options.exportArea == WorldMapExport.AREA_CUSTOM && super.changeFocus(forward);
                }
            };
            box.setMaxLength(9);
            this.bounds[i] = box;
            this.widgets.add(box);
        }
        this.fillBounds();
        row += 22;
        this.cycle(left, row, full, () -> new TextComponentTranslation("worldmap.export.scale", scaleLabel(options.exportScale)), () -> options.exportScale = WorldMapExport.SCALES[(scaleIndex() + 1) % WorldMapExport.SCALES.length]);
        row += 22;
        this.cycle(left, row, full, () -> new TextComponentTranslation("worldmap.export.unexplored", new TextComponentTranslation(UNEXPLORED_KEYS[options.exportUnexplored])), () -> options.exportUnexplored = (options.exportUnexplored + 1) % UNEXPLORED_KEYS.length);
        row += 22;
        int half = (full - 4) / 2;
        this.cycle(left, row, half, () -> toggle("worldmap.export.waypoints", options.exportWaypoints), () -> options.exportWaypoints = !options.exportWaypoints);
        this.cycle(left + half + 4, row, half, () -> toggle("worldmap.export.grid", options.exportGrid), () -> options.exportGrid = !options.exportGrid);
        row += 22;
        this.cycle(left, row, full, () -> toggle("worldmap.export.overlays", options.exportOverlays && overlaysAvailable), () -> options.exportOverlays = !options.exportOverlays).active = overlaysAvailable;
        row += 50;
        this.export = Button.builder(new TextComponentTranslation("worldmap.export.start"), b -> {
            MapSettingsManager.instance.saveAll();
            if (this.onExport.get()) {
                this.onClose.run();
            }
        }).bounds(left, row, half, 20).build();
        this.widgets.add(this.export);
        this.widgets.add(Button.builder(new TextComponentTranslation("gui.cancel"), b -> {
            MapSettingsManager.instance.saveAll();
            this.onClose.run();
        }).bounds(left + half + 4, row, half, 20).build());
    }

    private Button cycle(int x, int y, int width, Supplier<ITextComponent> label, Runnable action) {
        Button button = Button.builder(label.get(), b -> {
            action.run();
            b.setMessage(label.get());
        }).bounds(x, y, width, 20).build();
        this.widgets.add(button);
        return button;
    }

    private ITextComponent markLabel() {
        return new TextComponentTranslation(shape == null ? "worldmap.export.mark" : "worldmap.export.remark");
    }

    void refreshVisible(int[] bounds) {
        System.arraycopy(bounds, 0, this.visible, 0, 4);
        this.fillBounds();
    }

    void setShape(float[] newShape) {
        shape = newShape;
        this.options.exportArea = WorldMapExport.AREA_SHAPE;
        this.areaButton.setMessage(new TextComponentTranslation("worldmap.export.area", new TextComponentTranslation(AREA_KEYS[this.options.exportArea])));
        this.markButton.setMessage(this.markLabel());
        this.fillBounds();
    }

    private static ITextComponent toggle(String key, boolean on) {
        return new TextComponentString("").appendSibling(new TextComponentString(on ? "✔ " : "✘ ").setStyle(new Style().setColor(on ? TextFormatting.GREEN : TextFormatting.GRAY))).appendSibling(new TextComponentTranslation(key));
    }

    private int scaleIndex() {
        for (int i = 0; i < WorldMapExport.SCALES.length; i++) {
            if (WorldMapExport.SCALES[i] == this.options.exportScale) {
                return i;
            }
        }
        return -1;
    }

    private static ITextComponent scaleLabel(int scale) {
        return scale > 0 ? new TextComponentTranslation("worldmap.export.scale.up", scale) : new TextComponentTranslation("worldmap.export.scale.down", -scale);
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
        graphics.fill(0, 0, screenWidth, screenHeight, 0x90000000);
        graphics.fill(this.x, this.y, this.x + WIDTH, this.y + HEIGHT, 0xFF000000);
        MenuStyle.panel(graphics, this.x, this.y, WIDTH, HEIGHT);
        graphics.drawCenteredString(this.font, new TextComponentTranslation("worldmap.export.title"), this.x + WIDTH / 2, this.y + 8, 0xFFFFFFFF);
        int left = this.x + 8;
        int boxesY = this.y + 45;
        graphics.drawString(this.font, new TextComponentTranslation("worldmap.export.from"), left, boxesY + 5, 0xFFA0A0A0);
        graphics.drawString(this.font, new TextComponentTranslation("worldmap.export.to"), this.bounds[2].getX() - this.bounds[0].getX() + left, boxesY + 5, 0xFFA0A0A0);
        int[] area = this.area();
        int infoY = this.y + 157;
        ITextComponent info;
        int color = 0xFFFFFFFF;
        boolean ok = false;
        if (area == null) {
            info = new TextComponentTranslation(this.options.exportArea == WorldMapExport.AREA_EXPLORED ? "worldmap.export.noExplored" : this.options.exportArea == WorldMapExport.AREA_SHAPE ? "worldmap.export.noShape" : "worldmap.export.invalid");
            color = 0xFFFF6060;
        } else {
            long width = WorldMapExport.pixels(area[0], area[2], this.options.exportScale);
            long height = WorldMapExport.pixels(area[1], area[3], this.options.exportScale);
            info = new TextComponentTranslation("worldmap.export.size", width, height, formatBytes(WorldMapExport.estimatedBytes(width, height)));
            ok = WorldMapExport.fits(width, height);
            if (!ok && !WorldMapExport.isRunning()) {
                graphics.drawCenteredString(this.font, new TextComponentTranslation("worldmap.export.tooLarge", WorldMapExport.MAX_SIDE), this.x + WIDTH / 2, infoY + 12, 0xFFFF6060);
            } else if (width * height > WorldMapExport.WARN_PIXELS && !WorldMapExport.isRunning()) {
                graphics.drawCenteredString(this.font, new TextComponentTranslation("worldmap.export.large"), this.x + WIDTH / 2, infoY + 12, 0xFFFFC832);
            }
        }
        graphics.drawCenteredString(this.font, info, this.x + WIDTH / 2, infoY, color);
        if (WorldMapExport.isRunning()) {
            graphics.drawCenteredString(this.font, new TextComponentTranslation("worldmap.export.progress", Math.round(WorldMapExport.progress() * 100.0F)), this.x + WIDTH / 2, infoY + 12, 0xFFFFFF80);
        }
        this.export.active = ok && !WorldMapExport.isRunning();
        for (AbstractWidget widget : this.widgets) {
            widget.render(graphics.pose(), mouseX, mouseY, delta);
        }
    }

    static String formatBytes(long bytes) {
        return bytes >= 1024L * 1024L ? String.format(Locale.ROOT, "~%.1f MB", bytes / (1024.0 * 1024.0)) : String.format(Locale.ROOT, "~%d KB", Math.max(1L, bytes / 1024L));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == Keyboard.KEY_TAB) {
            boolean forward = (modifiers & GuiScreenMinimap.MOD_SHIFT) == 0;
            if (!this.changeFocus(forward)) {
                this.changeFocus(forward);
            }
            return true;
        }
        if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && !(this.getFocused() instanceof Button) && this.export.active) {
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
