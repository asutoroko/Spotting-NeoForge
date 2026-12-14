package dev.spotting;

import java.util.Locale;

public final class Rules {
    private Rules() {}

    public static boolean within(double distanceSquared, double radius) {
        return distanceSquared <= radius * radius;
    }

    public static String voiceLanguage(String language) {
        return voiceLanguage(language, true);
    }

    public static String voiceLanguage(String language, boolean japaneseEnabled) {
        String code = language.toLowerCase(Locale.ROOT).replace('-', '_');
        if (code.equals("zh") || code.startsWith("zh_") || code.startsWith("lzh_")) return "zh";
        if (japaneseEnabled && (code.equals("ja") || code.startsWith("ja_"))) return "ja";
        return "en";
    }

    public static String voiceName(String namespace, String path) {
        return "minecraft".equals(namespace) ? path : "monster";
    }
}
