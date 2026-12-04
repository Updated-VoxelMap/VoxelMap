package com.mamiyaotaru.voxelmap.tutorial;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class OpenMapTutorialStep {
    private static final int DISPLAY_DELAY_TICKS = 5 * 20;
    private static final int WIDTH = 160;
    private static final int HEIGHT = 32;
    private static final long SLIDE_MILLISECONDS = 600L;
    private static OpenMapTutorialStep active;

    private int ticks;
    private long shownAt = -1L;

    private OpenMapTutorialStep() {
        ModTutorialSignals.reset();
    }

    public static void tick(Minecraft minecraft, boolean pending) {
        if (!pending) {
            active = null;
            return;
        }
        if (minecraft.thePlayer == null || minecraft.theWorld == null) {
            return;
        }
        if (active == null) {
            active = new OpenMapTutorialStep();
        }
        active.update();
    }

    private void update() {
        ticks++;
        if (ticks == DISPLAY_DELAY_TICKS) {
            shownAt = Minecraft.getSystemTime();
        }

        if (ModTutorialSignals.consumeMenuOpened()) {
            VoxelConstants.getVoxelMapInstance().getMapOptions().completeWelcomeTutorial();
            active = null;
        }
    }

    public static void render(Minecraft minecraft) {
        OpenMapTutorialStep step = active;
        if (step == null || step.shownAt < 0L || minecraft.theWorld == null || minecraft.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
        minecraft.entityRenderer.setupOverlayRendering();
        float slide = Math.min(1.0F, (Minecraft.getSystemTime() - step.shownAt) / (float) SLIDE_MILLISECONDS);
        int x = resolution.getScaledWidth() - (int) (WIDTH * slide);
        int y = 0;
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        Gui.drawRect(x, y, x + WIDTH, y + HEIGHT, 0xFF3F3F3F);
        Gui.drawRect(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xFFF0F0F0);
        FontRenderer font = minecraft.fontRenderer;
        MapSettingsManager options = VoxelConstants.getVoxelMapInstance().getMapOptions();
        IChatComponent keyName = new ChatComponentText(GameSettings.getKeyDisplayString(options.keyBindMenu.getKeyCode())).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW));
        String title = new ChatComponentTranslation("tutorial.voxelmap.open_menu.title").getFormattedText();
        String description = new ChatComponentTranslation("tutorial.voxelmap.open_menu.description", keyName).getFormattedText();
        font.drawString(title, x + 8, y + 7, 0xFF500050);
        List<String> lines = font.listFormattedStringToWidth(description, WIDTH - 16);
        if (!lines.isEmpty()) {
            font.drawString(lines.get(0), x + 8, y + 18, 0xFF000000);
        }
        GlStateManager.enableDepth();
    }
}
