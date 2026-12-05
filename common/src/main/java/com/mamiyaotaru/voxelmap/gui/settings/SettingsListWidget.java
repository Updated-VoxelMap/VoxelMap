package com.mamiyaotaru.voxelmap.gui.settings;

import de.voxelmap.voxelconfig.SettingsCategory;
import net.minecraft.util.Mth;
import de.voxelmap.voxelconfig.SettingsGroup;
import de.voxelmap.voxelconfig.SettingsOption;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.GuiMinimapOptions;
import com.mamiyaotaru.voxelmap.gui.overridden.Focus;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import com.mamiyaotaru.voxelmap.gui.overridden.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class SettingsListWidget extends VoxelMapSelectionList<SettingsListWidget.Entry> {
    private static final int OPTION_HEIGHT = 28;
    private static final int HEADER_HEIGHT = 24;
    private final GuiMinimapOptions screen;
    private KeyMapping editingKey;

    public SettingsListWidget(GuiMinimapOptions screen, int x, int y, int width, int height, SettingsCategory category) {
        super(VoxelConstants.getMinecraft(), width, height, y, OPTION_HEIGHT);
        this.screen = screen;
        this.centerListVertically = false;
        updateSizeAndPosition(width, height, x, y);
        populate(category);
    }

    private void populate(SettingsCategory category) {
        for (SettingsGroup group : category.groups()) {
            addEntry(new GroupEntry(group.title()), HEADER_HEIGHT);
            for (SettingsOption<?> option : group.options()) {
                addEntry(new OptionEntry(option), OPTION_HEIGHT);
            }
        }
    }

    /** Appends VoxelMap key binding entries to the list. Call after construction if needed. */
    public void addKeyBindings() {
        addEntry(new GroupEntry(new TranslatableComponent("options.voxelmap.group.keyBindings")), HEADER_HEIGHT);
        KeyMapping[] mappings = VoxelConstants.getVoxelMapInstance().getMapOptions().keyBindings.clone();
        Arrays.sort(mappings);
        for (KeyMapping mapping : mappings) {
            addEntry(new KeyEntry(mapping), OPTION_HEIGHT);
        }
        addEntry(new HelpEntry(new TranslatableComponent("options.voxelmap.controls.unbindHelp")), HEADER_HEIGHT);
    }

    @Override
    public int getRowWidth() {
        return Math.max(120, getWidth() - 10);
    }

    @Override
    protected int scrollBarX() {
        return getX() + getWidth() - 6;
    }

    @Override
    protected boolean entriesCanBeSelected() {
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editingKey != null) {
            MapSettingsManager map = VoxelConstants.getVoxelMapInstance().getMapOptions();
            if (keyCode == InputConstants.KEY_ESCAPE) {
                if (!editingKey.same(map.keyBindMenu))
                    map.setKeyBinding(editingKey, InputConstants.UNKNOWN);
            } else {
                map.setKeyBinding(editingKey, InputConstants.getKey(keyCode, scanCode));
            }
            editingKey = null;
            KeyMapping.resetMapping();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isEditingKey() {
        return editingKey != null;
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        Entry previous = getFocused();
        if (previous != focused && previous instanceof OptionEntry optionEntry)
            Focus.set(optionEntry.control, false);

        super.setFocused(focused);
        if (focused instanceof OptionEntry optionEntry)
            Focus.set(optionEntry.control, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (editingKey != null) {
            VoxelConstants.getVoxelMapInstance().getMapOptions().setKeyBinding(editingKey, InputConstants.Type.MOUSE.getOrCreate(button));
            editingKey = null;
            KeyMapping.resetMapping();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public void commitPendingText() {
        for (Entry entry : children()) {
            if (entry instanceof OptionEntry optionEntry && optionEntry.control instanceof CommitEditBox editBox)
                editBox.commit();
        }
    }

    public abstract static class Entry extends VoxelMapSelectionList.Entry<Entry> {
    }

    private final class GroupEntry extends Entry {
        private final Component title;

        private GroupEntry(Component title) {
            this.title = title;
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight() - 2, 0xAA202020);
            graphics.drawString(screen.getFont(), title.copy().withStyle(ChatFormatting.BOLD), getX() + 8, getY() + 7, 0xFFFFFFFF);
        }
    }

    private final class HelpEntry extends Entry {
        private final Component text;

        private HelpEntry(Component text) {
            this.text = text;
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            graphics.drawString(screen.getFont(), text, getX() + 10, getY() + 7, 0xFFA0A0A0);
        }
    }

    private final class OptionEntry extends Entry {
        private final SettingsOption<?> option;
        private final AbstractWidget control;

        private OptionEntry(SettingsOption<?> option) {
            this.option = option;
            this.control = createControl(option);
        }

        private AbstractWidget createControl(SettingsOption<?> option) {
            return switch (option.controlType()) {
                case TOGGLE -> Button.builder(new TextComponent(""), button -> {
                    setOption(option, !(Boolean) option.value());
                }).bounds(0, 0, 110, 20).build();
                case CHOICE -> Button.builder(new TextComponent(""), button -> screen.cycleChoice(option)).bounds(0, 0, 140, 20).build();
                case SLIDER -> new OptionSlider(castDouble(option));
                case TEXT -> new CommitEditBox(castString(option));
                case ACTION -> Button.builder(new TextComponent(""), button -> {
                    setOption(option, null);
                }).bounds(0, 0, 140, 20).build();
            };
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            boolean enabled = option.enabled();
            int indent = option.indentation() * 12;
            int controlWidth = Mth.clamp(getWidth() / 2, 105, 190);
            control.setWidth(controlWidth);
            control.x = getX() + getWidth() - controlWidth - 8;
            control.y = getY() + 4;
            control.active = enabled;
            if (!enabled && control.isFocused())
                Focus.set(control, false);

            if (control instanceof Button)
                control.setMessage(formatOption(option));
            if (control instanceof OptionSlider slider && !slider.isFocused())
                slider.sync();
            if (control instanceof CommitEditBox editBox)
                editBox.syncIfIdle();

            Component tooltip = enabled || option.disabledReason().getString().isEmpty()
                    ? option.tooltip()
                    : new TextComponent("").append(option.tooltip()).append("\n").append(option.disabledReason().copy().withStyle(ChatFormatting.YELLOW));
            Tooltip.set(control, tooltip.getString().isEmpty() ? null : Tooltip.create(tooltip));

            int labelColor = enabled ? 0xFFFFFFFF : 0xFF808080;
            int labelMaxWidth = control.x - getX() - 20 - indent;
            String label = screen.getFont().plainSubstrByWidth(option.name().getString(), Math.max(20, labelMaxWidth));
            graphics.drawString(screen.getFont(), label, getX() + 10 + indent, getY() + 10, labelColor);
            control.render(graphics.pose(), mouseX, mouseY, delta);
        }

        @Override
        public void visitWidgets(Consumer<AbstractWidget> consumer) {
            consumer.accept(control);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return control.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            return control.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
            return control.mouseDragged(mouseX, mouseY, button, dx, dy);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            return control.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public boolean charTyped(char codePoint, int modifiers) {
            return control.charTyped(codePoint, modifiers);
        }
    }

    private final class OptionSlider extends AbstractSliderButton {
        private final SettingsOption<Double> option;

        private OptionSlider(SettingsOption<Double> option) {
            super(0, 0, 140, 20, new TextComponent(""), normalize(option, option.value()));
            this.option = option;
            updateMessage();
        }

        private void sync() {
            value = normalize(option, option.value());
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(option.format(denormalize(option, value)));
        }

        @Override
        protected void applyValue() {
            option.set(denormalize(option, value));
            updateMessage();
        }
    }

    private final class CommitEditBox extends EditBox {
        private final SettingsOption<String> option;
        private boolean dirty;
        private boolean syncing;

        private CommitEditBox(SettingsOption<String> option) {
            super(screen.getFont(), 0, 0, 140, 20, option.name());
            this.option = option;
            setMaxLength(256);
            setFromOption();
            setHint(new TranslatableComponent("options.voxelmap.value.enterText"));
            setResponder(ignored -> {
                if (!syncing)
                    dirty = true;
            });
        }

        private void syncIfIdle() {
            if (!isFocused() && !dirty && !getValue().equals(option.value()))
                setFromOption();
        }

        private void setFromOption() {
            syncing = true;
            setValue(option.value());
            syncing = false;
        }

        private void commit() {
            if (!dirty)
                return;
            if (option.enabled())
                option.set(getValue());
            dirty = false;
            setFromOption();
        }

        @Override
        public void setFocused(boolean focused) {
            if (!focused && isFocused())
                commit();
            super.setFocused(focused);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                commit();
                setFocused(false);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private final class KeyEntry extends Entry {
        private final KeyMapping mapping;
        private final Button bindButton;
        private final Button resetButton;

        private KeyEntry(KeyMapping mapping) {
            this.mapping = mapping;
            bindButton = Button.builder(new TextComponent(""), button -> editingKey = mapping).bounds(0, 0, 100, 20).build();
            resetButton = Button.builder(new TranslatableComponent("controls.reset"), button -> {
                VoxelConstants.getVoxelMapInstance().getMapOptions().setKeyBinding(mapping, mapping.getDefaultKey());
                KeyMapping.resetMapping();
            }).bounds(0, 0, 55, 20).build();
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            int resetWidth = Math.min(70, Math.max(48, getWidth() / 6));
            int bindWidth = Math.min(150, Math.max(80, getWidth() / 3));
            resetButton.setWidth(resetWidth);
            resetButton.setPosition(getX() + getWidth() - resetWidth - 8, getY() + 4);
            bindButton.setWidth(bindWidth);
            bindButton.setPosition(resetButton.getX() - bindWidth - 4, getY() + 4);
            resetButton.active = !mapping.isDefault();

            MutableComponent keyText = MapSettingsManager.getKeybindDisplayString(mapping).copy();
            if (editingKey == mapping)
                keyText = new TextComponent("> ").withStyle(ChatFormatting.YELLOW).append(keyText).append(" <");
            Component duplicate = duplicateTooltip(mapping);
            if (duplicate != null && editingKey != mapping) {
                keyText = new TextComponent("[ ").withStyle(ChatFormatting.YELLOW).append(keyText).append(" ]");
                bindButton.setTooltip(Tooltip.create(duplicate));
            } else
                bindButton.setTooltip(null);

            bindButton.setMessage(keyText);
            int labelWidth = bindButton.getX() - getX() - 16;
            String label = screen.getFont().plainSubstrByWidth(new TranslatableComponent(mapping.getName()).getString(), Math.max(20, labelWidth));
            graphics.drawString(screen.getFont(), label, getX() + 10, getY() + 10, 0xFFFFFFFF);
            bindButton.render(graphics, mouseX, mouseY, delta);
            resetButton.render(graphics, mouseX, mouseY, delta);
        }

        @Override
        public void visitWidgets(Consumer<AbstractWidget> consumer) {
            consumer.accept(bindButton);
            consumer.accept(resetButton);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return bindButton.mouseClicked(mouseX, mouseY, button) || resetButton.mouseClicked(mouseX, mouseY, button);
        }
    }

    private Component duplicateTooltip(KeyMapping mapping) {
        List<KeyMapping> duplicates = Arrays.stream(VoxelConstants.getMinecraft().options.keyMappings)
                .filter(other -> other != mapping && !mapping.isUnbound() && mapping.same(other)).toList();
        if (duplicates.isEmpty())
            return null;
        MutableComponent names = new TextComponent("");
        for (int i = 0; i < duplicates.size(); i++) {
            if (i > 0)
                names.append(", ");
            names.append(new TranslatableComponent(duplicates.get(i).getName()));
        }
        return new TranslatableComponent("controls.keybinds.duplicateKeybinds", names);
    }

    @SuppressWarnings("unchecked")
    private static void setOption(SettingsOption<?> option, Object value) {
        ((SettingsOption<Object>) option).set(value);
    }

    @SuppressWarnings("unchecked")
    private static Component formatOption(SettingsOption<?> option) {
        SettingsOption<Object> typed = (SettingsOption<Object>) option;
        return typed.format(typed.value());
    }

    @SuppressWarnings("unchecked")
    private static SettingsOption<Double> castDouble(SettingsOption<?> option) {
        return (SettingsOption<Double>) option;
    }

    @SuppressWarnings("unchecked")
    private static SettingsOption<String> castString(SettingsOption<?> option) {
        return (SettingsOption<String>) option;
    }

    private static double normalize(SettingsOption<Double> option, double value) {
        return (value - option.minimum()) / (option.maximum() - option.minimum());
    }

    private static double denormalize(SettingsOption<Double> option, double normalized) {
        double raw = option.minimum() + normalized * (option.maximum() - option.minimum());
        double stepped = Math.round(raw / option.step()) * option.step();
        return Mth.clamp(stepped, option.minimum(), option.maximum());
    }
}
