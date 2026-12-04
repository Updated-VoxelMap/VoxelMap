package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.util.DimensionScale;
import com.mojang.blaze3d.platform.InputConstants;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import com.mamiyaotaru.voxelmap.util.GameVariableAccessShim;
import com.mamiyaotaru.voxelmap.util.Waypoint;
import java.util.Optional;
import java.util.Random;
import java.util.TreeSet;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;

public class GuiWaypoints extends GuiScreenMinimap implements IGuiWaypoints {
    protected final MapSettingsManager options;
    protected final WaypointManager waypointManager;
    protected Component screenTitle;
    private GuiListWaypoints waypointList;
    private Button buttonEdit;
    private boolean editClicked;
    private Button buttonDelete;
    private boolean deleteClicked;
    private Button buttonHighlight;
    private Button buttonShare;
    private Button buttonTeleport;
    private Button buttonSortName;
    private Button buttonSortCreated;
    private Button buttonSortDistance;
    private Button buttonSortColor;
    protected EditBox filter;
    private boolean addClicked;
    private Component tooltip;
    static boolean showDeaths = true;
    private Button buttonDeaths;
    protected Waypoint selectedWaypoint;
    protected Waypoint highlightedWaypoint;
    protected Waypoint newWaypoint;
    private final Random generator = new Random();
    private boolean changedSort;

    public GuiWaypoints(Screen parentScreen) {
        lastScreen = parentScreen;

        options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
        highlightedWaypoint = waypointManager.getHighlightedWaypoint();
    }

    @Override
    public void tick() {
    }

    @Override
    public void init() {
        String filterValue = filter == null ? "" : filter.getValue();

        screenTitle = new TranslatableComponent("minimap.waypoints.title");
        waypointList = new GuiListWaypoints(this);

        addRenderableWidget(waypointList);
        addRenderableWidget(buttonSortName = new Button.Builder(new TranslatableComponent("minimap.waypoints.sortByName"), button -> sortClicked(2)).bounds(getWidth() / 2 - 154, 34, 77, 20).build());
        addRenderableWidget(buttonSortDistance = new Button.Builder(new TranslatableComponent("minimap.waypoints.sortByDistance"), button -> sortClicked(3)).bounds(getWidth() / 2 - 77, 34, 77, 20).build());
        addRenderableWidget(buttonSortCreated = new Button.Builder(new TranslatableComponent("minimap.waypoints.sortByCreated"), button -> sortClicked(1)).bounds(getWidth() / 2, 34, 77, 20).build());
        addRenderableWidget(buttonSortColor = new Button.Builder(new TranslatableComponent("minimap.waypoints.sortByColor"), button -> sortClicked(4)).bounds(getWidth() / 2 + 77, 34, 77, 20).build());

        int filterStringWidth = getFont().width(I18n.get("minimap.waypoints.filter") + ":");
        filter = new EditBox(getFont(), getWidth() / 2 - 153 + filterStringWidth + 5, getHeight() - 78, 305 - filterStringWidth - 5 - 82, 20, new TextComponent(""));
        filter.setMaxLength(35);
        filter.setResponder(this::filterUpdated);
        filter.setValue(filterValue);

        addRenderableWidget(filter);
        addRenderableWidget(buttonDeaths = Button.builder(deathsLabel(), button -> {
            showDeaths = !showDeaths;
            button.setMessage(deathsLabel());
            waypointList.updateFilter(filter.getValue().toLowerCase());
        }).bounds(getWidth() / 2 + 154 - 78, getHeight() - 78, 78, 20).build());
        setFocused(filter);
        addRenderableWidget(new Button.Builder(new TranslatableComponent("minimap.waypoints.add"), button -> addWaypoint()).bounds(getWidth() / 2 - 154, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonEdit = new Button.Builder(new TranslatableComponent("selectServer.edit"), button -> editWaypoint(selectedWaypoint)).bounds(getWidth() / 2 - 76, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonDelete = new Button.Builder(new TranslatableComponent("selectServer.delete"), button -> deleteClicked()).bounds(getWidth() / 2 + 2, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonHighlight = new Button.Builder(new TranslatableComponent("minimap.waypoints.highlight"), button -> setHighlightedWaypoint()).bounds(getWidth() / 2 + 80, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonTeleport = new Button.Builder(new TranslatableComponent("minimap.waypoints.teleportTo"), button -> teleportClicked()).bounds(getWidth() / 2 - 154, getHeight() - 26, 74, 20).build());
        addRenderableWidget(buttonShare = new Button.Builder(new TranslatableComponent("minimap.waypoints.share"), button -> CommandUtils.sendWaypoint(selectedWaypoint)).bounds(getWidth() / 2 - 76, getHeight() - 26, 74, 20).build());
        addRenderableWidget(new Button.Builder(new TranslatableComponent("menu.options"), button -> VoxelConstants.getMinecraft().setScreen(new GuiMinimapOptions(this, "waypoints"))).bounds(getWidth() / 2 + 2, getHeight() - 26, 74, 20).build());
        addRenderableWidget(new Button.Builder(new TranslatableComponent("gui.done"), button -> onClose()).bounds(getWidth() / 2 + 80, getHeight() - 26, 74, 20).build());

        boolean isSomethingSelected = selectedWaypoint != null;
        buttonEdit.active = isSomethingSelected;
        buttonDelete.active = isSomethingSelected;
        buttonHighlight.active = isSomethingSelected;
        buttonShare.active = isSomethingSelected;
        buttonTeleport.active = isSomethingSelected && canTeleport();

        sort();
    }

    private static Component deathsLabel() {
        return new TranslatableComponent("minimap.waypoints.deathsFilter", new TranslatableComponent(showDeaths ? "options.on" : "options.off"));
    }

    private void sort() {
        int sortKey = Math.abs(options.waypointSort);
        boolean ascending = options.waypointSort > 0;
        waypointList.sortBy(sortKey, ascending);
        String arrow = ascending ? "↑" : "↓";

        if (sortKey == 1) {
            buttonSortCreated.setMessage(new TextComponent(arrow + " " + I18n.get("minimap.waypoints.sortByCreated") + " " + arrow));
        } else {
            buttonSortCreated.setMessage(new TranslatableComponent("minimap.waypoints.sortByCreated"));
        }

        if (sortKey == 2) {
            buttonSortName.setMessage(new TextComponent(arrow + " " + I18n.get("minimap.waypoints.sortByName") + " " + arrow));
        } else {
            buttonSortName.setMessage(new TranslatableComponent("minimap.waypoints.sortByName"));
        }

        if (sortKey == 3) {
            buttonSortDistance.setMessage(new TextComponent(arrow + " " + I18n.get("minimap.waypoints.sortByDistance") + " " + arrow));
        } else {
            buttonSortDistance.setMessage(new TranslatableComponent("minimap.waypoints.sortByDistance"));
        }

        if (sortKey == 4) {
            buttonSortColor.setMessage(new TextComponent(arrow + " " + I18n.get("minimap.waypoints.sortByColor") + " " + arrow));
        } else {
            buttonSortColor.setMessage(new TranslatableComponent("minimap.waypoints.sortByColor"));
        }
    }

    private void deleteClicked() {
        String waypointName = selectedWaypoint.name;
        if (waypointName != null) {
            deleteClicked = true;

            Component title = new TranslatableComponent("minimap.waypoints.deleteConfirm");
            Component explanation = new TranslatableComponent("selectServer.deleteWarning", waypointName);
            Component affirm = new TranslatableComponent("selectServer.deleteButton");
            Component deny = new TranslatableComponent("gui.cancel");

            VoxelConstants.getMinecraft().setScreen(new ConfirmScreen(this, title, explanation, affirm, deny));
        }
    }

    private void teleportClicked() {
        boolean hasCeiling = VoxelConstants.getPlayer().level.dimensionType().hasCeiling();
        int minY = VoxelConstants.getPlayer().level.getMinBuildHeight();
        int maxY = (VoxelConstants.getPlayer().level.getMaxBuildHeight() - 1);
        int targetY = selectedWaypoint.getY() > minY ? selectedWaypoint.getY() : (!hasCeiling ? maxY : 64);

        VoxelConstants.playerRunTeleportCommand(selectedWaypoint.getX(), targetY, selectedWaypoint.getZ());
        VoxelConstants.getMinecraft().setScreen(null);
    }

    protected void sortClicked(int id) {
        options.setWaypointSort(id);
        changedSort = true;
        sort();
    }

    private void filterUpdated(String string) {
        waypointList.updateFilter(string.toLowerCase());
    }

    @Override
    public boolean isEditing() {
        return editClicked;
    }

    @Override
    public void accept(boolean b) {
        if (deleteClicked) {
            deleteClicked = false;
            if (b) {
                waypointManager.deleteWaypoint(selectedWaypoint);
                selectedWaypoint = null;
            }

            VoxelConstants.getMinecraft().setScreen(this);
        }

        if (editClicked) {
            editClicked = false;
            if (b) {
                waypointManager.saveWaypoints();
            }

            VoxelConstants.getMinecraft().setScreen(this);
        }

        if (addClicked) {
            addClicked = false;
            if (b) {
                waypointManager.addWaypoint(newWaypoint);
                setSelectedWaypoint(newWaypoint);
            }

            VoxelConstants.getMinecraft().setScreen(this);
        }

    }

    protected void setSelectedWaypoint(Waypoint waypoint) {
        selectedWaypoint = waypoint;
        boolean isSomethingSelected = selectedWaypoint != null;

        buttonEdit.active = isSomethingSelected;
        buttonDelete.active = isSomethingSelected;
        buttonHighlight.active = isSomethingSelected;
        buttonHighlight.setMessage(new TranslatableComponent(isSomethingSelected && selectedWaypoint == highlightedWaypoint ? "minimap.waypoints.removeHighlight" : "minimap.waypoints.highlight"));
        buttonShare.active = isSomethingSelected;
        buttonTeleport.active = isSomethingSelected && canTeleport();
    }

    protected void setHighlightedWaypoint() {
        waypointManager.setHighlightedWaypoint(selectedWaypoint, true);
        highlightedWaypoint = waypointManager.getHighlightedWaypoint();

        boolean isSomethingSelected = selectedWaypoint != null;
        buttonHighlight.setMessage(new TranslatableComponent(isSomethingSelected && selectedWaypoint == highlightedWaypoint ? "minimap.waypoints.removeHighlight" : "minimap.waypoints.highlight"));
    }

    protected void editWaypoint(Waypoint waypoint) {
        editClicked = true;
        VoxelConstants.getMinecraft().setScreen(new GuiAddWaypoint(this, waypoint, true));
    }

    protected void addWaypoint() {
        addClicked = true;
        float r;
        float g;
        float b;
        if (waypointManager.getWaypoints().isEmpty()) {
            r = 0.0F;
            g = 1.0F;
            b = 0.0F;
        } else {
            r = generator.nextFloat();
            g = generator.nextFloat();
            b = generator.nextFloat();
        }

        TreeSet<DimensionContainer> dimensions = new TreeSet<>();
        dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().level));

        double dimensionScale = DimensionScale.of(VoxelConstants.getPlayer().level.dimensionType());
        int scaledX = (int) (GameVariableAccessShim.xCoord() * dimensionScale);
        int scaledZ = (int) (GameVariableAccessShim.zCoord() * dimensionScale);
        int scaledY = (int) (GameVariableAccessShim.yCoord() * 1.0F);
        newWaypoint = new Waypoint("", scaledX, scaledZ, scaledY, true, r, g, b, "", VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false), dimensions);

        VoxelConstants.getMinecraft().setScreen(new GuiAddWaypoint(this, newWaypoint, false));
    }

    protected void toggleWaypointVisibility() {
        selectedWaypoint.enabled = !selectedWaypoint.enabled;
        waypointManager.saveWaypoints();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        tooltip = null;

        super.render(graphics, mouseX, mouseY, delta);

        graphics.drawCenteredString(getFont(), screenTitle, getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(getFont(), I18n.get("minimap.waypoints.filter") + ":", getWidth() / 2 - 153, getHeight() - 73, 0xFFA0A0A0);

        if (tooltip != null) {
            renderTooltip(graphics, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (selectedWaypoint != null && keyCode == InputConstants.KEY_DELETE && (getFocused() != filter || filter.getValue().isEmpty())) {
            deleteClicked();
            return true;
        }
        if (selectedWaypoint != null && (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) && !(getFocused() instanceof Button)) {
            editWaypoint(selectedWaypoint);
            return true;
        }
        if (keyCode == InputConstants.KEY_F && Screen.hasControlDown()) {
            setFocused(filter);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (getFocused() != filter && !Character.isWhitespace(codePoint)) {
            setFocused(filter);
        }
        return super.charTyped(codePoint, modifiers);
    }

    protected void setTooltip(Component tooltip) {
        this.tooltip = tooltip;
    }

    public boolean canTeleport() {
        Optional<IntegratedServer> integratedServer = VoxelConstants.getIntegratedServer();

        if (integratedServer.isEmpty()) {
            return true;
        }

        try {
            return integratedServer.get().getPlayerList().isOp(VoxelConstants.getPlayer().getGameProfile());
        } catch (RuntimeException exception) {
            return integratedServer.get().getWorldData().getAllowCommands();
        }
    }

    @Override
    public void removed() {
        if (changedSort) {
            super.removed();
        }
    }
}
