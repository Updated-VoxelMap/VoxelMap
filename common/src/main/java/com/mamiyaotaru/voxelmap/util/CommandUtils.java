package com.mamiyaotaru.voxelmap.util;

import com.google.common.collect.ImmutableMap;
import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.gui.GuiAddWaypoint;
import com.mamiyaotaru.voxelmap.gui.GuiSelectPlayer;
import com.mamiyaotaru.voxelmap.util.DimensionScale;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;

public final class CommandUtils {
    private static final int NEW_WAYPOINT_COMMAND_LENGTH = "newWaypoint ".length();
    private static final int TELEPORT_COMMAND_LENGTH = "ztp ".length();
    private static final String ADD_WAYPOINT_COMMAND = "voxelmapAddWaypoint ";
    private static final String HIGHLIGHT_WAYPOINT_COMMAND = "voxelmapHighlightWaypoint ";
    private static final String XAERO_WAYPOINT_PREFIX = "xaero-waypoint:";
    private static final String SHARED_BY_KEY = "sharedBy";
    private static final String SHARED_WITH_KEY = "sharedWith";
    private static final String SHARED_WITH_EVERYONE = "*";
    private static final int MAX_SHARED_LENGTH = 256 - "msg ".length() - 16 - 1;
    private static final Random generator = new Random();
    public static final Pattern pattern = Pattern.compile("\\[(\\w+\\s*:\\s*[-#]?[^\\[\\]]+)(,\\s*\\w+\\s*:\\s*[-#]?[^\\[\\]]+)+\\]", Pattern.CASE_INSENSITIVE);
    public static final Pattern xaeroPattern = Pattern.compile(XAERO_WAYPOINT_PREFIX + "(.*?):([^:]*):(-?\\d+):(-?\\d+):(-?\\d+):(\\d+):(true|false):(\\d+)((?::[^:\\s]*)*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CHAT_NAME_PATTERN = Pattern.compile("<([^<>\\s]{1,32})>");

    private static final Map<ResourceLocation, String> VANILLA_DIMENSION_NAME_KEYS = ImmutableMap.of(
            DimensionManager.OVERWORLD, "flat_world_preset.minecraft.overworld",
            DimensionManager.NETHER, "advancements.nether.root.title",
            DimensionManager.END, "advancements.end.root.title");

    private static final EnumChatFormatting SHARE_TEXT_COLOR = EnumChatFormatting.GRAY;
    private static final EnumChatFormatting SHARE_NAME_COLOR = EnumChatFormatting.AQUA;
    private static final EnumChatFormatting SHARE_ADD_COLOR = EnumChatFormatting.GREEN;
    private static final EnumChatFormatting SHARE_HIGHLIGHT_COLOR = EnumChatFormatting.RED;

    private CommandUtils() {
    }

    private enum ShareDirection {
        RECEIVED(""), RECEIVED_PRIVATELY("WithYou"), SENT("ByYou"), SENT_PRIVATELY("ByYouWith"), UNKNOWN("Unknown");

        private final String keySuffix;

        ShareDirection(String keySuffix) {
            this.keySuffix = keySuffix;
        }

        private boolean sentByUs() {
            return this == SENT || this == SENT_PRIVATELY;
        }
    }

    @Desugar
    private record ChatSource(String name, ShareDirection direction, String comment) {
    }

    @Desugar
    private record SharedWaypoint(int start, Waypoint waypoint, String data, ChatSource source) {
    }

    public static String appendShareInfo(String locInfo, String recipient) {
        if (!locInfo.endsWith("]")) {
            return locInfo;
        }

        String sender = VoxelConstants.getPlayer().getGameProfile().getName();
        String shared = locInfo.substring(0, locInfo.length() - 1) + ", " + SHARED_BY_KEY + ":" + sender + ", " + SHARED_WITH_KEY + ":" + recipient + "]";

        return shared.length() > MAX_SHARED_LENGTH ? locInfo : shared;
    }

    public static String appendShareInfoForEveryone(String locInfo) {
        return appendShareInfo(locInfo, SHARED_WITH_EVERYONE);
    }

    public static IChatComponent checkForWaypoints(IChatComponent chat) {
        String plainMessage = chat.getUnformattedText();
        List<SharedWaypoint> sharedWaypoints = findSharedWaypoints(plainMessage);

        if (sharedWaypoints.isEmpty()) {
            return chat;
        }

        ChatSource chatSource = findChatSource(chat, sharedWaypoints.get(0).start());
        IChatComponent finalMessage = new ChatComponentText("");

        for (int i = 0; i < sharedWaypoints.size(); i++) {
            if (i > 0) {
                finalMessage.appendText("\n");
            }

            SharedWaypoint sharedWaypoint = sharedWaypoints.get(i);
            ChatSource source = sharedWaypoint.source() != null ? sharedWaypoint.source() : chatSource;
            finalMessage.appendSibling(buildShareMessage(source, sharedWaypoint.waypoint(), sharedWaypoint.data()));
        }

        if (chatSource != null && !chatSource.comment().isEmpty()) {
            finalMessage.appendText("\n").appendSibling(new ChatComponentText(chatSource.comment()).setChatStyle(new ChatStyle().setColor(SHARE_TEXT_COLOR)));
        }

        return finalMessage;
    }

    private static List<SharedWaypoint> findSharedWaypoints(String message) {
        List<SharedWaypoint> sharedWaypoints = new ArrayList<>();

        Matcher matcher = pattern.matcher(message);
        while (matcher.find()) {
            String waypointPart = matcher.group();
            String dataPart = waypointPart.substring(1, waypointPart.length() - 1);
            Waypoint waypoint = createWaypointFromChat(dataPart);

            if (waypoint != null) {
                sharedWaypoints.add(new SharedWaypoint(matcher.start(), waypoint, dataPart, readShareInfo(dataPart)));
            }
        }

        Matcher xaeroMatcher = xaeroPattern.matcher(message);
        while (xaeroMatcher.find()) {
            Waypoint waypoint = createWaypointFromXaero(xaeroMatcher);

            if (waypoint != null) {
                sharedWaypoints.add(new SharedWaypoint(xaeroMatcher.start(), waypoint, xaeroMatcher.group(), null));
            }
        }

        sharedWaypoints.sort(Comparator.comparingInt(SharedWaypoint::start));
        return sharedWaypoints;
    }

    private static IChatComponent buildShareMessage(ChatSource source, Waypoint waypoint, String dataPart) {
        ShareDirection direction = source == null ? ShareDirection.UNKNOWN : source.direction();
        boolean named = !waypoint.name.isEmpty();
        String key = "minimap.waypointShare.chat.shared" + (named ? "" : "Coordinate") + direction.keySuffix;

        List<IChatComponent> arguments = new ArrayList<>();
        if (direction != ShareDirection.UNKNOWN) {
            arguments.add(direction.sentByUs()
                    ? new ChatComponentTranslation("minimap.waypointShare.chat.you").setChatStyle(new ChatStyle().setColor(SHARE_NAME_COLOR))
                    : new ChatComponentText(source.name()).setChatStyle(new ChatStyle().setColor(SHARE_NAME_COLOR)));
        }

        if (named) {
            arguments.add(new ChatComponentText(waypoint.name).setChatStyle(new ChatStyle().setColor(SHARE_NAME_COLOR)));
        }

        arguments.add(getSharedDimensionName(waypoint));

        if (direction == ShareDirection.SENT_PRIVATELY) {
            arguments.add(new ChatComponentText(source.name()).setChatStyle(new ChatStyle().setColor(SHARE_NAME_COLOR)));
        }

        return new ChatComponentTranslation(key, arguments.toArray())
                .setChatStyle(new ChatStyle().setColor(SHARE_TEXT_COLOR))
                .appendText(" ")
                .appendSibling(buildShareButton("minimap.waypointShare.chat.add", "minimap.waypointShare.chat.addTooltip", ADD_WAYPOINT_COMMAND + dataPart, SHARE_ADD_COLOR, waypoint))
                .appendText(" ")
                .appendSibling(buildShareButton("minimap.waypointShare.chat.highlight", "minimap.waypointShare.chat.highlightTooltip", HIGHLIGHT_WAYPOINT_COMMAND + dataPart, SHARE_HIGHLIGHT_COLOR, waypoint));
    }

    private static IChatComponent buildShareButton(String labelKey, String tooltipKey, String command, EnumChatFormatting color, Waypoint waypoint) {
        IChatComponent tooltip = new ChatComponentTranslation(tooltipKey).appendText("\n").appendSibling(new ChatComponentText(getSharedCoordinates(waypoint)).setChatStyle(new ChatStyle().setColor(SHARE_TEXT_COLOR)));

        return new ChatComponentText("")
                .appendText("[")
                .appendSibling(new ChatComponentTranslation(labelKey))
                .appendText("]")
                .setChatStyle(new ChatStyle()
                        .setColor(color)
                        .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + command))
                        .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip)));
    }

    private static IChatComponent getSharedDimensionName(Waypoint waypoint) {
        IChatComponent dimensionNames = new ChatComponentText("");
        boolean firstDimension = true;

        for (DimensionContainer dimension : waypoint.dimensions) {
            if (!firstDimension) {
                dimensionNames.appendText(", ");
            }

            dimensionNames.appendSibling(getDimensionName(dimension));
            firstDimension = false;
        }

        return dimensionNames;
    }

    private static IChatComponent getDimensionName(DimensionContainer dimension) {
        ResourceLocation identifier = dimension.Identifier;
        if (identifier == null) {
            return new ChatComponentText(dimension.getDisplayName());
        }

        String key = VANILLA_DIMENSION_NAME_KEYS.get(identifier);
        if (key == null) {
            key = "dimension." + identifier.getResourceDomain() + "." + identifier.getResourcePath();
        }

        return !I18n.format(key).equals(key) ? new ChatComponentTranslation(key) : new ChatComponentText(dimension.getDisplayName());
    }

    private static String getSharedCoordinates(Waypoint waypoint) {
        double dimensionScale = !waypoint.dimensions.isEmpty() && waypoint.dimensions.first().type != null ? DimensionScale.of(waypoint.dimensions.first().type) : 1.0;
        return (int) (waypoint.x / dimensionScale) + ", " + waypoint.y + ", " + (int) (waypoint.z / dimensionScale);
    }

    private static ChatSource readShareInfo(String details) {
        String sharedBy = null;
        String sharedWith = null;

        for (String pair : details.split(",")) {
            int splitIndex = pair.indexOf(':');
            if (splitIndex == -1) {
                continue;
            }

            String key = pair.substring(0, splitIndex).trim();
            String value = pair.substring(splitIndex + 1).trim();

            if (key.equalsIgnoreCase(SHARED_BY_KEY)) {
                sharedBy = value;
            } else if (key.equalsIgnoreCase(SHARED_WITH_KEY)) {
                sharedWith = value;
            }
        }

        if (sharedBy == null || sharedBy.isEmpty()) {
            return null;
        }

        boolean everyone = sharedWith == null || sharedWith.isEmpty() || sharedWith.equals(SHARED_WITH_EVERYONE);

        if (isLocalPlayer(sharedBy)) {
            return everyone
                    ? new ChatSource(sharedBy, ShareDirection.SENT, "")
                    : new ChatSource(sharedWith, ShareDirection.SENT_PRIVATELY, "");
        }

        return new ChatSource(sharedBy, !everyone && isLocalPlayer(sharedWith) ? ShareDirection.RECEIVED_PRIVATELY : ShareDirection.RECEIVED, "");
    }

    private static ChatSource findChatSource(IChatComponent chat, int firstWaypointStart) {
        ChatSource source = findChatSourceFromContents(chat);
        if (source != null) {
            return source;
        }

        String prefix = chat.getUnformattedText().substring(0, firstWaypointStart);
        String sender = findOnlinePlayerName(prefix);
        if (sender == null) {
            Matcher nameMatcher = CHAT_NAME_PATTERN.matcher(prefix);
            sender = nameMatcher.find() ? nameMatcher.group(1) : null;
        }

        return sender == null ? null : new ChatSource(sender, isLocalPlayer(sender) ? ShareDirection.SENT : ShareDirection.RECEIVED, "");
    }

    private static ChatSource findChatSourceFromContents(IChatComponent component) {
        if (component instanceof ChatComponentTranslation contents) {
            String key = contents.getKey();
            Object[] arguments = contents.getFormatArgs();

            if (arguments.length >= 2) {
                String comment = stripWaypointData(argumentAsString(arguments[arguments.length - 1]));

                if (key.equals("commands.message.display.outgoing")) {
                    return chatSource(argumentAsString(arguments[0]), ShareDirection.SENT_PRIVATELY, comment);
                }

                if (key.equals("commands.message.display.incoming")) {
                    return chatSource(argumentAsString(arguments[0]), ShareDirection.RECEIVED_PRIVATELY, comment);
                }

                if (key.startsWith("chat.type.")) {
                    String sender = argumentAsString(arguments[arguments.length - 2]);
                    return chatSource(sender, isLocalPlayer(sender) ? ShareDirection.SENT : ShareDirection.RECEIVED, comment);
                }
            }
        }

        for (IChatComponent sibling : component.getSiblings()) {
            ChatSource source = findChatSourceFromContents(sibling);
            if (source != null) {
                return source;
            }
        }

        return null;
    }

    private static ChatSource chatSource(String name, ShareDirection direction, String comment) {
        return name == null || name.isEmpty() ? null : new ChatSource(name, direction, comment);
    }

    private static String argumentAsString(Object argument) {
        if (argument instanceof IChatComponent component) {
            return component.getUnformattedText();
        }

        return argument instanceof String text ? text : "";
    }

    private static boolean isLocalPlayer(String name) {
        EntityPlayerSP player = VoxelConstants.getPlayer();
        if (player == null || name.isEmpty()) {
            return false;
        }

        String profileName = player.getGameProfile().getName();
        if (name.equals(profileName) || name.equals(player.getName()) || name.equals(player.getDisplayName().getUnformattedText())) {
            return true;
        }

        return !profileName.isEmpty() && Pattern.compile("\\b" + Pattern.quote(profileName) + "\\b").matcher(name).find();
    }

    private static String findOnlinePlayerName(String text) {
        NetHandlerPlayClient connection = VoxelConstants.getMinecraft().getNetHandler();
        if (connection == null) {
            return null;
        }

        String longestMatch = null;
        for (NetworkPlayerInfo playerInfo : connection.getPlayerInfoMap()) {
            String name = playerInfo.getGameProfile().getName();
            if (!name.isEmpty() && text.contains(name) && (longestMatch == null || name.length() > longestMatch.length())) {
                longestMatch = name;
            }
        }

        return longestMatch;
    }

    private static String stripWaypointData(String text) {
        String stripped = pattern.matcher(text).replaceAll("");
        stripped = xaeroPattern.matcher(stripped).replaceAll("");
        return stripped.replaceAll("\\s+", " ").trim();
    }

    private static Waypoint createWaypointFromXaero(String details) {
        Matcher matcher = xaeroPattern.matcher(details);
        return matcher.find() ? createWaypointFromXaero(matcher) : null;
    }

    private static Waypoint createWaypointFromXaero(Matcher matcher) {
        try {
            String name = matcher.group(1).trim();
            int x = Integer.parseInt(matcher.group(3));
            int y = Integer.parseInt(matcher.group(4));
            int z = Integer.parseInt(matcher.group(5));
            boolean enabled = !Boolean.parseBoolean(matcher.group(7));
            float[] color = getXaeroColor(Integer.parseInt(matcher.group(6)));

            TreeSet<DimensionContainer> dimensions = new TreeSet<>();
            DimensionContainer dimension = getXaeroDimension(getXaeroWorldField(matcher.group(9)));
            dimensions.add(dimension != null ? dimension : VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().worldObj));

            double dimensionScale = dimensions.first().type != null ? DimensionScale.of(dimensions.first().type) : 1.0;
            String world = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);

            return new Waypoint(name, (int) (x * dimensionScale), (int) (z * dimensionScale), y, enabled, color[0], color[1], color[2], "", world, dimensions);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static float[] getXaeroColor(int colorIndex) {
        if (colorIndex < 0 || colorIndex >= 16) {
            return new float[]{generator.nextFloat(), generator.nextFloat(), generator.nextFloat()};
        }

        int bright = (colorIndex >> 3 & 1) * 85;
        int rgb = ((colorIndex >> 2 & 1) * 170 + bright + (colorIndex == 6 ? 85 : 0)) << 16 | ((colorIndex >> 1 & 1) * 170 + bright) << 8 | ((colorIndex & 1) * 170 + bright);
        return new float[]{(rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F};
    }

    private static DimensionContainer getXaeroDimension(String world) {
        String descriptor = normalizeXaeroWorld(world);
        if (descriptor.isEmpty()) {
            return null;
        }

        DimensionManager dimensionManager = VoxelConstants.getVoxelMapInstance().getDimensionManager();
        ResourceLocation identifier = descriptor.matches("[a-z0-9_.-]+(:[a-z0-9_./-]+)?") ? new ResourceLocation(descriptor) : null;
        if (identifier != null) {
            DimensionContainer dimension = dimensionManager.getDimensionContainerByIdentifier(identifier);
            if (dimension != null) {
                return dimension;
            }
        }

        for (DimensionContainer dimension : dimensionManager.getDimensions()) {
            if (dimension.Identifier != null && (descriptor.equals(dimension.Identifier.getResourcePath()) || descriptor.endsWith("_" + dimension.Identifier.getResourcePath()))) {
                return dimension;
            }
        }

        if (descriptor.contains("nether") || descriptor.equals("_1")) {
            return dimensionManager.getDimensionContainerByIdentifier(DimensionManager.NETHER);
        }

        if (descriptor.contains("end") || descriptor.equals("1")) {
            return dimensionManager.getDimensionContainerByIdentifier(DimensionManager.END);
        }

        if (descriptor.contains("overworld") || descriptor.equals("0")) {
            return dimensionManager.getDimensionContainerByIdentifier(DimensionManager.OVERWORLD);
        }

        return null;
    }

    private static String getXaeroWorldField(String trailingFields) {
        for (String field : trailingFields.split(":")) {
            if (!field.isEmpty()) {
                return field;
            }
        }

        return "";
    }

    private static String normalizeXaeroWorld(String world) {
        String descriptor = world.toLowerCase(Locale.ROOT).trim();

        int dimensionIndex = descriptor.indexOf("dim%");
        if (dimensionIndex != -1) {
            String[] parts = descriptor.substring(dimensionIndex + "dim%".length()).split("%", 2);
            descriptor = parts.length == 2 ? parts[0] + ":" + parts[1] : parts[0];
        }

        int pathIndex = descriptor.indexOf('/');
        if (pathIndex != -1) {
            descriptor = descriptor.substring(0, pathIndex);
        }

        descriptor = descriptor.replace("internal-", "").replace("internal_", "").replace("multiplayer_", "");
        descriptor = descriptor.replace("-waypoints", "").replace("_waypoints", "");
        return descriptor.replace('-', '_');
    }

    private static Waypoint createWaypointFromChat(String details) {
        Waypoint waypoint = null;
        String[] pairs = details.split(",");

        try {
            String name = "";
            Integer x = null;
            Integer z = null;
            int y = 64;
            boolean enabled = true;
            float red = generator.nextFloat();
            float green = generator.nextFloat();
            float blue = generator.nextFloat();
            String suffix = "";
            String world = "";
            TreeSet<DimensionContainer> dimensions = new TreeSet<>();

            for (String pair : pairs) {
                int splitIndex = pair.indexOf(':');
                if (splitIndex != -1) {
                    String key = pair.substring(0, splitIndex).toLowerCase().trim();
                    String value = pair.substring(splitIndex + 1).trim();
                    if (key.equals("name")) {
                        name = TextUtils.descrubName(value);
                    } else if (key.equals("x")) {
                        x = Integer.parseInt(value);
                    } else if (key.equals("z")) {
                        z = Integer.parseInt(value);
                    } else if (key.equals("y")) {
                        y = Integer.parseInt(value);
                    } else if (key.equals("enabled")) {
                        enabled = Boolean.parseBoolean(value);
                    } else if (key.equals("red")) {
                        red = Float.parseFloat(value);
                    } else if (key.equals("green")) {
                        green = Float.parseFloat(value);
                    } else if (key.equals("blue")) {
                        blue = Float.parseFloat(value);
                    } else if (key.equals("color")) {
                        int color = Integer.decode(value);
                        red = (color >> 16 & 0xFF) / 255.0F;
                        green = (color >> 8 & 0xFF) / 255.0F;
                        blue = (color & 0xFF) / 255.0F;
                    } else if (!key.equals("suffix") && !key.equals("icon")) {
                        switch (key) {
                            case "world" -> world = TextUtils.descrubName(value);
                            case "dimensions" -> {
                                String[] dimensionStrings = value.split("#");
                                for (String dimensionString : dimensionStrings) {
                                    dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByIdentifier(dimensionString));
                                }
                            }
                            case "dimension", "dim" ->
                                    dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByIdentifier(value));
                        }
                    } else {
                        suffix = value;
                    }
                }
            }

            if (world.isEmpty()) {
                world = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
            }

            if (dimensions.isEmpty()) {
                dimensions.add(VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().worldObj));
            }

            if (x != null && z != null) {
                if (dimensions.size() == 1 && DimensionScale.of(dimensions.first().type) != 1.0) {
                    double dimensionScale = DimensionScale.of(dimensions.first().type);
                    x = (int) ((double) x * dimensionScale);
                    z = (int) ((double) z * dimensionScale);
                }

                waypoint = new Waypoint(name, x, z, y, enabled, red, green, blue, suffix, world, dimensions);
            }
        } catch (Exception ignored) {
        }

        return waypoint;
    }

    public static boolean handleSharedWaypointCommand(String command) {
        if (command.startsWith(ADD_WAYPOINT_COMMAND)) {
            addSharedWaypoint(command.substring(ADD_WAYPOINT_COMMAND.length()));
            return true;
        }

        if (command.startsWith(HIGHLIGHT_WAYPOINT_COMMAND)) {
            highlightSharedWaypoint(command.substring(HIGHLIGHT_WAYPOINT_COMMAND.length()));
            return true;
        }

        return false;
    }

    private static Waypoint parseSharedWaypoint(String details) {
        return details.toLowerCase(Locale.ROOT).startsWith(XAERO_WAYPOINT_PREFIX) ? createWaypointFromXaero(details) : createWaypointFromChat(details);
    }

    private static void addSharedWaypoint(String details) {
        Waypoint sharedWaypoint = parseSharedWaypoint(details);
        if (sharedWaypoint == null) {
            return;
        }

        Waypoint existingWaypoint = findWaypointAt(sharedWaypoint);
        if (existingWaypoint != null) {
            VoxelConstants.getMinecraft().displayGuiScreen(new GuiAddWaypoint(null, existingWaypoint, true));
        } else {
            VoxelConstants.getMinecraft().displayGuiScreen(new GuiAddWaypoint(null, sharedWaypoint, false));
        }
    }

    private static void highlightSharedWaypoint(String details) {
        Waypoint sharedWaypoint = parseSharedWaypoint(details);
        if (sharedWaypoint == null) {
            return;
        }

        Waypoint existingWaypoint = findWaypointAt(sharedWaypoint);
        VoxelConstants.getVoxelMapInstance().getWaypointManager().setHighlightedWaypoint(existingWaypoint != null ? existingWaypoint : sharedWaypoint, false);
    }

    private static Waypoint findWaypointAt(Waypoint waypoint) {
        for (Waypoint existingWaypoint : VoxelConstants.getVoxelMapInstance().getWaypointManager().getWaypoints()) {
            if (waypoint.getX() == existingWaypoint.getX() && waypoint.getZ() == existingWaypoint.getZ()) {
                return existingWaypoint;
            }
        }

        return null;
    }

    public static void waypointClicked(String command) {
        boolean control = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
        String details = command.substring(NEW_WAYPOINT_COMMAND_LENGTH);

        if (control) {
            addSharedWaypoint(details);
        } else {
            highlightSharedWaypoint(details);
        }
    }

    public static void sendWaypoint(Waypoint waypoint) {
        ResourceLocation Identifier = VoxelConstants.getVoxelMapInstance().getDimensionManager().getDimensionContainerByWorld(VoxelConstants.getPlayer().worldObj).Identifier;
        int color = ((int) (waypoint.red * 255.0F) & 0xFF) << 16 | ((int) (waypoint.green * 255.0F) & 0xFF) << 8 | (int) (waypoint.blue * 255.0F) & 0xFF;
        StringBuilder hexColor = new StringBuilder(Integer.toHexString(color));

        while (hexColor.length() < 6) {
            hexColor.insert(0, "0");
        }

        hexColor.insert(0, "#");
        String world = VoxelConstants.getVoxelMapInstance().getWaypointManager().getCurrentSubworldDescriptor(false);
        if (waypoint.world != null && !waypoint.world.isEmpty()) {
            world = waypoint.world;
        }

        String suffix = waypoint.imageSuffix;
        Object[] args = {TextUtils.scrubNameRegex(waypoint.name), waypoint.getX(), waypoint.getY(), waypoint.getZ(), Identifier.toString()};
        String message = String.format("[name:%s, x:%s, y:%s, z:%s, dim:%s", args);
        if (world != null && !world.isEmpty()) {
            message = message + ", world:" + world;
        }

        if (suffix != null && !suffix.isEmpty()) {
            message = message + ", icon:" + suffix;
        }

        message = message + "]";
        VoxelConstants.getMinecraft().displayGuiScreen(new GuiSelectPlayer(null, message, true));
    }

    public static void sendCoordinate(int x, int y, int z) {
        String message = String.format("[x:%s, y:%s, z:%s]", x, y, z);
        VoxelConstants.getMinecraft().displayGuiScreen(new GuiSelectPlayer(null, message, false));
    }

    public static void teleport(String command) {
        String details = command.substring(TELEPORT_COMMAND_LENGTH);

        for (Waypoint wp : VoxelConstants.getVoxelMapInstance().getWaypointManager().getWaypoints()) {
            if (wp.name.equalsIgnoreCase(details) && wp.inDimension && wp.inWorld) {
                int y = wp.getY() > 0 ? wp.getY() : (!VoxelConstants.getPlayer().worldObj.provider.doesWaterVaporize() ? (VoxelConstants.getPlayer().worldObj.getHeight() - 1) : 64);
                VoxelConstants.playerRunTeleportCommand(wp.getX(), y, wp.getZ());
                return;
            }
        }
    }

    public static int getSafeHeight(int x, int y, int z, World worldObj) {
        boolean inNetherDimension = worldObj.provider.doesWaterVaporize();
        BlockPos blockPos = new BlockPos(x, y, z);
        worldObj.getChunkFromBlockCoords(blockPos);
        worldObj.getChunkProvider().provideChunk(blockPos.getX() >> 4, blockPos.getZ() >> 4);
        if (inNetherDimension) {
            int safeY = -1;

            for (int t = 0; t < (worldObj.getHeight() - 1); ++t) {
                if (y + t < (worldObj.getHeight() - 1) && isBlockStandable(worldObj, x, y + t, z) && isBlockOpen(worldObj, x, y + t + 1, z) && isBlockOpen(worldObj, x, y + t + 2, z)) {
                    safeY = y + t + 1;
                    t = (worldObj.getHeight() - 1);
                }

                if (y - t > 0 && isBlockStandable(worldObj, x, y - t, z) && isBlockOpen(worldObj, x, y - t + 1, z) && isBlockOpen(worldObj, x, y - t + 2, z)) {
                    safeY = y - t + 1;
                    t = (worldObj.getHeight() - 1);
                }
            }

            y = safeY;
        } else if (y <= 0) {
            y = worldObj.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z)).getY() + 1;
        }

        return y;
    }

    private static boolean isBlockStandable(World worldObj, int par1, int par2, int par3) {
        BlockPos blockPos = new BlockPos(par1, par2, par3);
        IBlockState blockState = worldObj.getBlockState(blockPos);
        Block block = blockState.getBlock();
        return block != null && block.getCollisionBoundingBox(worldObj, blockPos, blockState) != null;
    }

    private static boolean isBlockOpen(World worldObj, int par1, int par2, int par3) {
        BlockPos blockPos = new BlockPos(par1, par2, par3);
        IBlockState blockState = worldObj.getBlockState(blockPos);
        Block block = blockState.getBlock();
        return block == null || !(block.getMaterial().blocksMovement() && block.isFullCube());
    }
}
