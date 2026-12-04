package com.mamiyaotaru.voxelmap.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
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
    public static String asFormattedString(ITextComponent text2) {
        StringBuilder stringBuilder = new StringBuilder();
        String lastStyleString = "";

        for (ITextComponent text : stream(text2)) {
            String contentString = text.getUnformattedComponentText();

            if (contentString.isEmpty()) {
                continue;
            }

            String styleString = asString(text.getStyle());

            if (styleString.equals(lastStyleString)) {
                stringBuilder.append(styleString);
                continue;
            }

            if (!(lastStyleString.isEmpty())) {
                stringBuilder.append(TextFormatting.RESET);
            }

            stringBuilder.append(styleString);
            lastStyleString = styleString;

            stringBuilder.append(contentString);
        }

        if (!(lastStyleString.isEmpty())) {
            stringBuilder.append(TextFormatting.RESET);
        }
        return stringBuilder.toString();
    }

    @NotNull
    private static List<ITextComponent> stream(ITextComponent text) {
        List<ITextComponent> stream = new ArrayList<>();
        stream.add(text);

        for (ITextComponent sibling : text.getSiblings()) {
            stream.addAll(stream(sibling));
        }

        return stream;
    }

    @NotNull
    private static String asString(Style style) {
        if (style == null || style.isEmpty()) {
            return "";
        }

        StringBuilder stringBuilder = new StringBuilder();

        if (style.getColor() != null) {
            TextFormatting colorFormat = getLegacyColor(style.getColor().getFriendlyName());

            if (colorFormat != null) {
                stringBuilder.append(colorFormat);
            }
        }

        if (style.getBold()) {
            stringBuilder.append(TextFormatting.BOLD);
        }
        if (style.getItalic()) {
            stringBuilder.append(TextFormatting.ITALIC);
        }
        if (style.getUnderlined()) {
            stringBuilder.append(TextFormatting.UNDERLINE);
        }
        if (style.getObfuscated()) {
            stringBuilder.append(TextFormatting.OBFUSCATED);
        }
        if (style.getStrikethrough()) {
            stringBuilder.append(TextFormatting.STRIKETHROUGH);
        }
        return stringBuilder.toString();
    }

    private static TextFormatting getLegacyColor(String colorName) {
        return switch (colorName) {
            case "black" -> TextFormatting.BLACK;
            case "dark_blue" -> TextFormatting.DARK_BLUE;
            case "dark_green" -> TextFormatting.DARK_GREEN;
            case "dark_aqua" -> TextFormatting.DARK_AQUA;
            case "dark_red" -> TextFormatting.DARK_RED;
            case "dark_purple" -> TextFormatting.DARK_PURPLE;
            case "gold" -> TextFormatting.GOLD;
            case "gray" -> TextFormatting.GRAY;
            case "dark_gray" -> TextFormatting.DARK_GRAY;
            case "blue" -> TextFormatting.BLUE;
            case "green" -> TextFormatting.GREEN;
            case "aqua" -> TextFormatting.AQUA;
            case "red" -> TextFormatting.RED;
            case "light_purple" -> TextFormatting.LIGHT_PURPLE;
            case "yellow" -> TextFormatting.YELLOW;
            case "white" -> TextFormatting.WHITE;
            default -> null;
        };
    }
}
