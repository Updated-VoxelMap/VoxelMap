package com.mamiyaotaru.voxelmap.gui.overridden;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.legacy.PoseStack;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;

public class ConfirmScreen extends GuiYesNo {
    public ConfirmScreen(BooleanConsumer callback, IChatComponent title, IChatComponent message) {
        this(callback, title, message, null, null);
    }

    public ConfirmScreen(BooleanConsumer callback, IChatComponent title, IChatComponent message, IChatComponent yes, IChatComponent no) {
        super((result, id) -> callback.accept(result), title.getFormattedText(), message.getFormattedText(), yes == null ? I18n.format("gui.yes") : yes.getFormattedText(), no == null ? I18n.format("gui.no") : no.getFormattedText(), 0);
    }

    @Override
    public void drawDefaultBackground() {
        GuiGraphics graphics = new GuiGraphics(new PoseStack());
        if (this.mc.theWorld == null) {
            graphics.fillGradient(0, 0, this.width, this.height, 0xFF1C2129, 0xFF0B0D11);
        }
        GuiScreenMinimap.blur(this.mc, Legacy.partialTicks());
        graphics.fill(0, 0, this.width, this.height, 0x40000000);
    }
}
