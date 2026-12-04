package com.mamiyaotaru.voxelmap.gui;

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
import org.lwjgl.input.Keyboard;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiSubworldEdit extends GuiScreenMinimap implements BooleanConsumer {
    private final WaypointManager waypointManager;
    private final ArrayList<?> knownSubworldNames;
    private final String originalSubworldName;
    private String currentSubworldName = "";
    private EditBox subworldNameField;
    private Button doneButton;
    private Button deleteButton;
    private boolean deleteClicked;

    public GuiSubworldEdit(GuiScreen parent, String subworldName) {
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
        this.subworldNameField = new EditBox(this.getFont(), this.getWidth() / 2 - 100, this.getHeight() / 6 + 13, 200, 20, new TextComponentString(""));
        this.setFocused(this.subworldNameField);
        this.subworldNameField.setFocused(true);
        this.subworldNameField.setValue(nameValue);
        this.addRenderableWidget(this.subworldNameField);
        this.addRenderableWidget(this.doneButton = new Button.Builder(new TextComponentTranslation("gui.done"), button -> this.changeNameClicked()).bounds(this.getWidth() / 2 - 155, this.getHeight() - 26, 150, 20).build());
        this.addRenderableWidget(new Button.Builder(new TextComponentTranslation("gui.cancel"), button -> this.onClose()).bounds(this.getWidth() / 2 + 5, this.getHeight() - 26, 150, 20).build());
        int buttonListY = this.getHeight() / 6 + 82 + 6;
        this.addRenderableWidget(this.deleteButton = new Button.Builder(new TextComponentTranslation("selectServer.delete"), button -> this.deleteClicked()).bounds(this.getWidth() / 2 - 50, buttonListY + 24, 100, 20).build());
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
        ITextComponent title = new TextComponentTranslation("worldmap.subworld.deleteConfirm");
        ITextComponent explanation = new TextComponentTranslation("selectServer.deleteWarning", this.originalSubworldName);
        ITextComponent affirm = new TextComponentTranslation("selectServer.deleteButton");
        ITextComponent deny = new TextComponentTranslation("gui.cancel");
        ConfirmScreen confirmScreen = new ConfirmScreen(this, title, explanation, affirm, deny);
        VoxelConstants.getMinecraft().displayGuiScreen(confirmScreen);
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
        if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && acceptable) {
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
        graphics.drawCenteredString(this.getFont(), new TextComponentTranslation("worldmap.subworld.edit"), this.getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(this.getFont(), new TextComponentTranslation("worldmap.subworld.name"), this.getWidth() / 2 - 100, this.getHeight() / 6, 0xFFA0A0A0);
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
