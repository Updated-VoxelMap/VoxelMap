package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class GuiListKeys extends VoxelMapSelectionList<GuiListKeys.RowItem> {
    private final MapSettingsManager options;
    private final GuiMinimapControls parentGui;
    private final ArrayList<RowItem> rowItems = new ArrayList<>();
    private KeyMapping keyForEdit;
    private final HashMap<KeyMapping, Component> duplicateKeys = new HashMap<>();

    public GuiListKeys(GuiMinimapControls parentScreen) {
        super(VoxelConstants.getMinecraft(), parentScreen.getWidth(), parentScreen.getHeight() - 114, 40, 20);
        this.parentGui = parentScreen;
        this.options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        for (int i = 0; i < this.options.keyBindings.length; ++i) {
            int ii = i;
            this.rowItems.add(new RowItem(this.parentGui,
                    new Button.Builder(new TextComponent(""), button -> this.keyForEdit = this.options.keyBindings[ii]).bounds(0, 0, 75, 20).build(),
                    new Button.Builder(new TranslatableComponent("controls.reset"), button -> this.resetKeyMapping(ii)).bounds(0, 0, 50, 20).build(),
                    this.options.keyBindings[i]));
        }
        this.rowItems.sort(Comparator.comparing(entry -> entry.keyMapping));
        this.checkDuplicateKeys();
        this.rowItems.forEach(this::addEntry);
    }

    public boolean keyEditing() {
        return this.keyForEdit != null;
    }

    private void resetKeyMapping(int index) {
        KeyMapping key = this.options.keyBindings[index];
        this.options.setKeyBinding(key, key.getDefaultKey());
        this.checkDuplicateKeys();
        KeyMapping.resetMapping();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.keyEditing()) {
            this.options.setKeyBinding(this.keyForEdit, InputConstants.Type.MOUSE.getOrCreate(button));
            this.keyForEdit = null;
            this.checkDuplicateKeys();
            KeyMapping.resetMapping();
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.keyEditing()) {
            if (keyCode == InputConstants.KEY_ESCAPE) {
                boolean isMenuKey = this.keyForEdit.same(this.options.keyBindMenu);
                if (!isMenuKey) {
                    this.options.setKeyBinding(this.keyForEdit, InputConstants.UNKNOWN);
                }
            } else {
                this.options.setKeyBinding(this.keyForEdit, InputConstants.getKey(keyCode, scanCode));
            }
            this.keyForEdit = null;
            this.checkDuplicateKeys();
            KeyMapping.resetMapping();
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private void checkDuplicateKeys() {
        this.duplicateKeys.clear();
        for (KeyMapping key : this.options.keyBindings) {
            if (!key.isUnbound()) {
                KeyMapping[] duplicates = Arrays.stream(minecraft.options.keyMappings).filter(compare -> key != compare && key.same(compare)).toArray(KeyMapping[]::new);
                if (duplicates.length > 0) {
                    boolean bl = false;
                    MutableComponent details = new TextComponent("");
                    for (KeyMapping duplicate : duplicates) {
                        if (bl) {
                            details.append(", ");
                        }
                        bl = true;
                        details.append(new TranslatableComponent(duplicate.getName()));
                    }

                    this.duplicateKeys.put(key, new TranslatableComponent("controls.keybinds.duplicateKeybinds", details));
                }
            }
        }
    }

    @Override
    public int getRowWidth() {
        return 340;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
    }

    public class RowItem extends VoxelMapSelectionList.Entry<RowItem> {
        private final GuiMinimapControls parentGui;
        private final Button button;
        private final Button buttonReset;
        private final KeyMapping keyMapping;

        protected RowItem(GuiMinimapControls parentScreen, Button button, Button buttonReset, KeyMapping keyMapping) {
            this.parentGui = parentScreen;
            this.button = button;
            this.buttonReset = buttonReset;
            this.keyMapping = keyMapping;
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            if (this.button != null && this.buttonReset != null) {
                graphics.drawString(this.parentGui.getFont(), new TranslatableComponent(this.keyMapping.getName()), getX() + 5, getY() + 5, 0xFFFFFFFF);

                Component tooltip = null;

                MutableComponent keyText = MapSettingsManager.getKeybindDisplayString(this.keyMapping).copy();
                if (GuiListKeys.this.keyForEdit != null && GuiListKeys.this.keyForEdit == this.keyMapping) {
                    keyText = new TextComponent("")
                            .append(new TextComponent("> ").withStyle(ChatFormatting.YELLOW))
                            .append(keyText.copy().withStyle(ChatFormatting.WHITE))
                            .append(new TextComponent(" <").withStyle(ChatFormatting.YELLOW));

                } else if (GuiListKeys.this.duplicateKeys.containsKey(this.keyMapping)) {
                    keyText = new TextComponent("")
                            .append(new TextComponent("[ ").withStyle(ChatFormatting.YELLOW))
                            .append(keyText.copy().withStyle(ChatFormatting.WHITE))
                            .append(new TextComponent(" ]").withStyle(ChatFormatting.YELLOW));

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

                this.buttonReset.active = !this.keyMapping.isDefault();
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
