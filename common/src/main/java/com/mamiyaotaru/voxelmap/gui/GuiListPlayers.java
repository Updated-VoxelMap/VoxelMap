package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.rendering.VoxelMapGuiGraphics;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import com.mamiyaotaru.voxelmap.gui.overridden.ConfirmScreen;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;

public class GuiListPlayers extends VoxelMapSelectionList<GuiListPlayers.Row> {
    private final ArrayList<NetworkPlayerInfo> players;
    private ArrayList<NetworkPlayerInfo> playersFiltered;
    private final GuiSelectPlayer parentGui;
    private final Row everyoneRow;

    static final ITextComponent EVERYONE = new TextComponentTranslation("minimap.waypointShare.all");
    static final ITextComponent CONFIRM_TITLE = new TextComponentTranslation("minimap.waypointShare.shareWithEveryone");
    static final ITextComponent CONFIRM_EXPLANATION = new TextComponentTranslation("minimap.waypointShare.shareWithEveryone2");
    static final ITextComponent CONFIRM_AFFIRM = new TextComponentTranslation("gui.yes");
    static final ITextComponent CONFIRM_DENY = new TextComponentTranslation("gui.cancel");

    public GuiListPlayers(GuiSelectPlayer parentGui) {
        super(VoxelConstants.getMinecraft(), parentGui.getWidth(), parentGui.getHeight() - 65 + 4 - 89, 89, 25);
        this.parentGui = parentGui;

        NetHandlerPlayClient connection = VoxelConstants.getPlayer().connection;
        players = new ArrayList<>(connection.getPlayerInfoMap());
        sort();

        Button everyoneButton = new Button.Builder(EVERYONE, button -> {}).bounds(parentGui.getWidth() / 2 - 75, 0, 150, 20).build();
        everyoneButton.setTooltip(Tooltip.create(new TextComponentTranslation("minimap.waypointShare.shareWithName", EVERYONE)));
        everyoneRow = new Row(everyoneButton, -1, null, -1);

        updateFilter("");
    }

    private ITextComponent getPlayerName(NetworkPlayerInfo ScoreboardEntryIn) {
        return new TextComponentString(ScoreboardEntryIn.getGameProfile().getName());
    }

    private Button createButtonFor(int x, int y, NetworkPlayerInfo ScoreboardEntry) {
        if (ScoreboardEntry == null) {
            return null;
        } else {
            ITextComponent name = getPlayerName(ScoreboardEntry);
            Button btn = new Button.Builder(name, button -> {}).bounds(x, y, 150, 20).build();
            btn.setTooltip(Tooltip.create(new TextComponentTranslation("minimap.waypointShare.shareWithName", name)));
            return btn;
        }
    }

    @Override
    public int getRowWidth() {
        return 400;
    }

    @Override
    protected int scrollBarX() {
        return super.scrollBarX() + 32;
    }

    protected void sort() {
        players.sort((player1, player2) -> {
            String name1 = getPlayerName(player1).getUnformattedText();
            String name2 = getPlayerName(player2).getUnformattedText();
            return String.CASE_INSENSITIVE_ORDER.compare(name1, name2);
        });
    }

    protected void updateFilter(String filterString) {
        playersFiltered = new ArrayList<>(players);
        Iterator<?> iterator = playersFiltered.iterator();

        while (iterator.hasNext()) {
            NetworkPlayerInfo ScoreboardEntry = (NetworkPlayerInfo) iterator.next();
            String name = getPlayerName(ScoreboardEntry).getUnformattedText();
            if (!name.toLowerCase().contains(filterString)) {
                iterator.remove();
            }
        }

        setScrollAmount(0.0);
        clearEntries();
        addEntry(everyoneRow);

        for (int i = 0; i < playersFiltered.size(); i += 2) {
            NetworkPlayerInfo ScoreboardEntry1 = playersFiltered.get(i);
            NetworkPlayerInfo ScoreboardEntry2 = i < playersFiltered.size() - 1 ? playersFiltered.get(i + 1) : null;

            Button button1 = createButtonFor(parentGui.getWidth() / 2 - 155, 0, ScoreboardEntry1);
            Button button2 = createButtonFor(parentGui.getWidth() / 2 - 155 + 160, 0, ScoreboardEntry2);

            addEntry(new Row(button1, i, button2, i + 1));
        }
    }

    public void buttonClicked(int id) {
        if (id == -1) {
            parentGui.allClicked = true;
            ConfirmScreen confirmScreen = new ConfirmScreen(parentGui, CONFIRM_TITLE, CONFIRM_EXPLANATION, CONFIRM_AFFIRM, CONFIRM_DENY);
            minecraft.displayGuiScreen(confirmScreen);
        } else {
            NetworkPlayerInfo ScoreboardEntry = playersFiltered.get(id);
            String name = getPlayerName(ScoreboardEntry).getUnformattedText();
            parentGui.sendMessageToPlayer(name);
        }

    }

    public class Row extends VoxelMapSelectionList.Entry<Row> {
        private final LinkedHashMap<Button, Integer> buttonAndIds = new LinkedHashMap<>();;

        public Row(Button primaryButton, int primaryId, Button secondaryButton, int secondaryId) {
            buttonAndIds.put(primaryButton, primaryId);
            buttonAndIds.put(secondaryButton, secondaryId);
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            buttonAndIds.forEach((button, id) -> {
                if (button != null) {
                    button.setY(getY());
                    button.render(graphics, mouseX, mouseY, tickDelta);
                    if (id != -1) {
                        drawIconForButton(graphics, button, id);
                    }
                }
            });
        }

        private void drawIconForButton(GuiGraphics graphics, Button button, int id) {
            GameProfile gameProfile = playersFiltered.get(id).getGameProfile();
            EntityPlayer player = VoxelConstants.getPlayer().world.getPlayerEntityByUUID(gameProfile.getId());
            ResourceLocation skinIdentifier = playersFiltered.get(id).getLocationSkin();
            if (skinIdentifier != null) {
                VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, skinIdentifier, button.getX() + 6, button.getY() + 6, 8.0F, 8.0F, 8, 8, 8, 8, 64, 64);
                if (player != null && player.isWearing(EnumPlayerModelParts.HAT)) {
                    VoxelMapGuiGraphics.blit(graphics, RenderPipelines.GUI_TEXTURED, skinIdentifier, button.getX() + 6, button.getY() + 6, 40.0F, 8.0F, 8, 8, 8, 8, 64, 64);
                }
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
            for (Map.Entry<Button, Integer> entry : buttonAndIds.entrySet()) {
                Button button = entry.getKey();
                Integer id = entry.getValue();
                if (button != null && button.mouseClicked(mouseX, mouseY, mouseButton)) {
                    buttonClicked(id);
                    return true;
                }
            }

            return false;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
            for (Map.Entry<Button, Integer> entry : buttonAndIds.entrySet()) {
                Button button = entry.getKey();
                if (button != null && button.mouseReleased(mouseX, mouseY, mouseButton)) {
                    return true;
                }
            }

            return false;
        }
    }
}
