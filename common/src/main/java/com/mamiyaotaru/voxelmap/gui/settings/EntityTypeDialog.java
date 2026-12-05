package com.mamiyaotaru.voxelmap.gui.settings;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mamiyaotaru.voxelmap.Radar;
import com.mamiyaotaru.voxelmap.RadarSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.entityrender.EntityMapImageManager;
import com.mamiyaotaru.voxelmap.gui.GuiMinimapOptions;
import com.mamiyaotaru.voxelmap.gui.overridden.Focus;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiIconButton;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.util.VoxelMapMobCategory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapWidget;
import com.mamiyaotaru.voxelmap.gui.overridden.EditBox;
import com.mamiyaotaru.voxelmap.gui.overridden.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.apache.logging.log4j.Level;

public final class EntityTypeDialog extends VoxelMapWidget implements ContainerEventHandler {
    private final GuiMinimapOptions screen;
    private final int dialogX;
    private final int dialogY;
    private final int dialogWidth;
    private final int dialogHeight;
    private final EditBox filter;
    private final EntityList list;
    private final Button done;
    private final List<? extends GuiEventListener> children;
    private GuiEventListener focused;
    private boolean dragging;

    public EntityTypeDialog(GuiMinimapOptions screen, Runnable closeAction) {
        this(screen, closeAction, "", ignored -> {});
    }

    public EntityTypeDialog(GuiMinimapOptions screen, Runnable closeAction, String initialFilter, Consumer<String> filterChanged) {
        super(0, 0, screen.getWidth(), screen.getHeight(), new TranslatableComponent("options.voxelmap.entityDialog.title"));
        this.screen = screen;
        this.dialogWidth = Math.min(500, Math.max(180, screen.getWidth() - 24));
        this.dialogHeight = Math.min(360, Math.max(150, screen.getHeight() - 24));
        this.dialogX = (screen.getWidth() - dialogWidth) / 2;
        this.dialogY = (screen.getHeight() - dialogHeight) / 2;

        int innerX = dialogX + 12;
        int innerWidth = dialogWidth - 24;
        this.list = new EntityList(innerX, dialogY + 56, innerWidth, dialogHeight - 90);
        this.filter = new EditBox(screen.getFont(), innerX, dialogY + 30, innerWidth, 20, new TranslatableComponent("options.voxelmap.entityDialog.search"));
        this.filter.setHint(new TranslatableComponent("options.voxelmap.entityDialog.search"));
        this.filter.setMaxLength(128);
        this.filter.setResponder(value -> {
            list.filter(value);
            filterChanged.accept(value);
        });
        this.filter.setValue(initialFilter);
        this.done = Button.builder(new TranslatableComponent("gui.done"), ignored -> closeAction.run())
                .bounds(dialogX + dialogWidth / 2 - 75, dialogY + dialogHeight - 26, 150, 20).build();
        this.children = List.of(filter, list, done);
        setFocused(filter);
        filter.setFocused(true);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        graphics.fill(0, 0, screen.getWidth(), screen.getHeight(), 0x99000000);
        graphics.fill(dialogX, dialogY, dialogX + dialogWidth, dialogY + dialogHeight, 0xFF181818);
        graphics.fill(dialogX, dialogY, dialogX + dialogWidth, dialogY + 24, 0xFF303030);
        graphics.drawCenteredString(screen.getFont(), getMessage().copy().withStyle(ChatFormatting.BOLD), screen.getWidth() / 2, dialogY + 8, 0xFFFFFFFF);

        filter.render(graphics, mouseX, mouseY, delta);
        list.render(graphics, mouseX, mouseY, delta);
        done.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return children;
    }

    @Override
    public GuiEventListener getFocused() {
        return focused;
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        if (this.focused != null)
            Focus.set(this.focused, false);
        this.focused = focused;
        if (focused != null)
            Focus.set(focused, true);
    }

    @Override
    public boolean isDragging() {
        return dragging;
    }

    @Override
    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return ContainerEventHandler.super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return ContainerEventHandler.super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return ContainerEventHandler.super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        return ContainerEventHandler.super.mouseScrolled(mouseX, mouseY, verticalAmount);
    }

    @Override
    public void visitWidgets(Consumer<AbstractWidget> consumer) {
        consumer.accept(filter);
        consumer.accept(done);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    private final class EntityList extends VoxelMapSelectionList<EntityEntry> {
        private final List<EntityEntry> allEntries = new ArrayList<>();

        private EntityList(int x, int y, int width, int height) {
            super(VoxelConstants.getMinecraft(), width, height, y, 28);
            centerListVertically = false;
            updateSizeAndPosition(width, height, x, y);
            loadEntries();
            filter("");
        }

        private void loadEntries() {
            RadarSettingsManager radar = VoxelConstants.getVoxelMapInstance().getRadarOptions();
            if (VoxelConstants.getMinecraft().level == null)
                return;

            Registry.ENTITY_TYPE.entrySet().forEach(registryEntry -> {
                EntityType<?> type = registryEntry.getValue();
                VoxelMapMobCategory category = VoxelMapMobCategory.forEntityType(type);
                try {
                    boolean living = type.create(VoxelConstants.getMinecraft().level) instanceof LivingEntity;
                    if (EntityTypeSelection.includes(category, living, radar.showHostiles, radar.showNeutrals)) {
                        allEntries.add(new EntityEntry(type, registryEntry.getKey().location(), category));
                    }
                } catch (Exception e) {
                    VoxelConstants.getLogger().log(Level.WARN, "EntityTypeDialog$EntityList: Could not create entity of type " + registryEntry.getKey().location());
                }
            });
            allEntries.sort(Comparator.comparing(EntityEntry::category).thenComparing(entry -> entry.name.getString(), String.CASE_INSENSITIVE_ORDER));
        }

        private void filter(String query) {
            clearEntries();
            setScrollAmount(0.0);
            for (EntityEntry entry : allEntries) {
                if (EntityTypeSelection.matches(entry.name.getString(), entry.id.toString(), query))
                    addEntry(entry);
            }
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
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            super.renderWidget(graphics, mouseX, mouseY, delta);
            if (getItemCount() == 0) {
                graphics.drawCenteredString(screen.getFont(), new TranslatableComponent("options.voxelmap.entityDialog.empty"),
                        getX() + getWidth() / 2, getY() + 12, 0xFFA0A0A0);
            }
        }
    }

    private final class EntityEntry extends VoxelMapSelectionList.Entry<EntityEntry> {
        private final EntityType<?> type;
        private final ResourceLocation id;
        private final VoxelMapMobCategory category;
        private final Component name;
        private final Button toggle;
        private final GuiIconButton icon;
        private Sprite sprite;
        private boolean requested;

        private EntityEntry(EntityType<?> type, ResourceLocation id, VoxelMapMobCategory category) {
            this.type = type;
            this.id = id;
            this.category = category;
            this.name = type.getDescription();
            this.toggle = Button.builder(new TextComponent(""), ignored -> toggleVisibility()).bounds(0, 0, 92, 20).build();
            this.icon = new GuiIconButton(0, 0, 20, 20, ignored -> {
            });
        }

        private VoxelMapMobCategory category() {
            return category;
        }

        private void toggleVisibility() {
            RadarSettingsManager radar = VoxelConstants.getVoxelMapInstance().getRadarOptions();
            EntityTypeSelection.toggleHidden(radar.hiddenMobs, id);
            radar.markChanged();
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            RadarSettingsManager radar = VoxelConstants.getVoxelMapInstance().getRadarOptions();
            boolean shown = !radar.hiddenMobs.contains(id);
            toggle.setWidth(92);
            toggle.setPosition(getX() + getWidth() - 100, getY() + 4);
            int stateColor = shown ? 0x80FF80 : 0xFF8080;
            toggle.setMessage(new TranslatableComponent(shown ? "options.voxelmap.mob.shown" : "options.voxelmap.mob.hidden").withStyle(style -> style.withColor(stateColor)));
            toggle.setTooltip(Tooltip.create(new TranslatableComponent(shown ? "options.minimap.mobs.disableTooltip" : "options.minimap.mobs.enableTooltip")));

            if (!requested) {
                requested = true;
                Radar fullRadar = VoxelConstants.getVoxelMapInstance().getFullRadar();
                EntityMapImageManager manager = fullRadar == null ? null : fullRadar.getEntityMapImageManager();
                if (manager != null)
                    sprite = manager.requestImageForMobType(type, true);
            }
            if (sprite != null) {
                icon.setPosition(getX() + 8, getY() + 4);
                int iconColor = shown ? 0xFFFFFFFF : 0xFF808080;
                icon.setIcon(sprite, Math.min(20, sprite.getIconWidth() / 3), Math.min(20, sprite.getIconHeight() / 3), iconColor);
                icon.render(graphics, mouseX, mouseY, delta);
            }

            Component categoryLabel = new TranslatableComponent(category == VoxelMapMobCategory.HOSTILE
                    ? "options.voxelmap.entityCategory.hostile"
                    : "options.voxelmap.entityCategory.nonHostile");
            int categoryColor = category == VoxelMapMobCategory.HOSTILE ? 0xFFFF8080 : 0xFF80FF80;
            int categoryWidth = screen.getFont().width(categoryLabel);
            int categoryX = toggle.getX() - categoryWidth - 8;
            int nameWidth = Math.max(20, categoryX - getX() - 42);
            int nameColor = shown ? 0xFF80FF80 : 0xFFFF8080;
            graphics.drawString(screen.getFont(), screen.getFont().plainSubstrByWidth(name.getString(), nameWidth), getX() + 34, getY() + 10, nameColor);
            graphics.drawString(screen.getFont(), categoryLabel, categoryX, getY() + 10, categoryColor);
            toggle.render(graphics, mouseX, mouseY, delta);
        }

        @Override
        public void visitWidgets(Consumer<AbstractWidget> consumer) {
            consumer.accept(toggle);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return toggle.mouseClicked(mouseX, mouseY, button);
        }
    }
}
