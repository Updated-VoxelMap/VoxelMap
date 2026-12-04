package com.mamiyaotaru.voxelmap.gui;

import org.lwjgl.input.Keyboard;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.BooleanConsumer;
import java.util.ArrayList;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import com.mamiyaotaru.voxelmap.gui.overridden.ConfirmScreen;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiSubworldsSelect extends GuiScreenMinimap implements BooleanConsumer {
    private ITextComponent title;
    private ITextComponent select;
    private boolean multiworld;
    private EditBox newNameField;
    private Button newNameButton;
    private boolean newWorld;
    private String[] worlds;
    private final WaypointManager waypointManager;
    private final int lastCameraType;

    public GuiSubworldsSelect(GuiScreen parent) {
        lastScreen = parent;
        waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
        lastCameraType = VoxelConstants.getMinecraft().gameSettings.thirdPersonView;
    }

    @Override
    public void init() {
        ArrayList<String> knownSubworldNames = new ArrayList<>(this.waypointManager.getKnownSubworldNames());
        if (!this.multiworld && !this.waypointManager.isMultiworld() && !VoxelConstants.isRealmServer()) {
            ConfirmScreen confirmScreen = new ConfirmScreen(this, new TextComponentTranslation("worldmap.multiworld.isThisMultiworld"), new TextComponentTranslation("worldmap.multiworld.explanation"), new TextComponentTranslation("gui.yes"), new TextComponentTranslation("gui.no"));
            VoxelConstants.getMinecraft().displayGuiScreen(confirmScreen);
        } else {
            VoxelConstants.getMinecraft().gameSettings.thirdPersonView = 0;
        }

        this.title = new TextComponentTranslation("worldmap.multiworld.title");
        this.select = new TextComponentTranslation("worldmap.multiworld.select");
        this.clearWidgets();
        int centerX = this.width / 2;
        int buttonsPerRow = this.width / 150;
        if (buttonsPerRow == 0) {
            buttonsPerRow = 1;
        }

        int buttonWidth = this.width / buttonsPerRow - 5;
        int xSpacing = (this.width - buttonsPerRow * buttonWidth) / 2;
        Button cancelBtn = new Button.Builder(new TextComponentTranslation("gui.cancel"), button -> VoxelConstants.getMinecraft().displayGuiScreen(null)).bounds(centerX - 100, this.height - 30, 200, 20).build();
        this.addRenderableWidget(cancelBtn);
        knownSubworldNames.sort((name1, name2) -> -String.CASE_INSENSITIVE_ORDER.compare(name1, name2));
        int numKnownSubworlds = knownSubworldNames.size();
        int completeRows = (int) Math.floor((float) (numKnownSubworlds + 1) / buttonsPerRow);
        int lastRowShiftBy = (int) (Math.ceil((float) (numKnownSubworlds + 1) / buttonsPerRow) * buttonsPerRow - (numKnownSubworlds + 1));
        this.worlds = new String[numKnownSubworlds];
        Button[] selectButtons = new Button[numKnownSubworlds + 1];
        Button[] editButtons = new Button[numKnownSubworlds + 1];

        for (int t = 0; t < numKnownSubworlds; ++t) {
            int shiftBy = 1;
            if (t / buttonsPerRow >= completeRows) {
                shiftBy = lastRowShiftBy + 1;
            }

            this.worlds[t] = knownSubworldNames.get(t);
            int tt = t;
            int i = (buttonsPerRow - shiftBy - t % buttonsPerRow) * buttonWidth;
            selectButtons[t] = new Button.Builder(new TextComponentString(this.worlds[t]), button -> this.worldSelected(this.worlds[tt])).bounds(i + xSpacing, this.height - 60 - t / buttonsPerRow * 21, buttonWidth - 32, 20).build();
            editButtons[t] = new Button.Builder(new TextComponentString("⚒"), button -> this.editWorld(this.worlds[tt])).bounds(i + xSpacing + buttonWidth - 32, this.height - 60 - t / buttonsPerRow * 21, 30, 20).build();
            this.addRenderableWidget(selectButtons[t]);
            this.addRenderableWidget(editButtons[t]);
        }

        int numButtons = selectButtons.length - 1;
        int i = (buttonsPerRow - 1 - lastRowShiftBy - numButtons % buttonsPerRow) * buttonWidth;
        String previousNewName = this.newNameField == null ? "" : this.newNameField.getValue();
        this.newNameField = new EditBox(this.getFont(), i + xSpacing + 1, this.height - 60 - numButtons / buttonsPerRow * 21 + 1, buttonWidth - 4, 18, new TextComponentString(""));
        this.newNameField.setValue(previousNewName);
        if (!this.newWorld) {
            this.newNameButton = new Button.Builder(new TextComponentString("< " + I18n.format("worldmap.multiworld.newName") + " >"), button -> this.showNewNameField()).bounds(i + xSpacing, this.height - 60 - numButtons / buttonsPerRow * 21, buttonWidth - 2, 20).build();
            this.addRenderableWidget(this.newNameButton);
        } else {
            this.addRenderableWidget(this.newNameField);
            this.focusNewNameField();
        }
    }

    @Override
    public void accept(boolean b) {
        if (!b) {
            this.onClose();
        } else {
            this.multiworld = true;
            VoxelConstants.getMinecraft().displayGuiScreen(this);
        }

    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean wasNewWorld = this.newWorld;
        boolean clicked = super.mouseClicked(mouseX, mouseY, button);
        if (!wasNewWorld && this.newWorld) {
            this.focusNewNameField();
        }

        return clicked;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.newWorld && this.newNameField.isFocused() && (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER)) {
            String newName = this.newNameField.getValue();
            if (newName != null && !newName.isEmpty()) {
                this.worldSelected(newName);
                return true;
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int titleStringWidth = this.getFont().getStringWidth(this.title.getFormattedText());
        titleStringWidth = Math.max(titleStringWidth, this.getFont().getStringWidth(this.select.getFormattedText()));
        graphics.fill(this.width / 2 - titleStringWidth / 2 - 5, 0, this.width / 2 + titleStringWidth / 2 + 5, 27, -1073741824);
        graphics.drawString(this.getFont(), this.title, this.width / 2, 5, 0xFFFFFFFF);
        graphics.drawString(this.getFont(), this.select, this.width / 2, 15, 0xFFFF0000);

        super.render(graphics, mouseX, mouseY, delta);

    }

    @Override
    public void renderMenuBackground(GuiGraphics graphics) {
    }

    @Override
    public void renderBlurredBackground(float partialTick) {
    }

    @Override
    public void removed() {
        VoxelConstants.getMinecraft().gameSettings.thirdPersonView = lastCameraType;
    }

    private void worldSelected(String selectedSubworldName) {
        this.waypointManager.setSubworldName(selectedSubworldName, false);
        this.onClose();
    }

    private void showNewNameField() {
        this.newWorld = true;
        if (this.newNameButton != null) {
            this.removeWidget(this.newNameButton);
            this.newNameButton = null;
        }

        this.addRenderableWidget(this.newNameField);
        this.focusNewNameField();
    }

    private void focusNewNameField() {
        this.setFocused(this.newNameField);
        this.newNameField.setFocused(true);
    }

    private void editWorld(String subworldNameToEdit) {
        VoxelConstants.getMinecraft().displayGuiScreen(new GuiSubworldEdit(this, subworldNameToEdit));
    }
}
