package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.util.CommandUtils;
import com.mamiyaotaru.voxelmap.gui.overridden.BooleanConsumer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiSelectPlayer extends GuiScreenMinimap implements BooleanConsumer {
    protected ITextComponent screenTitle = new TextComponentString("players");
    private final boolean sharingWaypoint;
    private GuiListPlayers playerList;
    protected boolean allClicked;
    protected EditBox message;
    protected EditBox filter;
    private final String locInfo;

    private static final ITextComponent SHARE_MESSAGE = new TextComponentTranslation("minimap.waypointShare.shareMessage").appendText(":");
    private static final ITextComponent FILTER_MESSAGE = new TextComponentTranslation("minimap.waypoints.filter").appendText(":");

    private static final ITextComponent SHARE_WITH = new TextComponentTranslation("minimap.waypointShare.shareWith");
    private static final ITextComponent SHARE_WAYPOINT = new TextComponentTranslation("minimap.waypointShare.title");
    private static final ITextComponent SHARE_COORDINATES = new TextComponentTranslation("minimap.waypointShare.titleCoordinate");

    public GuiSelectPlayer(GuiScreen parentScreen, String locInfo, boolean sharingWaypoint) {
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

        int messageStringWidth = getFont().getStringWidth(SHARE_MESSAGE.getFormattedText());
        message = new EditBox(getFont(), getWidth() / 2 - 153 + messageStringWidth + 5, 34, 305 - messageStringWidth - 5, 20, new TextComponentString(""));
        message.setMaxLength(78);
        message.setValue(messageValue);

        int filterStringWidth = getFont().getStringWidth(FILTER_MESSAGE.getFormattedText());
        filter = new EditBox(getFont(), getWidth() / 2 - 153 + filterStringWidth + 5, getHeight() - 54, 305 - filterStringWidth - 5, 20, new TextComponentString(""));
        filter.setMaxLength(35);
        filter.setResponder(this::filterUpdated);
        filter.setValue(filterValue);

        addRenderableWidget(playerList);
        addRenderableWidget(message);
        addRenderableWidget(filter);
        EditBox fieldToFocus = messageFocused ? message : filter;
        setFocused(fieldToFocus);
        fieldToFocus.setFocused(true);
        addRenderableWidget(new Button.Builder(new TextComponentTranslation("gui.cancel"), button -> onClose()).bounds(getWidth() / 2 - 100, getHeight() - 28, 200, 20).build());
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
                    VoxelConstants.getPlayer().sendChatMessage(message.getValue());
                    VoxelConstants.getPlayer().sendChatMessage(sharedInfo);
                } else {
                    VoxelConstants.getPlayer().sendChatMessage(combined);
                }

                onClose();
            } else {
                VoxelConstants.getMinecraft().displayGuiScreen(this);
            }
        }

    }

    protected void sendMessageToPlayer(String name) {
        String sharedInfo = CommandUtils.appendShareInfo(locInfo, name);
        String combined = "msg " + name + " " + message.getValue() + " " + sharedInfo;
        if (combined.length() > 255) {
            VoxelConstants.getPlayer().sendChatMessage("/msg " + name + " " + message.getValue());
            VoxelConstants.getPlayer().sendChatMessage("/msg " + name + " " + sharedInfo);
        } else {
            VoxelConstants.getPlayer().sendChatMessage("/" + combined);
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
