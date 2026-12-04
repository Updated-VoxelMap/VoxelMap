package com.mamiyaotaru.voxelmap.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import org.jetbrains.annotations.NotNull;

public final class TextUtils {
    private static final Pattern CODE_SCRUBBING_PATTERN = Pattern.compile("(§.)");

    private TextUtils() {}

    public static String scrubCodes(String string) { return CODE_SCRUBBING_PATTERN.matcher(string).replaceAll(""); }

    @NotNull
    public static String scrubName(String input) {
        if (input == null) {
            return "";
        }

        return input
                .replace(",", "~comma~")
                .replace(":", "~colon~");
    }

    @NotNull
    public static String scrubNameRegex(String input) {
        if (input == null) {
            return "";
        }

        return input
                .replace(',', '﹐')
                .replace('[', '⟦')
                .replace(']', '⟧');
    }

    @NotNull
    public static String scrubNameFile(String input) {
        if (input == null) {
            return "";
        }

        return input
                .replace("<", "~less~")
                .replace(">", "~greater~")
                .replace(":", "~colon~")
                .replace("\"", "~quote~")
                .replace("/", "~slash~")
                .replace("\\", "~backslash~")
                .replace("|", "~pipe~")
                .replace("?", "~question~")
                .replace("*", "~star~");
    }

    @NotNull
    public static String descrubName(String input) {
        if (input == null) {
            return "";
        }

        return input
                .replace("~less~", "<")
                .replace("~greater~", ">")
                .replace("~colon~", ":")
                .replace("~quote~", "\"")
                .replace("~slash~", "/")
                .replace("~backslash~", "\\")
                .replace("~pipe~", "|")
                .replace("~question~", "?")
                .replace("~star~", "*")
                .replace("~comma~", ",")
                .replace("~colon~", ":")
                .replace('﹐', ',')
                .replace('⟦', '[')
                .replace('⟧', ']');
    }

    @NotNull
    public static String prettify(String input) {
        if (input == null) {
            return "";
        }

        return Arrays
                .stream(input.split("_"))
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }

    @NotNull
    public static String asFormattedString(IChatComponent text2) {
        StringBuilder stringBuilder = new StringBuilder();
        String lastStyleString = "";

        for (IChatComponent text : stream(text2)) {
            String contentString = text.getUnformattedTextForChat();

            if (contentString.isEmpty()) {
                continue;
            }

            String styleString = asString(text.getChatStyle());

            if (styleString.equals(lastStyleString)) {
                stringBuilder.append(styleString);
                continue;
            }

            if (!(lastStyleString.isEmpty())) {
                stringBuilder.append(EnumChatFormatting.RESET);
            }

            stringBuilder.append(styleString);
            lastStyleString = styleString;

            stringBuilder.append(contentString);
        }

        if (!(lastStyleString.isEmpty())) {
            stringBuilder.append(EnumChatFormatting.RESET);
        }
        return stringBuilder.toString();
    }

    @NotNull
    private static List<IChatComponent> stream(IChatComponent text) {
        List<IChatComponent> stream = new ArrayList<>();
        stream.add(text);

        for (IChatComponent sibling : text.getSiblings()) {
            stream.addAll(stream(sibling));
        }

        return stream;
    }

    @NotNull
    private static String asString(ChatStyle style) {
        if (style == null || style.isEmpty()) {
            return "";
        }

        StringBuilder stringBuilder = new StringBuilder();

        if (style.getColor() != null) {
            EnumChatFormatting colorFormat = getLegacyColor(style.getColor().getFriendlyName());

            if (colorFormat != null) {
                stringBuilder.append(colorFormat);
            }
        }

        if (style.getBold()) {
            stringBuilder.append(EnumChatFormatting.BOLD);
        }
        if (style.getItalic()) {
            stringBuilder.append(EnumChatFormatting.ITALIC);
        }
        if (style.getUnderlined()) {
            stringBuilder.append(EnumChatFormatting.UNDERLINE);
        }
        if (style.getObfuscated()) {
            stringBuilder.append(EnumChatFormatting.OBFUSCATED);
        }
        if (style.getStrikethrough()) {
            stringBuilder.append(EnumChatFormatting.STRIKETHROUGH);
        }
        return stringBuilder.toString();
    }

    private static EnumChatFormatting getLegacyColor(String colorName) {
        return switch (colorName) {
            case "black" -> EnumChatFormatting.BLACK;
            case "dark_blue" -> EnumChatFormatting.DARK_BLUE;
            case "dark_green" -> EnumChatFormatting.DARK_GREEN;
            case "dark_aqua" -> EnumChatFormatting.DARK_AQUA;
            case "dark_red" -> EnumChatFormatting.DARK_RED;
            case "dark_purple" -> EnumChatFormatting.DARK_PURPLE;
            case "gold" -> EnumChatFormatting.GOLD;
            case "gray" -> EnumChatFormatting.GRAY;
            case "dark_gray" -> EnumChatFormatting.DARK_GRAY;
            case "blue" -> EnumChatFormatting.BLUE;
            case "green" -> EnumChatFormatting.GREEN;
            case "aqua" -> EnumChatFormatting.AQUA;
            case "red" -> EnumChatFormatting.RED;
            case "light_purple" -> EnumChatFormatting.LIGHT_PURPLE;
            case "yellow" -> EnumChatFormatting.YELLOW;
            case "white" -> EnumChatFormatting.WHITE;
            default -> null;
        };
    }
}
