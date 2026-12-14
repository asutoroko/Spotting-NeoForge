package dev.spotting;

import java.util.Locale;

public final class Rules {
    public static final byte THREAT_FRIENDLY = 0;
    public static final byte THREAT_NEUTRAL = 1;
    public static final byte THREAT_HOSTILE = 2;
    public static final byte THREAT_BOSS = 3;
    public static final byte THREAT_PLAYER = 4;

    /**
     * Base loudness calibration for TTSMaker voice clips (mastered around -16 LUFS)
     * so default voice_volume = 1.0 sits comfortably alongside vanilla sounds.
     */
    public static final float VOICE_BASE_GAIN = 0.55f;

    private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private Rules() {}

    public static boolean within(double distanceSquared, double radius) {
        return distanceSquared <= radius * radius;
    }

    public static String voiceLanguage(String language) {
        return voiceLanguage(language, true);
    }

    public static String voiceLanguage(String language, boolean japaneseEnabled) {
        if (language == null || language.isEmpty()) return "en";
        String code = language.toLowerCase(Locale.ROOT).replace('-', '_');
        if (code.equals("zh") || code.startsWith("zh_") || code.startsWith("lzh_")) return "zh";
        if (japaneseEnabled && (code.equals("ja") || code.startsWith("ja_"))) return "ja";
        return "en";
    }

    /**
     * Resolves the effective voice language code ("zh", "en", "ja") or null when muted ("OFF").
     * Any mode other than ZH/EN/JA/OFF falls back to automatic detection from the game language.
     */
    public static String resolveVoiceLanguage(String configuredMode, String gameLanguage) {
        if (configuredMode != null) {
            switch (configuredMode.toUpperCase(Locale.ROOT)) {
                case "OFF":
                    return null;
                case "ZH":
                    return "zh";
                case "EN":
                    return "en";
                case "JA":
                    return "ja";
                default:
                    break;
            }
        }
        return voiceLanguage(gameLanguage, true);
    }

    public static String voiceName(String namespace, String path) {
        return "minecraft".equals(namespace) ? path : "monster";
    }

    /**
     * Constant, comfortable volume for the spotter's own callout regardless of movement speed.
     */
    public static float selfVoiceVolume(double volumeMultiplier) {
        if (volumeMultiplier <= 0.0) return 0.0f;
        double scaled = VOICE_BASE_GAIN * volumeMultiplier;
        return (float) Math.max(0.05, Math.min(1.0, scaled));
    }

    /**
     * Smooth distance-attenuated volume for teammates hearing another player's callout.
     * Keeps a steady plateau within 4 blocks (no close-range ear blast or abrupt drop when moving),
     * then attenuates smoothly out to the configured voice radius.
     */
    public static float teammateVoiceVolume(double distance, int radius, double volumeMultiplier) {
        if (radius <= 0 || volumeMultiplier <= 0.0) return 0.0f;
        double maxRange = Math.max(1.0, radius);
        if (distance >= maxRange) return 0.0f;
        double closePlateau = Math.min(4.0, maxRange * 0.25);
        double factor;
        if (distance <= closePlateau) {
            factor = 1.0;
        } else {
            double t = 1.0 - (distance - closePlateau) / (maxRange - closePlateau);
            factor = 0.08 + 0.92 * t;
        }
        double scaled = VOICE_BASE_GAIN * factor * volumeMultiplier;
        return (float) Math.max(0.0, Math.min(1.0, scaled));
    }

    /**
     * Maps a horizontal world offset (dx, dz) in Minecraft coordinates (-Z = North, +X = East)
     * to one of 8 compass direction keys: n, ne, e, se, s, sw, w, nw.
     */
    public static String compassDirection(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        int sector = (int) Math.floor(((angle + 360.0 + 22.5) % 360.0) / 45.0);
        return DIRECTIONS[sector & 7];
    }

    public static int threatColor(byte threat) {
        return switch (threat) {
            case THREAT_BOSS -> 0xD966FF;
            case THREAT_HOSTILE -> 0xFF5555;
            case THREAT_NEUTRAL -> 0xFFDD55;
            case THREAT_FRIENDLY -> 0x55FF88;
            case THREAT_PLAYER -> 0x55EEFF;
            default -> 0xFFFFFF;
        };
    }

    public static String formatCooldownSeconds(long ticks) {
        long tenths = Math.max(1L, (ticks + 1L) / 2L);
        return (tenths / 10L) + "." + (tenths % 10L);
    }
}
