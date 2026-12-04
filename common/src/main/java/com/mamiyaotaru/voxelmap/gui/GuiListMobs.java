package com.mamiyaotaru.voxelmap.gui;

import com.mamiyaotaru.voxelmap.Radar;
import com.mamiyaotaru.voxelmap.RadarSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.entityrender.EntityTypes;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiIconButton;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.util.VoxelMapMobCategory;
import java.util.ArrayList;
import java.util.Iterator;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.util.text.ChatType;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.VoxelMapSelectionList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.Level;

class GuiListMobs extends VoxelMapSelectionList<GuiListMobs.MobItem> {
    private final ArrayList<MobItem> mobs;
    private ArrayList<Entry<?>> mobsFiltered;
    private final GuiMobs parentGui;
    private final RadarSettingsManager options;

    static final ITextComponent ENABLED = new TextComponentTranslation("options.minimap.mobs.enabled");
    static final ITextComponent DISABLED = new TextComponentTranslation("options.minimap.mobs.disabled");
    static final ITextComponent TOOLTIP_ENABLE = new TextComponentTranslation("options.minimap.mobs.enableTooltip");
    static final ITextComponent TOOLTIP_DISABLE = new TextComponentTranslation("options.minimap.mobs.disableTooltip");

    GuiListMobs(GuiMobs parentGui) {
        super(VoxelConstants.getMinecraft(), parentGui.getWidth(), parentGui.getHeight() - 110, 40, 18);

        this.parentGui = parentGui;
        options = parentGui.options;

        mobs = new ArrayList<>();
        ForgeRegistries.ENTITIES.getValuesCollection().forEach(entry -> {
            try {
                if (EntityTypes.create(entry.getEntityClass(), VoxelConstants.getMinecraft().world) instanceof EntityLivingBase) {
                    VoxelMapMobCategory category = VoxelMapMobCategory.forEntityType(entry.getEntityClass());
                    if ((category == VoxelMapMobCategory.HOSTILE && options.showHostiles) || (category == VoxelMapMobCategory.NEUTRAL && options.showNeutrals)) {
                        mobs.add(new MobItem(parentGui, entry.getEntityClass(), EntityTypes.getKey(entry.getEntityClass())));
                    }
                }
            } catch (Exception e) {
                VoxelConstants.getLogger().log(Level.WARN, "GuiListMobs: Could not create entity of type " + entry.getRegistryName());
            }
        });

        mobs.sort((mob1, mob2) -> {
            int dcat = mob1.category.compareTo(mob2.category);
            if (dcat != 0) {
                return dcat;
            }
            return String.CASE_INSENSITIVE_ORDER.compare(mob1.nameString, mob2.nameString);
        });

        mobsFiltered = new ArrayList<>(mobs);
        mobsFiltered.forEach(x -> addEntry((MobItem) x));
    }

    @Override
    public void setSelected(MobItem entry) {
        super.setSelected(entry);
        if (getSelected() != null) {
            NarratorChatListener.INSTANCE.say(ChatType.SYSTEM, new TextComponentTranslation("narrator.select", getSelected().name));
        }

        parentGui.setSelectedMob(entry.id);
    }

    protected void updateFilter(String filterString) {
        setScrollAmount(0.0);
        clearEntries();

        mobsFiltered = new ArrayList<>(mobs);
        Iterator<?> iterator = mobsFiltered.iterator();

        while (iterator.hasNext()) {
            MobItem entry = (MobItem) iterator.next();
            if (!entry.nameString.toLowerCase().contains(filterString)) {
                if (entry.id.equals(parentGui.selectedMobId)) {
                    parentGui.setSelectedMob(null);
                }

                iterator.remove();
            }
        }

        mobsFiltered.forEach(x -> addEntry((MobItem) x));
    }

    public class MobItem extends VoxelMapSelectionList.Entry<MobItem> {
        private final GuiMobs parentGui;
        private final Class<? extends Entity> type;
        private final ResourceLocation id;
        private final ITextComponent name;
        private final String nameString;
        private final VoxelMapMobCategory category;
        private final GuiIconButton mobIcon;
        private final GuiIconButton mobToggle;
        private Sprite mobIconSprite;
        private boolean mobIconRequestAttempted;

        protected MobItem(GuiMobs mobsScreen, Class<? extends Entity> type, ResourceLocation id) {
            parentGui = mobsScreen;

            this.type = type;
            this.id = id;
            name = new TextComponentString(EntityTypes.getDescription(type));
            nameString = name.getUnformattedText();
            category = VoxelMapMobCategory.forEntityType(type);

            mobIcon = new GuiIconButton(getX() + 2, getY(), 18, 18, (ignored) -> {});
            mobToggle = new GuiIconButton(getX() + getWidth() - 20, getY(), 18, 18, (ignored) -> parentGui.toggleMobVisibility());
        }

        @Override
        public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            boolean isHostile = category == VoxelMapMobCategory.HOSTILE;
            boolean isNeutral = !isHostile;
            boolean isEnabled = parentGui.options.isMobEnabled(type);

            int red = isHostile ? 255 : 0;
            int green = isNeutral ? 255 : 0;
            int color = 0xFF000000 + (red << 16) + (green << 8);
            graphics.drawCenteredString(parentGui.getFont(), name, parentGui.getWidth() / 2, getY() + 5, color);

            if (mobIconSprite == null && !mobIconRequestAttempted) {
                Radar radar = VoxelConstants.getVoxelMapInstance().getFullRadar();
                if (radar != null) {
                    mobIconRequestAttempted = true;
                    mobIconSprite = radar.getEntityMapImageManager().requestImageForMobType(type, true);
                }
            }

            if (mobIconSprite != null) {
                int iconWidth = Math.min(18, mobIconSprite.getIconWidth() / 3);
                int iconHeight = Math.min(18, mobIconSprite.getIconHeight() / 3);
                mobIcon.setPosition(getX() + 2, getY());
                mobIcon.setIcon(mobIconSprite, iconWidth, iconHeight, 0xFFFFFFFF);
                mobIcon.render(graphics, mouseX, mouseY, tickDelta);
            }

            mobToggle.setPosition(getX() + getWidth() - 20, getY());
            mobToggle.setIcon(isEnabled ? VoxelConstants.getCheckMarkerTexture() : VoxelConstants.getCrossMarkerTexture(), 0xFFFFFFFF);
            mobToggle.render(graphics, mouseX, mouseY, tickDelta);

            if (mobIconSprite != null && mobIcon.isMouseOver(mouseX, mouseY)) {
                parentGui.setTooltip(isEnabled ? GuiListMobs.ENABLED : GuiListMobs.DISABLED);
            } else if (mobToggle.isMouseOver(mouseX, mouseY)) {
                parentGui.setTooltip(isEnabled ? GuiListMobs.TOOLTIP_DISABLE : GuiListMobs.TOOLTIP_ENABLE);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (mouseY < getY() || mouseY > getBottom()) {
                return false;
            }

            setSelected(this);

            mobIcon.mouseClicked(mouseX, mouseY, button);
            mobToggle.mouseClicked(mouseX, mouseY, button);

            return true;
        }
    }
}
