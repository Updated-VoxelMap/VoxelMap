package com.mamiyaotaru.voxelmap.gui;

import org.lwjgl.input.Keyboard;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.settings.KeyBinding;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiListKeys extends VoxelMapSelectionList<GuiListKeys.RowItem> {
    private final MapSettingsManager options;
    private final GuiMinimapControls parentGui;
    private final ArrayList<RowItem> rowItems = new ArrayList<>();
    private KeyBinding keyForEdit;
    private final HashMap<KeyBinding, ITextComponent> duplicateKeys = new HashMap<>();

    public GuiListKeys(GuiMinimapControls parentScreen) {
        super(VoxelConstants.getMinecraft(), parentScreen.getWidth(), parentScreen.getHeight() - 114, 40, 20);
        this.parentGui = parentScreen;
        this.options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        for (int i = 0; i < this.options.keyBindings.length; ++i) {
            int ii = i;
            this.rowItems.add(new RowItem(this.parentGui,
                    new Button.Builder(new TextComponentString(""), button -> this.keyForEdit = this.options.keyBindings[ii]).bounds(0, 0, 75, 20).build(),
                    new Button.Builder(new TextComponentTranslation("controls.reset"), button -> this.resetKeyBinding(ii)).bounds(0, 0, 50, 20).build(),
                    this.options.keyBindings[i]));
        }
        this.rowItems.sort(Comparator.comparing(entry -> entry.keyMapping));
        this.checkDuplicateKeys();
        this.rowItems.forEach(this::addEntry);
    }

    public boolean keyEditing() {
        return this.keyForEdit != null;
    }

    private void resetKeyBinding(int index) {
        KeyBinding key = this.options.keyBindings[index];
        this.options.setKeyBinding(key, key.getKeyCodeDefault());
        this.checkDuplicateKeys();
        KeyBinding.resetKeyBindingArrayAndHash();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.keyEditing()) {
            this.options.setKeyBinding(this.keyForEdit, button - 100);
            this.keyForEdit = null;
            this.checkDuplicateKeys();
            KeyBinding.resetKeyBindingArrayAndHash();
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.keyEditing()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                boolean isMenuKey = this.keyForEdit.conflicts(this.options.keyBindMenu);
                if (!isMenuKey) {
                    this.options.setKeyBinding(this.keyForEdit, Keyboard.KEY_NONE);
                }
            } else {
                this.options.setKeyBinding(this.keyForEdit, keyCode);
            }
            this.keyForEdit = null;
            this.checkDuplicateKeys();
            KeyBinding.resetKeyBindingArrayAndHash();
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private void checkDuplicateKeys() {
        this.duplicateKeys.clear();
        for (KeyBinding key : this.options.keyBindings) {
            if (key.getKeyCode() != Keyboard.KEY_NONE) {
                KeyBinding[] duplicates = Arrays.stream(minecraft.gameSettings.keyBindings).filter(compare -> key != compare && key.conflicts(compare)).toArray(KeyBinding[]::new);
                if (duplicates.length > 0) {
                    boolean bl = false;
                    ITextComponent details = new TextComponentString("");
                    for (KeyBinding duplicate : duplicates) {
                        if (bl) {
                            details.appendText(", ");
                        }
                        bl = true;
                        details.appendSibling(new TextComponentTranslation(duplicate.getKeyDescription()));
                    }

                    this.duplicateKeys.put(key, new TextComponentTranslation("controls.keybinds.duplicateKeybinds", details));
                }
            }
        }
    }

    @Override
    public int getRowWidth() {
        return 340;
    }

    public class RowItem extends VoxelMapSelectionList.Entry<RowItem> {
        private final GuiMinimapControls parentGui;
        private final Button button;
        private final Button buttonReset;
        private final KeyBinding keyMapping;

        protected RowItem(GuiMinimapControls parentScreen, Button button, Button buttonReset, KeyBinding keyMapping) {
            this.parentGui = parentScreen;
            this.button = button;
            this.buttonReset = buttonReset;
            this.keyMapping = keyMapping;
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            if (this.button != null && this.buttonReset != null) {
                graphics.drawString(this.parentGui.getFont(), new TextComponentTranslation(this.keyMapping.getKeyDescription()), getX() + 5, getY() + 5, 0xFFFFFFFF);

                ITextComponent tooltip = null;

                ITextComponent keyText = new TextComponentString(this.keyMapping.getDisplayName());
                if (GuiListKeys.this.keyForEdit != null && GuiListKeys.this.keyForEdit == this.keyMapping) {
                    keyText = new TextComponentString("")
                            .appendSibling(new TextComponentString("> ").setStyle(new Style().setColor(TextFormatting.YELLOW)))
                            .appendSibling(keyText.createCopy().setStyle(new Style().setColor(TextFormatting.WHITE)))
                            .appendSibling(new TextComponentString(" <").setStyle(new Style().setColor(TextFormatting.YELLOW)));

                } else if (GuiListKeys.this.duplicateKeys.containsKey(this.keyMapping)) {
                    keyText = new TextComponentString("")
                            .appendSibling(new TextComponentString("[ ").setStyle(new Style().setColor(TextFormatting.YELLOW)))
                            .appendSibling(keyText.createCopy().setStyle(new Style().setColor(TextFormatting.WHITE)))
                            .appendSibling(new TextComponentString(" ]").setStyle(new Style().setColor(TextFormatting.YELLOW)));

                    tooltip = GuiListKeys.this.duplicateKeys.get(this.keyMapping);
                }

                if (tooltip != null) {
                    this.button.setTooltip(Tooltip.create(tooltip));
                } else {
                    this.button.setTooltip(null);
                }

                this.button.setMessage(keyText);
                this.button.setX(getX() + getWidth() - 135);
                this.button.setY(getY());
                this.button.render(graphics, mouseX, mouseY, tickDelta);

                this.buttonReset.active = !this.keyMapping.isSetToDefaultValue();
                this.buttonReset.setX(getX() + getWidth() - 55);
                this.buttonReset.setY(getY());
                this.buttonReset.render(graphics, mouseX, mouseY, tickDelta);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            GuiListKeys.this.setSelected(this);
            boolean clicked = false;
            if (this.button != null && this.button.mouseClicked(mouseX, mouseY, button)) {
                clicked = true;
            } else if (this.buttonReset != null && this.buttonReset.mouseClicked(mouseX, mouseY, button)) {
                clicked = true;
            }
            return clicked;
        }
    }

}
