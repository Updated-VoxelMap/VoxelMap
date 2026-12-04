package com.mamiyaotaru.voxelmap.gui;

import org.lwjgl.input.Keyboard;
import com.google.common.collect.ImmutableList;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.GlStateManager;

import com.mamiyaotaru.voxelmap.ColorManager;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.gui.overridden.EnumOptionsMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiColorPickerContainer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.IPopupGuiScreen;
import com.mamiyaotaru.voxelmap.gui.overridden.Popup;
import com.mamiyaotaru.voxelmap.gui.overridden.PopupGuiButton;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import com.mamiyaotaru.voxelmap.util.Waypoint;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiEventListener;
import net.minecraft.client.gui.GuiScreen;
import com.mamiyaotaru.voxelmap.gui.overridden.TooltipRenderUtil;
import com.mamiyaotaru.voxelmap.rendering.RenderPipelines;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;
import com.mamiyaotaru.voxelmap.util.ARGB;

public class GuiAddWaypoint extends GuiScreenMinimap implements IPopupGuiScreen {
    private final MapSettingsManager mapOptions;
    final WaypointManager waypointManager;
    final ColorManager colorManager;
    private final IGuiWaypoints parentGui;
    private PopupGuiButton doneButton;
    private GuiListDimensions dimensionList;
    protected DimensionContainer selectedDimension;
    private ITextComponent tooltip;
    private EditBox waypointName;
    private EditBox waypointX;
    private EditBox waypointY;
    private EditBox waypointZ;
    private int focusedField;
    private PopupGuiButton buttonEnabled;
    private final Waypoint waypoint;
    private boolean choosingColor;
    private boolean choosingIcon;
    private final boolean editing;

    private GuiColorPickerContainer colorPicker;
    private PopupGuiButton colorPickerModeButton;
    private String pickedSuffix;
    private PopupGuiButton popupDoneButton;
    private PopupGuiButton popupCancelButton;

    private float red;
    private float green;
    private float blue;
    private String suffix;
    private boolean enabled;
    protected TreeSet<DimensionContainer> dimensions;

    public GuiAddWaypoint(IGuiWaypoints parentGui, Waypoint waypoint, boolean editing) {
        mapOptions = VoxelConstants.getVoxelMapInstance().getMapOptions();
        this.parentGui = parentGui;
        lastScreen = (GuiScreen) parentGui;

        waypointManager = VoxelConstants.getVoxelMapInstance().getWaypointManager();
        colorManager = VoxelConstants.getVoxelMapInstance().getColorManager();
        this.waypoint = waypoint;
        this.editing = editing;

        red = waypoint.red;
        green = waypoint.green;
        blue = waypoint.blue;
        suffix = waypoint.imageSuffix;
        enabled = waypoint.enabled;
        dimensions = new TreeSet<>(waypoint.dimensions);

        pickedSuffix = suffix;
    }

    @Override
    public void tick() {
    }

    @Override
    public void init() {
        String nameValue = waypointName == null ? waypoint.name : waypointName.getValue();
        String xValue = waypointX == null ? String.valueOf(waypoint.getX()) : waypointX.getValue();
        String yValue = waypointY == null ? String.valueOf(waypoint.getY()) : waypointY.getValue();
        String zValue = waypointZ == null ? String.valueOf(waypoint.getZ()) : waypointZ.getValue();
        int pickerColor = colorPicker == null
                ? ARGB.colorFromFloat(1.0F, red, green, blue)
                : colorPicker.getColor();

        clearWidgets();

        dimensionList = new GuiListDimensions(this);
        waypointName = new EditBox(getFont(), getWidth() / 2 - 100, getHeight() / 6 + 13, 200, 20, new TextComponentString(""));
        waypointName.setValue(nameValue);
        waypointX = new EditBox(getFont(), getWidth() / 2 - 100, getHeight() / 6 + 41 + 13, 56, 20, new TextComponentString(""));
        waypointX.setMaxLength(128);
        waypointX.setValue(xValue);
        waypointY = new EditBox(getFont(), getWidth() / 2 - 28, getHeight() / 6 + 41 + 13, 56, 20, new TextComponentString(""));
        waypointY.setMaxLength(128);
        waypointY.setValue(yValue);
        waypointZ = new EditBox(getFont(), getWidth() / 2 + 44, getHeight() / 6 + 41 + 13, 56, 20, new TextComponentString(""));
        waypointZ.setMaxLength(128);
        waypointZ.setValue(zValue);

        addRenderableWidget(dimensionList);
        addRenderableWidget(waypointName);
        addRenderableWidget(waypointX);
        addRenderableWidget(waypointY);
        addRenderableWidget(waypointZ);

        EditBox fieldToFocus = switch (focusedField) {
            case 1 -> waypointX;
            case 2 -> waypointY;
            case 3 -> waypointZ;
            default -> waypointName;
        };
        setFocused(fieldToFocus);
        fieldToFocus.setFocused(true);


        int buttonListY = getHeight() / 6 + 82 + 6;
        addRenderableWidget(buttonEnabled = new PopupGuiButton(getWidth() / 2 - 101, buttonListY, 100, 20, new TextComponentString(""), button -> enabled = !enabled, this));
        addRenderableWidget(new PopupGuiButton(getWidth() / 2 - 101, buttonListY + 24, 100, 20, new TextComponentString(I18n.format("minimap.waypoints.sortByColor") + ":     "), button -> choosingColor = true, this));
        addRenderableWidget(new PopupGuiButton(getWidth() / 2 - 101, buttonListY + 48, 100, 20, new TextComponentString(I18n.format("minimap.waypoints.sortByIcon") + ":     "), button -> choosingIcon = true, this));
        addRenderableWidget(doneButton = new PopupGuiButton(getWidth() / 2 - 155, getHeight() - 26, 150, 20, new TextComponentTranslation("gui.done"), button -> acceptWaypoint(), this));
        addRenderableWidget(new PopupGuiButton(getWidth() / 2 + 5, getHeight() - 26, 150, 20, new TextComponentTranslation("gui.cancel"), button -> cancelWaypoint(), this));
        doneButton.active = isWaypointInputValid();

        boolean simpleMode = mapOptions.colorPickerMode == 0;
        colorPicker = new GuiColorPickerContainer(getWidth() / 2, getHeight() / 2, 200, 140, simpleMode, picker -> {});
        colorPicker.setColor(pickerColor);
        colorPickerModeButton = new PopupGuiButton(0, 0, 50, 15, new TextComponentString(mapOptions.getListValue(EnumOptionsMinimap.COLOR_PICKER_MODE)), this::updateColorPickerMode, this);
        colorPickerModeButton.setTooltip(Tooltip.create(new TextComponentTranslation("options.minimap.colorPickerMode")));
        popupDoneButton = new PopupGuiButton(getWidth() / 2 - 155, getHeight() - 26, 150, 20, new TextComponentTranslation("gui.done"), button -> closePopupAndApplyChanges(), this);
        popupCancelButton = new PopupGuiButton(getWidth() / 2 + 5, getHeight() - 26, 150, 20, new TextComponentTranslation("gui.cancel"), button -> closePopupAndCancelChanges(), this);
    }

    @Override
    public void removed() {
    }

    private void updateColorPickerMode(Button button) {
        mapOptions.cycleListValue(EnumOptionsMinimap.COLOR_PICKER_MODE);
        colorPicker.updateMode(mapOptions.colorPickerMode == 0);

        button.setMessage(new TextComponentString(mapOptions.getListValue(EnumOptionsMinimap.COLOR_PICKER_MODE)));
    }

    protected void cancelWaypoint() {
        if (parentGui != null) {
            parentGui.accept(false);
            return;
        }

        onClose();
    }

    protected void acceptWaypoint() {
        waypoint.name = waypointName.getValue();
        waypoint.setX(Integer.parseInt(waypointX.getValue()));
        waypoint.setY(Integer.parseInt(waypointY.getValue()));
        waypoint.setZ(Integer.parseInt(waypointZ.getValue()));
        waypoint.red = red;
        waypoint.green = green;
        waypoint.blue = blue;
        waypoint.imageSuffix = suffix;
        waypoint.enabled = enabled;
        waypoint.dimensions.clear();
        waypoint.dimensions.addAll(dimensions);

        if (parentGui != null) {
            parentGui.accept(true);
            return;
        }

        if (editing) {
            waypointManager.saveWaypoints();
            onClose();
            return;
        }

        waypointManager.addWaypoint(waypoint);
        onClose();
    }

    private void closePopupAndApplyChanges() {
        if (choosingColor) {
            choosingColor = false;
            int color = colorPicker.getColor();
            red = ARGB.redFloat(color);
            green = ARGB.greenFloat(color);
            blue = ARGB.blueFloat(color);
        }
        if (choosingIcon) {
            choosingIcon = false;
            suffix = pickedSuffix;
        }
    }

    private void closePopupAndCancelChanges() {
        if (choosingColor) {
            choosingColor = false;
            colorPicker.setColor(ARGB.colorFromFloat(1.0F, red, green, blue));
        }
        if (choosingIcon) {
            choosingIcon = false;
            pickedSuffix = suffix;
        }
    }

    private boolean isWaypointAcceptable() {
        return !popupOpen() && isWaypointInputValid();
    }

    private boolean isWaypointInputValid() {
        try {
            Integer.parseInt(waypointX.getValue());
            Integer.parseInt(waypointY.getValue());
            Integer.parseInt(waypointZ.getValue());

            return !waypointName.getValue().isEmpty();
        } catch (NumberFormatException ignored) {
        }

        return false;
    }

    static List<String> parseCoordinateTriple(String clipboard) {
        if (clipboard == null) {
            return ImmutableList.of();
        }

        String trimmed = clipboard.trim();
        if (trimmed.isEmpty()) {
            return ImmutableList.of();
        }

        String[] parts = trimmed.contains(",") ? trimmed.split(",", -1) : trimmed.split("\\s+");
        if (parts.length != 3) {
            return ImmutableList.of();
        }

        List<String> coordinates = ImmutableList.of(parts[0].trim(), parts[1].trim(), parts[2].trim());
        try {
            coordinates.forEach(Integer::parseInt);
            return coordinates;
        } catch (NumberFormatException ignored) {
            return ImmutableList.of();
        }
    }

    private boolean pasteCoordinateTriple(int keyCode, int scanCode, int modifiers) {
        if (!GuiScreen.isKeyComboCtrlV(keyCode) || !waypointX.isFocused()) {
            return false;
        }

        List<String> coordinates = parseCoordinateTriple(GuiScreen.getClipboardString());
        if (coordinates.isEmpty()) {
            return false;
        }

        waypointX.setValue(coordinates.get(0));
        waypointY.setValue(coordinates.get(1));
        waypointZ.setValue(coordinates.get(2));
        focusedField = 1;
        doneButton.active = isWaypointInputValid();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean pressed = false;
        if (!popupOpen()) {
            if (pasteCoordinateTriple(keyCode, scanCode, modifiers)) {
                return true;
            }

            pressed = super.keyPressed(keyCode, scanCode, modifiers);
            updateFocusedField();

            boolean acceptable = isWaypointAcceptable();
            doneButton.active = acceptable;
            if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && acceptable) {
                acceptWaypoint();
            }
        }

        if (keyCode == Keyboard.KEY_ESCAPE) {
            closePopupAndCancelChanges();
        }

        handlePopupEvents(widget -> widget.keyPressed(keyCode, scanCode, modifiers));

        return pressed;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean pressed = false;
        if (!popupOpen()) {
            pressed = super.charTyped(codePoint, modifiers);
            doneButton.active = isWaypointAcceptable();
        }

        handlePopupEvents(widget -> widget.charTyped(codePoint, modifiers));

        return pressed;
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        if (!popupOpen()) {
            boolean clicked = super.mouseClicked(mouseX, mouseY, button);
            updateFocusedField();
            return clicked;
        }

        handlePopupEvents(widget -> widget.mouseClicked(mouseX, mouseY, button));

        if (choosingIcon && button == 0) {
            Sprite pickedIcon = pickIcon((int) mouseX, (int) mouseY);
            if (pickedIcon != null) {
                pickedSuffix = WaypointManager.toSimpleName(pickedIcon.getIconName().toString()).replace("selectable/", "");
            }
        }

        return false;
    }

    private void updateFocusedField() {
        if (waypointX.isFocused()) {
            focusedField = 1;
        } else if (waypointY.isFocused()) {
            focusedField = 2;
        } else if (waypointZ.isFocused()) {
            focusedField = 3;
        } else if (waypointName.isFocused()) {
            focusedField = 0;
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!popupOpen()) {
            return super.mouseReleased(mouseX, mouseY, button);
        }

        handlePopupEvents(widget -> widget.mouseReleased(mouseX, mouseY, button));

        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!popupOpen()) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }

        handlePopupEvents(widget -> widget.mouseDragged(mouseX, mouseY, button, deltaX, deltaY));

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!popupOpen()) {
            return super.mouseScrolled(mouseX, mouseY, amount);
        }

        handlePopupEvents(widget -> widget.mouseScrolled(mouseX, mouseY, amount));

        return false;
    }

    private void handlePopupEvents(Consumer<GuiEventListener> action) {
        action.accept(popupDoneButton);
        action.accept(popupCancelButton);

        if (choosingColor) {
            action.accept(colorPicker);
            action.accept(colorPickerModeButton);
        }
    }

    @Override
    public boolean overPopup(int mouseX, int mouseY) {
        return popupOpen();
    }

    @Override
    public boolean popupOpen() {
        return choosingColor || choosingIcon;
    }

    @Override
    public void popupAction(Popup popup, int action) {
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {
        if (!popupOpen()) {
            super.renderBlurredBackground(partialTick);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        tooltip = null;

        super.render(graphics, popupOpen() ? 0 : mouseX, popupOpen() ? 0 : mouseY, delta);

        graphics.drawCenteredString(getFont(), (parentGui == null || !parentGui.isEditing()) && !editing ? I18n.format("minimap.waypoints.new") : I18n.format("minimap.waypoints.edit"), getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(getFont(), I18n.format("minimap.waypoints.name"), getWidth() / 2 - 100, getHeight() / 6, 0xFFFFFFFF);
        graphics.drawString(getFont(), "X", getWidth() / 2 - 100, getHeight() / 6 + 41, 0xFFFFFFFF);
        graphics.drawString(getFont(), "Y", getWidth() / 2 - 28, getHeight() / 6 + 41, 0xFFFFFFFF);
        graphics.drawString(getFont(), "Z", getWidth() / 2 + 44, getHeight() / 6 + 41, 0xFFFFFFFF);

        buttonEnabled.setMessage(new TextComponentString(I18n.format("minimap.waypoints.enabled") + " " + (enabled ? I18n.format("options.on") : I18n.format("options.off"))));

        int buttonListY = getHeight() / 6 + 88;
        int color = ARGB.colorFromFloat(1.0F, red, green, blue);

        graphics.fill(getWidth() / 2 - 25, buttonListY + 24 + 5, getWidth() / 2 - 25 + 16, buttonListY + 24 + 5 + 10, color);

        TextureAtlas chooser = waypointManager.getTextureAtlasChooser();
        Sprite icon = chooser.getAtlasSprite("selectable/" + suffix);
        if (icon == chooser.getMissingImage()) {
            icon = chooser.getAtlasSprite(WaypointManager.fallbackIconLocation);
        }
        icon.blit(graphics, RenderPipelines.GUI_TEXTURED, getWidth() / 2 - 25, buttonListY + 48 + 2, 16, 16, color);

        if (popupOpen()) {
            graphics.flush();
            super.renderBlurredBackground(delta);
            GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);

            renderTransparentBackground(graphics);

            if (choosingColor) {
                // render title
                graphics.drawCenteredString(getFont(), I18n.format("minimap.waypoints.colorPicker.title"), getWidth() / 2, 20, 0xFFFFFFFF);

                // render color picker background
                int x0 = colorPicker.getX() - (colorPicker.getWidth() / 2) - 30;
                int y0 = colorPicker.getY() - (colorPicker.getHeight() / 2) - 10;
                int x1 = colorPicker.getWidth() + 60;
                int y1 = colorPicker.getHeight() + 30;
                TooltipRenderUtil.renderTooltipBackground(graphics, x0, y0, x1, y1, 0);

                // render color picker
                colorPicker.render(graphics, mouseX, mouseY, delta);
                int pickerColor = colorPicker.getColor();
                int red = ARGB.red(pickerColor);
                int green = ARGB.green(pickerColor);
                int blue = ARGB.blue(pickerColor);

                // render color text
                String text = "R: " + red + ", G: " + green + ", B: " + blue + " (#" + String.format("%06X", pickerColor & 0xFFFFFF) + ")";
                int textX = (getWidth() - colorPicker.getWidth()) / 2;
                int textY = (getHeight() + colorPicker.getHeight()) / 2 + 10;
                int textWidth = getFont().getStringWidth(text);
                graphics.fill(textX - 2, textY - 1, textX + textWidth + 2, textY + 9, pickerColor);
                graphics.fill(textX - 1, textY, textX + textWidth + 1, textY + 8, ARGB.black(0.15F));
                graphics.drawString(getFont(), text, textX, textY, 0xFFFFFFFF, false);

                // render color picker mode button
                int buttonX = (getWidth() + colorPicker.getWidth()) / 2 - colorPickerModeButton.getWidth() + 18;
                int buttonY = (getHeight() + colorPicker.getHeight()) / 2 + 6;
                colorPickerModeButton.setPosition(buttonX, buttonY);
                colorPickerModeButton.render(graphics, mouseX, mouseY, delta);
            }

            if (choosingIcon) {
                // render title
                graphics.drawCenteredString(getFont(), I18n.format("minimap.waypoints.iconPicker.title"), getWidth() / 2, 20, 0xFFFFFFFF);

                // render icon picker
                int pickerX = (getWidth() - chooser.getWidth()) / 2;
                int pickerY = (getHeight() - chooser.getHeight()) / 2;
                for (Sprite pickerIcon : chooser.getUploadedSprites()) {
                    pickerIcon.blit(graphics, RenderPipelines.GUI_TEXTURED, pickerIcon.getOriginX() + pickerX, pickerIcon.getOriginY() + pickerY, pickerIcon.getIconWidth(), pickerIcon.getIconHeight(), 0xBFFFFFFF);
                }

                // render selected icon
                Sprite currentIcon = chooser.getAtlasSprite("selectable/" + pickedSuffix);
                if (currentIcon == chooser.getMissingImage()) {
                    currentIcon = chooser.getAtlasSprite(WaypointManager.fallbackIconLocation);
                }
                int iconX = currentIcon.getOriginX() + pickerX;
                int iconY = currentIcon.getOriginY() + pickerY;
                currentIcon.blit(graphics, RenderPipelines.GUI_TEXTURED, iconX, iconY, currentIcon.getIconWidth(), currentIcon.getIconHeight(), color);

                // render hovered icon
                Sprite hoveredIcon = pickIcon(mouseX, mouseY);
                if (hoveredIcon != null) {
                    int iconColor = currentIcon.getIconName().equals(hoveredIcon.getIconName()) ? color : 0xFFFFFFFF;
                    int iconWidth = (int) (hoveredIcon.getIconWidth() * 1.25F);
                    int iconHeight = (int) (hoveredIcon.getIconHeight() * 1.25F);
                    iconX = (hoveredIcon.getOriginX() + pickerX) - ((iconWidth - hoveredIcon.getIconWidth()) / 2);
                    iconY = (hoveredIcon.getOriginY() + pickerY) - ((iconHeight - hoveredIcon.getIconHeight()) / 2);

                    hoveredIcon.blit(graphics, RenderPipelines.GUI_TEXTURED, iconX, iconY, iconWidth, iconHeight, iconColor);

                    tooltip = new TextComponentTranslation("minimap.waypoints.icon." + WaypointManager.toSimpleName(hoveredIcon.getIconName().toString()).replace("selectable/", ""));
                }
            }

            popupDoneButton.render(graphics, mouseX, mouseY, delta);
            popupCancelButton.render(graphics, mouseX, mouseY, delta);
        }

        if (tooltip != null) {
            renderTooltip(graphics, tooltip, mouseX, mouseY);
        }
    }

    private Sprite pickIcon(int mouseX, int mouseY) {
        TextureAtlas chooser = waypointManager.getTextureAtlasChooser();

        int anchorX = (int) (getWidth() / 2.0F - chooser.getWidth() / 2.0F);
        int anchorY = (int) (getHeight() / 2.0F - chooser.getHeight() / 2.0F);

        Sprite icon = chooser.getIconAt(mouseX - anchorX, mouseY - anchorY);
        if (icon == chooser.getMissingImage()) {
            return null;
        }

        return icon;
    }

    public void setSelectedDimension(DimensionContainer dimension) {
        selectedDimension = dimension;
    }

    public void toggleDimensionSelected() {
        DimensionContainer currentDimension = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().world);
        if (dimensions.size() > 1 && dimensions.contains(selectedDimension) && selectedDimension != currentDimension) {
            dimensions.remove(selectedDimension);
        } else {
            dimensions.add(selectedDimension);
        }

    }

    protected void setTooltip(ITextComponent tooltip) {
        this.tooltip = tooltip;
    }
}
