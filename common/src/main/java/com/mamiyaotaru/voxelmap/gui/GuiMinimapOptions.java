package com.mamiyaotaru.voxelmap.gui;

import org.lwjgl.input.Keyboard;
import de.voxelmap.voxelconfig.SettingsCategory;
import net.minecraft.util.math.MathHelper;
import de.voxelmap.voxelconfig.SettingsOption;
import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiScreenMinimap;
import com.mamiyaotaru.voxelmap.gui.settings.EntityTypeDialog;
import com.mamiyaotaru.voxelmap.gui.settings.SettingsListWidget;
import com.mamiyaotaru.voxelmap.gui.settings.VoxelMapSettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import com.mamiyaotaru.voxelmap.gui.overridden.GuiGraphics;
import com.mamiyaotaru.voxelmap.gui.overridden.Button;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;

public class GuiMinimapOptions extends GuiScreenMinimap {
    private static final int HEADER_HEIGHT = 32;
    private static final int FOOTER_HEIGHT = 32;
    private static final int CATEGORY_GAP = 4;

    private final List<SettingsCategory> categories = VoxelMapSettings.create(this::openEntityTypeDialog, this::openServerAliases);
    private final List<Button> categoryButtons = new ArrayList<>();
    private int selectedCategory;
    private int contentX;
    private int contentY;
    private int contentWidth;
    private int contentHeight;
    private int categoryWidth;
    private SettingsListWidget optionList;
    private EntityTypeDialog entityTypeDialog;
    private String entityTypeFilter = "";

    public GuiMinimapOptions(GuiScreen parent) {
        this(parent, "minimap");
    }

    public GuiMinimapOptions(GuiScreen parent, String initialCategory) {
        super();
        this.lastScreen = parent;
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).id().equals(initialCategory)) {
                selectedCategory = i;
                break;
            }
        }
    }

    @Override
    protected void init() {
        boolean reopenEntityDialog = entityTypeDialog != null;
        entityTypeDialog = null;
        clearWidgets();
        categoryButtons.clear();

        int maximumWidth = 760;
        contentWidth = Math.min(width - 16, maximumWidth);
        contentHeight = Math.max(80, height - HEADER_HEIGHT - FOOTER_HEIGHT);
        contentX = (width - contentWidth) / 2;
        contentY = HEADER_HEIGHT;
        categoryWidth = MathHelper.clamp(contentWidth / 5, 92, 132);

        for (int i = 0; i < categories.size(); i++) {
            int index = i;
            Button button = new CategoryButton(
                    contentX,
                    contentY + i * 24,
                    categoryWidth,
                    20,
                    categories.get(i).title(),
                    ignored -> selectCategory(index));
            categoryButtons.add(addRenderableWidget(button));
        }

        addRenderableWidget(Button.builder(new TextComponentTranslation("gui.done"), ignored -> onClose())
                .bounds(width / 2 - 100, height - 27, 200, 20).build());

        rebuildContent();
        if (reopenEntityDialog)
            openEntityTypeDialog();
    }

    private void selectCategory(int index) {
        if (index == selectedCategory)
            return;
        selectedCategory = index;
        rebuildContent();
    }

    public void rebuildContent() {
        if (optionList != null) {
            optionList.commitPendingText();
            removeWidget(optionList);
        }
        int listX = contentX + categoryWidth + CATEGORY_GAP;
        int listWidth = contentWidth - categoryWidth - CATEGORY_GAP;
        optionList = new SettingsListWidget(this, listX, contentY, listWidth, contentHeight, categories.get(selectedCategory));
        addRenderableWidget(optionList);
        updateCategoryButtons();
    }

    public void cycleChoice(SettingsOption<?> option) {
        if (option.choices().isEmpty())
            return;
        int currentIndex = 0;
        for (int i = 0; i < option.choices().size(); i++) {
            if (option.choices().get(i).value().equals(option.value())) {
                currentIndex = i;
                break;
            }
        }
        setChoice(option, (currentIndex + 1) % option.choices().size());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (entityTypeDialog != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                closeEntityTypeDialog();
                return true;
            }
            return entityTypeDialog.keyPressed(keyCode, scanCode, modifiers);
        }
        if (optionList != null && optionList.isEditingKey()) {
            return optionList.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return entityTypeDialog != null ? entityTypeDialog.keyReleased(keyCode, scanCode, modifiers) : super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return entityTypeDialog != null ? entityTypeDialog.charTyped(codePoint, modifiers) : super.charTyped(codePoint, modifiers);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (entityTypeDialog != null)
            entityTypeDialog.mouseMoved(mouseX, mouseY);
        else
            super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (entityTypeDialog != null) {
            entityTypeDialog.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (entityTypeDialog != null) {
            entityTypeDialog.mouseReleased(mouseX, mouseY, button);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (entityTypeDialog != null) {
            entityTypeDialog.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        if (entityTypeDialog != null) {
            entityTypeDialog.mouseScrolled(mouseX, mouseY, verticalAmount);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, verticalAmount);
    }

    private void openServerAliases() {
        if (optionList != null)
            optionList.commitPendingText();
        String currentServer = VoxelConstants.getVoxelMapInstance().getWaypointManager().getServerName();
        minecraft.displayGuiScreen(new GuiServerAliases(this, currentServer));
    }

    private void openEntityTypeDialog() {
        if (entityTypeDialog != null)
            return;
        entityTypeDialog = new EntityTypeDialog(this, this::closeEntityTypeDialog, entityTypeFilter, value -> entityTypeFilter = value);
        addRenderableWidget(entityTypeDialog);
        setFocused(entityTypeDialog);
    }

    private void closeEntityTypeDialog() {
        if (entityTypeDialog == null)
            return;
        removeWidget(entityTypeDialog);
        entityTypeDialog = null;
        entityTypeFilter = "";
        setFocused(optionList);
    }

    private static <T> void setChoice(SettingsOption<T> option, int action) {
        option.set(option.choices().get(action).value());
    }

    private void updateCategoryButtons() {
        for (int i = 0; i < categoryButtons.size(); i++) {
            Button button = categoryButtons.get(i);
            boolean selected = i == selectedCategory;
            button.active = !selected;
            button.setMessage(selected
                    ? new TextComponentString("◆ ").setStyle(new Style().setColor(TextFormatting.AQUA)).appendSibling(categories.get(i).title())
                    : categories.get(i).title());
        }
    }

    @Override
    public void onClose() {
        if (entityTypeDialog != null) {
            closeEntityTypeDialog();
            return;
        }
        if (optionList != null)
            optionList.commitPendingText();
        super.onClose();
    }

    @Override
    public void removed() {
        if (optionList != null)
            optionList.commitPendingText();
        MapSettingsManager.instance.saveAll();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        if (entityTypeDialog == null)
            graphics.drawCenteredString(getFont(), new TextComponentTranslation("options.minimap.title"), width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void renderMenuBackground(GuiGraphics graphics) {
        super.renderMenuBackground(graphics);
        graphics.fill(contentX - 4, contentY - 4, contentX + contentWidth + 4, contentY + contentHeight + 4, 0x66000000);
        graphics.fill(contentX + categoryWidth + 1, contentY, contentX + categoryWidth + 2, contentY + contentHeight, 0x88707070);
    }

    private static class CategoryButton extends Button {
        private CategoryButton(int x, int y, int width, int height, ITextComponent message, Button.OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }
    }

}
