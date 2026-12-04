package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.RadarSettingsManager;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;

public class GuiMobs extends GuiScreenMinimap {
    protected final RadarSettingsManager options;
    protected ITextComponent screenTitle;
    private GuiListMobs mobsList;
    private Button buttonEnable;
    private Button buttonDisable;
    protected EditBox filter;
    private ITextComponent tooltip;
    protected ResourceLocation selectedMobId;

    public GuiMobs(GuiScreen parentScreen, RadarSettingsManager options) {
        this.lastScreen = parentScreen;
        this.options = options;
    }

    @Override
    public void tick() {
    }

    @Override
    public void init() {
        String filterValue = filter == null ? "" : filter.getValue();

        screenTitle = new TextComponentTranslation("options.minimap.mobs.title");

        mobsList = new GuiListMobs(this);
        int filterStringWidth = getFont().getStringWidth(I18n.format("minimap.waypoints.filter") + ":");
        filter = new EditBox(getFont(), getWidth() / 2 - 153 + filterStringWidth + 5, getHeight() - 54, 305 - filterStringWidth - 5, 20, new TextComponentString(""));
        filter.setMaxLength(35);
        filter.setResponder(this::filterUpdated);
        filter.setValue(filterValue);

        addRenderableWidget(mobsList);
        addRenderableWidget(filter);
        setFocused(filter);
        addRenderableWidget(buttonEnable = new Button.Builder(new TextComponentTranslation("options.minimap.mobs.enable"), button -> setMobEnabled(selectedMobId, true)).bounds(getWidth() / 2 - 154, getHeight() - 26, 100, 20).build());
        addRenderableWidget(buttonDisable = new Button.Builder(new TextComponentTranslation("options.minimap.mobs.disable"), button -> setMobEnabled(selectedMobId, false)).bounds(getWidth() / 2 - 50, getHeight() - 26, 100, 20).build());
        addRenderableWidget(new Button.Builder(new TextComponentTranslation("gui.done"), button -> onClose()).bounds(getWidth() / 2 + 4 + 50, getHeight() - 26, 100, 20).build());

        boolean isSomethingSelected = selectedMobId != null;
        buttonEnable.active = isSomethingSelected;
        buttonDisable.active = isSomethingSelected;
    }

    private void filterUpdated(String string) {
        mobsList.updateFilter(string.toLowerCase());
    }

    protected void setSelectedMob(ResourceLocation id) {
        selectedMobId = id;
    }

    private boolean isMobEnabled(ResourceLocation mobId) {
        return !options.hiddenMobs.contains(mobId);
    }

    private void setMobEnabled(ResourceLocation mobId, boolean enabled) {
        if (enabled) {
            options.hiddenMobs.remove(mobId);
        } else {
            options.hiddenMobs.add(mobId);
        }
    }

    protected void toggleMobVisibility() {
        setMobEnabled(selectedMobId, !isMobEnabled(selectedMobId));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        tooltip = null;

        super.render(graphics, mouseX, mouseY, delta);

        graphics.drawCenteredString(getFont(), screenTitle, getWidth() / 2, 20, 0xFFFFFFFF);
        graphics.drawString(getFont(), I18n.format("minimap.waypoints.filter") + ":", getWidth() / 2 - 153, getHeight() - 49, 0xFFA0A0A0);

        boolean isSomethingSelected = selectedMobId != null;
        buttonEnable.active = isSomethingSelected && !isMobEnabled(selectedMobId);
        buttonDisable.active = isSomethingSelected && isMobEnabled(selectedMobId);

        if (tooltip != null) {
            renderTooltip(graphics, tooltip, mouseX, mouseY);
        }
    }

    protected void setTooltip(ITextComponent tooltip) {
        this.tooltip = tooltip;
    }
}
