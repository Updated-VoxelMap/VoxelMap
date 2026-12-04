package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiIconButton;
import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import com.mamiyaotaru.voxelmap.util.DimensionManager;
import java.util.ArrayList;
import net.minecraft.client.GameNarrator;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

class GuiListDimensions extends VoxelMapSelectionList<GuiListDimensions.DimensionItem> {
    private final GuiAddWaypoint parentGui;
    private final ArrayList<DimensionItem> dimensions;
    protected long lastClicked;
    public boolean doubleClicked;

    private static final Component APPLIES = Component.translatable("minimap.waypoints.dimension.applies");
    private static final Component NOT_APPLIES = Component.translatable("minimap.waypoints.dimension.notApplies");

    GuiListDimensions(GuiAddWaypoint parentGui) {
        super(VoxelConstants.getMinecraft(), 101, 64, parentGui.getHeight() / 6 + 90, 18);
        this.parentGui = parentGui;
        setX(parentGui.getWidth() / 2);

        DimensionManager dimensionManager = VoxelConstants.getVoxelMapInstance().getDimensionManager();
        dimensions = new ArrayList<>();
        DimensionItem first = null;
        for (DimensionContainer dim : dimensionManager.getDimensions()) {
            DimensionItem item = new DimensionItem(parentGui, dim);
            dimensions.add(item);
            if (dim.equals(parentGui.dimensions.first())) {
                first = item;
            }
        }

        dimensions.forEach(this::addEntry);
        if (first != null) {
            scrollToEntry(first);
        }
    }

    @Override
    public int getRowWidth() {
        return 100;
    }

    @Override
    public void setSelected(DimensionItem entry) {
        super.setSelected(entry);
        if (getSelected() != null) {
            GameNarrator narratorManager = new GameNarrator(VoxelConstants.getMinecraft());
            narratorManager.sayChatNow(() -> Component.translatable("narrator.select", getSelected().dim.name));
        }

        parentGui.setSelectedDimension(entry.dim);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        doubleClicked = System.currentTimeMillis() - lastClicked < 250L;
        lastClicked = System.currentTimeMillis();

        return super.mouseClicked(mouseX, mouseY, button);
    }

    public class DimensionItem extends VoxelMapSelectionList.Entry<DimensionItem> {
        private final GuiAddWaypoint parentGui;
        private final DimensionContainer dim;
        private final GuiIconButton dimToggle;

        protected DimensionItem(GuiAddWaypoint waypointScreen, DimensionContainer dim) {
            parentGui = waypointScreen;
            this.dim = dim;
            dimToggle = new GuiIconButton(getX() + getWidth() - 20, getY(), 18, 18, (ignored) -> parentGui.toggleDimensionSelected());
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            graphics.drawCenteredString(parentGui.getFont(), dim.getDisplayName(), (parentGui.getWidth() + getWidth()) / 2, getY() + 3, 0xFFFFFFFF);

            dimToggle.setPosition(getX() + getWidth() - 20, getY());
            dimToggle.setIcon(parentGui.dimensions.contains(dim) ? VoxelConstants.getCheckMarkerTexture() : VoxelConstants.getCrossMarkerTexture(), 0xFFFFFFFF);
            dimToggle.render(graphics, mouseX, mouseY, tickDelta);

            if (dimToggle.isMouseOver(mouseX, mouseY)) {
                parentGui.setTooltip(parentGui.dimensions.contains(dim) ? APPLIES : NOT_APPLIES);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (mouseY < getY() || mouseY > getBottom()) {
                return false;
            }

            setSelected(this);

            dimToggle.mouseClicked(mouseX, mouseY, button);

            return true;
        }
    }
}
