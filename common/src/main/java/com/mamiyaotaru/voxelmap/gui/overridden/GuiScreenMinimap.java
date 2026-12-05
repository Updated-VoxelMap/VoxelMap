package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.MapSettingsManager;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import com.mamiyaotaru.voxelmap.legacy.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatComponentText;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class GuiScreenMinimap extends GuiScreen implements ContainerEventHandler {
    public static final int MOD_SHIFT = 1;
    public static final int MOD_CONTROL = 2;
    public static final int MOD_ALT = 4;
    private static final ResourceLocation BLUR = new ResourceLocation("voxelmap", "shaders/post/menu_blur.json");
    private static ShaderGroup blur;
    private static boolean blurFailed;
    private static int blurWidth;
    private static int blurHeight;
    private final List<Widget> renderables = new ArrayList<>();
    protected final IChatComponent title;
    protected final List<GuiEventListener> children = new ArrayList<>();
    protected final List<AbstractWidget> buttons = new ArrayList<>();
    protected Minecraft minecraft;
    protected FontRenderer font;
    private GuiEventListener focused;
    private boolean isDragging;
    private int activeButton = -1;
    private double lastMouseX;
    private double lastMouseY;

    protected GuiScreenMinimap() { this (new ChatComponentText("")); }

    protected GuiScreenMinimap(IChatComponent title) {
        this.title = title;
    }

    public IChatComponent getTitle() {
        return this.title;
    }

    public void removed() { MapSettingsManager.instance.saveAll(); }

    public void added() {
    }

    public void init(Minecraft minecraft, int width, int height) {
        renderables.clear();
        this.minecraft = minecraft;
        this.font = minecraft.fontRenderer;
        this.width = width;
        this.height = height;
        this.buttons.clear();
        this.children.clear();
        this.setFocused(null);
        this.init();
    }

    protected void init() {
    }

    public void resize(Minecraft minecraft, int width, int height) {
        this.init(minecraft, width, height);
    }

    public void tick() {
    }

    public boolean isPauseScreen() {
        return true;
    }

    public boolean shouldCloseOnEsc() {
        return true;
    }

    private boolean legacyInitialized;

    @Override
    public void setWorldAndResolution(Minecraft mc, int width, int height) {
        if (this.legacyInitialized && this.mc == mc && mc.currentScreen == this && (width != this.width || height != this.height)) {
            resize(mc, width, height);
            return;
        }
        this.legacyInitialized = true;
        this.mc = mc;
        this.fontRendererObj = mc.fontRenderer;
        added();
        Keyboard.enableRepeatEvents(true);
        init(mc, width, height);
    }

    public static boolean isAltKeyDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
    }

    private static boolean isKeyCombo(int keyCode, int key) {
        return keyCode == key && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlA(int keyCode) {
        return isKeyCombo(keyCode, Keyboard.KEY_A);
    }

    public static boolean isKeyComboCtrlC(int keyCode) {
        return isKeyCombo(keyCode, Keyboard.KEY_C);
    }

    public static boolean isKeyComboCtrlV(int keyCode) {
        return isKeyCombo(keyCode, Keyboard.KEY_V);
    }

    public static boolean isKeyComboCtrlX(int keyCode) {
        return isKeyCombo(keyCode, Keyboard.KEY_X);
    }

    @Override
    public final void initGui() {
    }

    @Override
    public void updateScreen() {
        tick();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        removed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return isPauseScreen();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        handleInput();
        if (this.mc.currentScreen != this) {
            if (this.mc.currentScreen != null) {
                this.mc.currentScreen.drawScreen(mouseX, mouseY, partialTicks);
            }
            return;
        }
        render(new PoseStack(), mouseX, mouseY, partialTicks);
    }

    public static int modifiers() {
        int modifiers = 0;
        if (isShiftKeyDown()) {
            modifiers |= MOD_SHIFT;
        }
        if (isCtrlKeyDown()) {
            modifiers |= MOD_CONTROL;
        }
        if (isAltKeyDown()) {
            modifiers |= MOD_ALT;
        }
        return modifiers;
    }

    public static boolean hasShiftDown() {
        return isShiftKeyDown();
    }

    public static boolean hasControlDown() {
        return isCtrlKeyDown();
    }

    public static boolean hasAltDown() {
        return isAltKeyDown();
    }

    @Override
    public void handleKeyboardInput() {
        int key = Keyboard.getEventKey();
        char typed = Keyboard.getEventCharacter();
        int modifiers = modifiers();
        if (Keyboard.getEventKeyState()) {
            if (key != Keyboard.KEY_NONE) {
                keyPressed(key, 0, modifiers);
            }
            if (this.mc.currentScreen == this && ChatAllowedCharacters.isAllowedCharacter(typed)) {
                charTyped(typed, modifiers);
            }
        } else if (key != Keyboard.KEY_NONE) {
            keyReleased(key, 0, modifiers);
        } else if (typed >= ' ' && ChatAllowedCharacters.isAllowedCharacter(typed)) {
            charTyped(typed, modifiers);
        }
        this.mc.func_152348_aa();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
    }

    @Override
    public void handleMouseInput() {
        double mouseX = Mouse.getEventX() * (double) this.width / this.mc.displayWidth;
        double mouseY = this.height - Mouse.getEventY() * (double) this.height / this.mc.displayHeight - 1.0;
        int button = Mouse.getEventButton();
        if (button != -1) {
            if (Mouse.getEventButtonState()) {
                this.activeButton = button;
                mouseClicked(mouseX, mouseY, button);
            } else {
                if (this.activeButton == button) {
                    this.activeButton = -1;
                }
                mouseReleased(mouseX, mouseY, button);
            }
        } else if (mouseX != this.lastMouseX || mouseY != this.lastMouseY) {
            mouseMoved(mouseX, mouseY);
            if (this.activeButton != -1) {
                mouseDragged(mouseX, mouseY, this.activeButton, mouseX - this.lastMouseX, mouseY - this.lastMouseY);
            }
        }
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            mouseScrolled(mouseX, mouseY, Math.signum(wheel));
        }
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.children;
    }

    @Override
    public final boolean isDragging() {
        return this.isDragging;
    }

    @Override
    public final void setDragging(boolean dragging) {
        this.isDragging = dragging;
    }

    @Override
    public GuiEventListener getFocused() {
        return this.focused;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == Keyboard.KEY_ESCAPE && this.shouldCloseOnEsc()) {
            this.onClose();
            return true;
        } else if (keyCode == Keyboard.KEY_TAB) {
            boolean forward = !hasShiftDown();
            if (!this.changeFocus(forward)) {
                this.changeFocus(forward);
            }
            return false;
        }
        return ContainerEventHandler.super.keyPressed(keyCode, scanCode, modifiers);
    }

    protected <T extends AbstractWidget> T addButton(T widget) {
        this.buttons.add(widget);
        return this.addWidget(widget);
    }

    protected <T extends GuiEventListener> T addWidget(T listener) {
        this.children.add(listener);
        return listener;
    }

    protected <T extends GuiEventListener & Widget> T addRenderableWidget(T widget) {
        renderables.add(widget);
        children.add(widget);
        return widget;
    }

    protected <T extends Widget> T addRenderableOnly(T widget) {
        renderables.add(widget);
        return widget;
    }

    protected void clearWidgets() {
        renderables.clear();
        buttons.clear();
        children.clear();
    }

    protected void removeWidget(GuiEventListener listener) {
        renderables.remove(listener);
        buttons.remove(listener);
        children.remove(listener);
    }

    public final void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        GuiGraphics graphics = new GuiGraphics(pose);
        CursorTypes.beginFrame();
        Tooltip.clearPending();
        renderScreenBackground(graphics, mouseX, mouseY, delta);
        render(graphics, mouseX, mouseY, delta);
        Tooltip.renderPending(graphics, mouseX, mouseY);
        CursorTypes.endFrame();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        for (Widget renderable : renderables) {
            renderable.render(graphics.pose(), mouseX, mouseY, delta);
        }
        for (AbstractWidget button : this.buttons) {
            button.render(graphics.pose(), mouseX, mouseY, delta);
        }
    }

    public void renderBackground(PoseStack pose) {
    }

    public void renderBackground(GuiGraphics graphics) {
    }

    public void renderScreenBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft.theWorld == null) {
            graphics.fillGradient(0, 0, this.width, this.height, 0xFF1C2129, 0xFF0B0D11);
        }
        renderBlurredBackground(delta);
        renderMenuBackground(graphics);
    }

    protected void renderBlurredBackground(float partialTick) {
        blur(this.minecraft, partialTick);
    }

    static void blur(Minecraft minecraft, float partialTick) {
        Framebuffer target = minecraft.getFramebuffer();
        if (blurFailed) {
            return;
        }
        if (!OpenGlHelper.isFramebufferEnabled() || !OpenGlHelper.shadersSupported) {
            blurFailed = true;
            return;
        }
        try {
            if (blur == null) {
                blur = new ShaderGroup(minecraft.getTextureManager(), minecraft.getResourceManager(), target, BLUR);
            }
            if (blurWidth != target.framebufferWidth || blurHeight != target.framebufferHeight) {
                blur.createBindFramebuffers(target.framebufferWidth, target.framebufferHeight);
                blurWidth = target.framebufferWidth;
                blurHeight = target.framebufferHeight;
            }
        } catch (Exception e) {
            blurFailed = true;
            target.bindFramebuffer(true);
            VoxelConstants.getLogger().warn("Menu blur unavailable", e);
            return;
        }
        GlStateManager.matrixMode(GL11.GL_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        blur.loadShaderGroup(partialTick);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        target.bindFramebuffer(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
    }

    public void renderMenuBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0x40000000);
    }

    protected void renderTransparentBackground(GuiGraphics graphics) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
    }

    public void renderTooltip(GuiGraphics graphics, IChatComponent text, int x, int y) {
        if (!(text != null && text.getUnformattedText() != null && !text.getUnformattedText().isEmpty())) {
            return;
        }

        Tooltip.queue(Tooltip.create(text));
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        GuiEventListener previous = getFocused();
        if (previous != listener && previous instanceof EditBox) {
            Focus.set(previous, false);
        }
        if (listener instanceof EditBox) {
            Focus.set(listener, true);
        }
        this.focused = listener;
    }

    public FontRenderer getFont() { return this.font; }

    public int getWidth() { return width; }

    public int getHeight() { return height; }

    protected GuiScreen lastScreen;

    public void onClose() {
        this.minecraft.displayGuiScreen(this.lastScreen);
    }
}
