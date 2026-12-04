package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraftforge.client.ClientCommandHandler;

final class ForgeClientCommand extends CommandBase {
    private static final String[] NAMES = {"voxelmapAddWaypoint", "voxelmapHighlightWaypoint", "newWaypoint", "ztp"};

    private final String name;

    private ForgeClientCommand(String name) {
        this.name = name;
    }

    static void registerAll() {
        for (String name : NAMES) {
            ClientCommandHandler.instance.registerCommand(new ForgeClientCommand(name));
        }
    }

    @Override
    public String getCommandName() {
        return name;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/" + name;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String message = args.length == 0 ? name : name + " " + String.join(" ", args);
        List<String> sent = Minecraft.getMinecraft().ingameGUI.getChatGUI().getSentMessages();
        if (!sent.isEmpty() && sent.get(sent.size() - 1).trim().equals(message)) {
            Minecraft.getMinecraft().thePlayer.sendChatMessage(message);
            return;
        }
        VoxelConstants.getLogger().info("Command: " + message);
        VoxelConstants.onSendChatMessage(message);
    }
}
