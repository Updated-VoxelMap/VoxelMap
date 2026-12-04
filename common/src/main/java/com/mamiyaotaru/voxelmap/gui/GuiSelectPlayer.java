package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;

public class GuiSelectPlayer extends GuiScreenMinimap implements BooleanConsumer {
    protected Component screenTitle = new TextComponent("players");
    private final boolean sharingWaypoint;
    private GuiListPlayers playerList;
    protected boolean allClicked;
    protected EditBox message;
    protected EditBox filter;
    private final String locInfo;

    private static final Component SHARE_MESSAGE = new TranslatableComponent("minimap.waypointShare.shareMessage").append(":");
    private static final Component FILTER_MESSAGE = new TranslatableComponent("minimap.waypoints.filter").append(":");

    private static final Component SHARE_WITH = new TranslatableComponent("minimap.waypointShare.shareWith");
    private static final Component SHARE_WAYPOINT = new TranslatableComponent("minimap.waypointShare.title");
    private static final Component SHARE_COORDINATES = new TranslatableComponent("minimap.waypointShare.titleCoordinate");

    public GuiSelectPlayer(Screen parentScreen, String locInfo, boolean sharingWaypoint) {
        lastScreen = parentScreen;

        this.locInfo = locInfo;
        this.sharingWaypoint = sharingWaypoint;
    }

    @Override
    public void tick() {
    }

    @Override
    public void init() {
        String messageValue = message == null ? "" : message.getValue();
        String filterValue = filter == null ? "" : filter.getValue();
        boolean messageFocused = message != null && message.isFocused();

        screenTitle = sharingWaypoint ? SHARE_WAYPOINT : SHARE_COORDINATES;

        playerList = new GuiListPlayers(this);

        int messageStringWidth = getFont().width(SHARE_MESSAGE);
        message = new EditBox(getFont(), getWidth() / 2 - 153 + messageStringWidth + 5, 34, 305 - messageStringWidth - 5, 20, new TextComponent(""));
        message.setMaxLength(78);
        message.setValue(messageValue);

        int filterStringWidth = getFont().width(FILTER_MESSAGE);
        filter = new EditBox(getFont(), getWidth() / 2 - 153 + filterStringWidth + 5, getHeight() - 54, 305 - filterStringWidth - 5, 20, new TextComponent(""));
        filter.setMaxLength(35);
        filter.setResponder(this::filterUpdated);
        filter.setValue(filterValue);

        addRenderableWidget(playerList);
        addRenderableWidget(message);
        addRenderableWidget(filter);
        EditBox fieldToFocus = messageFocused ? message : filter;
        setFocused(fieldToFocus);
        fieldToFocus.setFocused(true);
        addRenderableWidget(new Button.Builder(new TranslatableComponent("gui.cancel"), button -> onClose()).bounds(getWidth() / 2 - 100, getHeight() - 28, 200, 20).build());
    }

    private void filterUpdated(String string) {
        playerList.updateFilter(string.toLowerCase());
    }

    @Override
    public void accept(boolean b) {
        if (allClicked) {
            allClicked = false;
            if (b) {
                String sharedInfo = CommandUtils.appendShareInfoForEveryone(locInfo);
                String combined = message.getValue() + " " + sharedInfo;
                if (combined.length() > 256) {
                    VoxelConstants.getPlayer().chat(message.getValue());
                    VoxelConstants.getPlayer().chat(sharedInfo);
                } else {
                    VoxelConstants.getPlayer().chat(combined);
                }

                onClose();
            } else {
                VoxelConstants.getMinecraft().setScreen(this);
            }
        }

    }

    protected void sendMessageToPlayer(String name) {
        String sharedInfo = CommandUtils.appendShareInfo(locInfo, name);
        String combined = "msg " + name + " " + message.getValue() + " " + sharedInfo;
        if (combined.length() > 255) {
            VoxelConstants.getPlayer().chat("/msg " + name + " " + message.getValue());
            VoxelConstants.getPlayer().chat("/msg " + name + " " + sharedInfo);
        } else {
            VoxelConstants.getPlayer().chat("/" + combined);
        }

        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);

        graphics.drawCenteredString(getFont(), screenTitle, getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(getFont(), SHARE_MESSAGE, getWidth() / 2 - 153, 39, 0xFFA0A0A0);
        graphics.drawCenteredString(getFont(), SHARE_WITH, getWidth() / 2, 75, 0xFFFFFFFF);
        graphics.drawString(getFont(), FILTER_MESSAGE, getWidth() / 2 - 153, getHeight() - 49, 0xFFA0A0A0);
    }

    @Override
    public void removed() {
    }
}
