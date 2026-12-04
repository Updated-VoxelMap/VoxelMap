package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.legacy.DimensionType;
import org.lwjgl.input.Keyboard;
import com.mamiyaotaru.voxelmap.util.DimensionScale;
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
import com.mamiyaotaru.voxelmap.gui.overridden.ConfirmScreen;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

public class GuiWaypoints extends GuiScreenMinimap implements IGuiWaypoints {
    protected final MapSettingsManager options;
    protected final WaypointManager waypointManager;
    protected IChatComponent screenTitle;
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
    private IChatComponent tooltip;
    static boolean showDeaths = true;
    private Button buttonDeaths;
    protected Waypoint selectedWaypoint;
    protected Waypoint highlightedWaypoint;
    protected Waypoint newWaypoint;
    private final Random generator = new Random();
    private boolean changedSort;

    public GuiWaypoints(GuiScreen parentScreen) {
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

        screenTitle = new ChatComponentTranslation("minimap.waypoints.title");
        waypointList = new GuiListWaypoints(this);

        addRenderableWidget(waypointList);
        addRenderableWidget(buttonSortName = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.sortByName"), button -> sortClicked(2)).bounds(getWidth() / 2 - 154, 34, 77, 20).build());
        addRenderableWidget(buttonSortDistance = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.sortByDistance"), button -> sortClicked(3)).bounds(getWidth() / 2 - 77, 34, 77, 20).build());
        addRenderableWidget(buttonSortCreated = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.sortByCreated"), button -> sortClicked(1)).bounds(getWidth() / 2, 34, 77, 20).build());
        addRenderableWidget(buttonSortColor = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.sortByColor"), button -> sortClicked(4)).bounds(getWidth() / 2 + 77, 34, 77, 20).build());

        int filterStringWidth = getFont().getStringWidth(I18n.format("minimap.waypoints.filter") + ":");
        filter = new EditBox(getFont(), getWidth() / 2 - 153 + filterStringWidth + 5, getHeight() - 78, 305 - filterStringWidth - 5 - 82, 20, new ChatComponentText(""));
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
        addRenderableWidget(new Button.Builder(new ChatComponentTranslation("minimap.waypoints.add"), button -> addWaypoint()).bounds(getWidth() / 2 - 154, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonEdit = new Button.Builder(new ChatComponentTranslation("selectServer.edit"), button -> editWaypoint(selectedWaypoint)).bounds(getWidth() / 2 - 76, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonDelete = new Button.Builder(new ChatComponentTranslation("selectServer.delete"), button -> deleteClicked()).bounds(getWidth() / 2 + 2, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonHighlight = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.highlight"), button -> setHighlightedWaypoint()).bounds(getWidth() / 2 + 80, getHeight() - 50, 74, 20).build());
        addRenderableWidget(buttonTeleport = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.teleportTo"), button -> teleportClicked()).bounds(getWidth() / 2 - 154, getHeight() - 26, 74, 20).build());
        addRenderableWidget(buttonShare = new Button.Builder(new ChatComponentTranslation("minimap.waypoints.share"), button -> CommandUtils.sendWaypoint(selectedWaypoint)).bounds(getWidth() / 2 - 76, getHeight() - 26, 74, 20).build());
        addRenderableWidget(new Button.Builder(new ChatComponentTranslation("menu.options"), button -> VoxelConstants.getMinecraft().displayGuiScreen(new GuiMinimapOptions(this, "waypoints"))).bounds(getWidth() / 2 + 2, getHeight() - 26, 74, 20).build());
        addRenderableWidget(new Button.Builder(new ChatComponentTranslation("gui.done"), button -> onClose()).bounds(getWidth() / 2 + 80, getHeight() - 26, 74, 20).build());

        boolean isSomethingSelected = selectedWaypoint != null;
        buttonEdit.active = isSomethingSelected;
        buttonDelete.active = isSomethingSelected;
        buttonHighlight.active = isSomethingSelected;
        buttonShare.active = isSomethingSelected;
        buttonTeleport.active = isSomethingSelected && canTeleport();

        sort();
    }

    private static IChatComponent deathsLabel() {
        return new ChatComponentTranslation("minimap.waypoints.deathsFilter", new ChatComponentTranslation(showDeaths ? "options.on" : "options.off"));
    }

    private void sort() {
        int sortKey = Math.abs(options.waypointSort);
        boolean ascending = options.waypointSort > 0;
        waypointList.sortBy(sortKey, ascending);
        String arrow = ascending ? "↑" : "↓";

        if (sortKey == 1) {
            buttonSortCreated.setMessage(new ChatComponentText(arrow + " " + I18n.format("minimap.waypoints.sortByCreated") + " " + arrow));
        } else {
            buttonSortCreated.setMessage(new ChatComponentTranslation("minimap.waypoints.sortByCreated"));
        }

        if (sortKey == 2) {
            buttonSortName.setMessage(new ChatComponentText(arrow + " " + I18n.format("minimap.waypoints.sortByName") + " " + arrow));
        } else {
            buttonSortName.setMessage(new ChatComponentTranslation("minimap.waypoints.sortByName"));
        }

        if (sortKey == 3) {
            buttonSortDistance.setMessage(new ChatComponentText(arrow + " " + I18n.format("minimap.waypoints.sortByDistance") + " " + arrow));
        } else {
            buttonSortDistance.setMessage(new ChatComponentTranslation("minimap.waypoints.sortByDistance"));
        }

        if (sortKey == 4) {
            buttonSortColor.setMessage(new ChatComponentText(arrow + " " + I18n.format("minimap.waypoints.sortByColor") + " " + arrow));
        } else {
            buttonSortColor.setMessage(new ChatComponentTranslation("minimap.waypoints.sortByColor"));
        }
    }

    private void deleteClicked() {
        String waypointName = selectedWaypoint.name;
        if (waypointName != null) {
            deleteClicked = true;

            IChatComponent title = new ChatComponentTranslation("minimap.waypoints.deleteConfirm");
            IChatComponent explanation = new ChatComponentTranslation("selectServer.deleteWarning", waypointName);
            IChatComponent affirm = new ChatComponentTranslation("selectServer.deleteButton");
            IChatComponent deny = new ChatComponentTranslation("gui.cancel");

            VoxelConstants.getMinecraft().displayGuiScreen(new ConfirmScreen(this, title, explanation, affirm, deny));
        }
    }

    private void teleportClicked() {
        boolean hasCeiling = VoxelConstants.getPlayer().worldObj.provider.doesWaterVaporize();
        int minY = 0;
        int maxY = (VoxelConstants.getPlayer().worldObj.getHeight() - 1);
        int targetY = selectedWaypoint.getY() > minY ? selectedWaypoint.getY() : (!hasCeiling ? maxY : 64);

        VoxelConstants.playerRunTeleportCommand(selectedWaypoint.getX(), targetY, selectedWaypoint.getZ());
        VoxelConstants.getMinecraft().displayGuiScreen(null);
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

            VoxelConstants.getMinecraft().displayGuiScreen(this);
        }

        if (editClicked) {
            editClicked = false;
            if (b) {
                waypointManager.saveWaypoints();
            }

            VoxelConstants.getMinecraft().displayGuiScreen(this);
        }

        if (addClicked) {
            addClicked = false;
            if (b) {
                waypointManager.addWaypoint(newWaypoint);
                setSelectedWaypoint(newWaypoint);
            }

            VoxelConstants.getMinecraft().displayGuiScreen(this);
        }

    }

    protected void setSelectedWaypoint(Waypoint waypoint) {
        selectedWaypoint = waypoint;
        boolean isSomethingSelected = selectedWaypoint != null;

        buttonEdit.active = isSomethingSelected;
        buttonDelete.active = isSomethingSelected;
        buttonHighlight.active = isSomethingSelected;
        buttonHighlight.setMessage(new ChatComponentTranslation(isSomethingSelected && selectedWaypoint == highlightedWaypoint ? "minimap.waypoints.removeHighlight" : "minimap.waypoints.highlight"));
        buttonShare.active = isSomethingSelected;
        buttonTeleport.active = isSomethingSelected && canTeleport();
    }

    protected void setHighlightedWaypoint() {
        waypointManager.setHighlightedWaypoint(selectedWaypoint, true);
        highlightedWaypoint = waypointManager.getHighlightedWaypoint();

        boolean isSomethingSelected = selectedWaypoint != null;
        buttonHighlight.setMessage(new ChatComponentTranslation(isSomethingSelected && selectedWaypoint == highlightedWaypoint ? "minimap.waypoints.removeHighlight" : "minimap.waypoints.highlight"));
    }

    protected void editWaypoint(Waypoint waypoint) {
        editClicked = true;
        VoxelConstants.getMinecraft().displayGuiScreen(new GuiAddWaypoint(this, waypoint, true));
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
        dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().worldObj));

        double dimensionScale = DimensionScale.of(DimensionType.of(VoxelConstants.getPlayer().worldObj.provider));
        int scaledX = (int) (GameVariableAccessShim.xCoord() * dimensionScale);
        int scaledZ = (int) (GameVariableAccessShim.zCoord() * dimensionScale);
        int scaledY = (int) (GameVariableAccessShim.yCoord() * 1.0F);
        newWaypoint = new Waypoint("", scaledX, scaledZ, scaledY, true, r, g, b, "", VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false), dimensions);

        VoxelConstants.getMinecraft().displayGuiScreen(new GuiAddWaypoint(this, newWaypoint, false));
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
        graphics.drawString(getFont(), I18n.format("minimap.waypoints.filter") + ":", getWidth() / 2 - 153, getHeight() - 73, 0xFFA0A0A0);

        if (tooltip != null) {
            renderTooltip(graphics, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (selectedWaypoint != null && keyCode == Keyboard.KEY_DELETE && (getFocused() != filter || filter.getValue().isEmpty())) {
            deleteClicked();
            return true;
        }
        if (selectedWaypoint != null && (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && !(getFocused() instanceof Button)) {
            editWaypoint(selectedWaypoint);
            return true;
        }
        if (keyCode == Keyboard.KEY_F && GuiScreen.isCtrlKeyDown()) {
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

    protected void setTooltip(IChatComponent tooltip) {
        this.tooltip = tooltip;
    }

    public boolean canTeleport() {
        Optional<IntegratedServer> integratedServer = VoxelConstants.getIntegratedServer();

        if (!integratedServer.isPresent()) {
            return true;
        }

        try {
            return integratedServer.get().getConfigurationManager().canSendCommands(VoxelConstants.getPlayer().getGameProfile());
        } catch (RuntimeException exception) {
            return integratedServer.get().worldServers[0].getWorldInfo().areCommandsAllowed();
        }
    }

    @Override
    public void removed() {
        if (changedSort) {
            super.removed();
        }
    }
}
