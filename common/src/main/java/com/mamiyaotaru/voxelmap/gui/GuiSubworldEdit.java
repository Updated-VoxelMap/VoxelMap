package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.ArrayList;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;

public class GuiSubworldEdit extends GuiScreenMinimap implements BooleanConsumer {
    private final WaypointManager waypointManager;
    private final ArrayList<?> knownSubworldNames;
    private final String originalSubworldName;
    private String currentSubworldName = "";
    private EditBox subworldNameField;
    private Button doneButton;
    private Button deleteButton;
    private boolean deleteClicked;

    public GuiSubworldEdit(Screen parent, String subworldName) {
        this.lastScreen = parent;

        this.waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
        this.originalSubworldName = subworldName;
        this.knownSubworldNames = new ArrayList<Object>(this.waypointManager.getKnownSubworldNames());
    }

    @Override
    public void tick() {
    }

    @Override
    public void init() {
        String nameValue = this.subworldNameField == null ? this.originalSubworldName : this.subworldNameField.getValue();

        this.clearWidgets();
        this.subworldNameField = new EditBox(this.getFont(), this.getWidth() / 2 - 100, this.getHeight() / 6 + 13, 200, 20, new TextComponent(""));
        this.setFocused(this.subworldNameField);
        this.subworldNameField.setFocused(true);
        this.subworldNameField.setValue(nameValue);
        this.addRenderableWidget(this.subworldNameField);
        this.addRenderableWidget(this.doneButton = new Button.Builder(new TranslatableComponent("gui.done"), button -> this.changeNameClicked()).bounds(this.getWidth() / 2 - 155, this.getHeight() - 26, 150, 20).build());
        this.addRenderableWidget(new Button.Builder(new TranslatableComponent("gui.cancel"), button -> this.onClose()).bounds(this.getWidth() / 2 + 5, this.getHeight() - 26, 150, 20).build());
        int buttonListY = this.getHeight() / 6 + 82 + 6;
        this.addRenderableWidget(this.deleteButton = new Button.Builder(new TranslatableComponent("selectServer.delete"), button -> this.deleteClicked()).bounds(this.getWidth() / 2 - 50, buttonListY + 24, 100, 20).build());
        this.doneButton.active = this.isNameAcceptable();
        this.deleteButton.active = this.originalSubworldName.equals(this.subworldNameField.getValue());
    }

    @Override
    public void removed() {
    }

    private void changeNameClicked() {
        if (!this.currentSubworldName.equals(this.originalSubworldName)) {
            this.waypointManager.changeSubworldName(this.originalSubworldName, this.currentSubworldName);
        }

        this.onClose();
    }

    private void deleteClicked() {
        this.deleteClicked = true;
        Component title = new TranslatableComponent("worldmap.subworld.deleteConfirm");
        Component explanation = new TranslatableComponent("selectServer.deleteWarning", this.originalSubworldName);
        Component affirm = new TranslatableComponent("selectServer.deleteButton");
        Component deny = new TranslatableComponent("gui.cancel");
        ConfirmScreen confirmScreen = new ConfirmScreen(this, title, explanation, affirm, deny);
        VoxelConstants.getMinecraft().setScreen(confirmScreen);
    }

    @Override
    public void accept(boolean b) {
        if (this.deleteClicked) {
            this.deleteClicked = false;
            if (b) {
                this.waypointManager.deleteSubworld(this.originalSubworldName);
            }

            this.onClose();
        }

    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean OK = super.keyPressed(keyCode, scanCode, modifiers);
        boolean acceptable = this.isNameAcceptable();
        this.doneButton.active = this.isNameAcceptable();
        this.deleteButton.active = this.originalSubworldName.equals(this.subworldNameField.getValue());
        if ((keyCode == 257 || keyCode == 335) && acceptable) {
            this.changeNameClicked();
        }

        return OK;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean OK = super.charTyped(codePoint, modifiers);
        boolean acceptable = this.isNameAcceptable();
        this.doneButton.active = this.isNameAcceptable();
        this.deleteButton.active = this.originalSubworldName.equals(this.subworldNameField.getValue());
        if (codePoint == '\r' && acceptable) {
            this.changeNameClicked();
        }

        return OK;
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.subworldNameField.mouseClicked(mouseX, mouseY, button);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.drawCenteredString(this.getFont(), new TranslatableComponent("worldmap.subworld.edit"), this.getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(this.getFont(), new TranslatableComponent("worldmap.subworld.name"), this.getWidth() / 2 - 100, this.getHeight() / 6, 0xFFA0A0A0);
        this.subworldNameField.render(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
    }

    private boolean isNameAcceptable() {
        boolean acceptable;
        this.currentSubworldName = this.subworldNameField.getValue();
        acceptable = !this.currentSubworldName.isEmpty();
        return acceptable && (this.currentSubworldName.equals(this.originalSubworldName) || !this.knownSubworldNames.contains(this.currentSubworldName));
    }
}
