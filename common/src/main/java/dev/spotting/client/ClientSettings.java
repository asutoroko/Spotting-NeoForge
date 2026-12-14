package dev.spotting.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientSettings {
    public enum VoiceLanguage {
        AUTO, ZH, EN, JA, OFF
    }

    public enum NoticeMode {
        CHAT, ACTION_BAR, BOTH, OFF
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<VoiceLanguage> VOICE_LANGUAGE;
    public static final ModConfigSpec.DoubleValue VOICE_VOLUME;
    public static final ModConfigSpec.DoubleValue VOICE_PITCH;
    public static final ModConfigSpec.EnumValue<NoticeMode> NOTICE_MODE;
    public static final ModConfigSpec.BooleanValue SHOW_DISTANCE_DIRECTION;
    public static final ModConfigSpec.BooleanValue COLORED_OUTLINE;
    public static final ModConfigSpec.BooleanValue TACTICAL_PING;
    public static final ModConfigSpec.BooleanValue SWING_HAND;

    private ClientSettings() {}

    static {
        var b = new ModConfigSpec.Builder();

        b.push("voice");
        VOICE_LANGUAGE = b.comment(
                        "Voice callout language / 播报语音语种",
                        "AUTO: follow game language (Chinese -> zh, Japanese -> ja, all others -> en)",
                        "ZH: Chinese, EN: English, JA: Japanese, OFF: mute voice callouts")
                .defineEnum("voice_language", VoiceLanguage.AUTO);
        VOICE_VOLUME = b.comment("Voice callout volume multiplier / 语音播报音量倍率")
                .defineInRange("voice_volume", 1.0, 0.1, 2.0);
        VOICE_PITCH = b.comment("Voice callout pitch multiplier / 少女音音调微调")
                .defineInRange("voice_pitch", 1.0, 0.75, 1.35);
        b.pop();

        b.push("feedback");
        NOTICE_MODE = b.comment(
                        "Where spotting notices appear / 索敌文字提示显示位置",
                        "CHAT, ACTION_BAR, BOTH, or OFF")
                .defineEnum("notice_mode", NoticeMode.CHAT);
        SHOW_DISTANCE_DIRECTION = b.comment(
                        "Append distance and compass direction to notices / 在提示中显示目标距离与方位")
                .define("show_distance_and_direction", true);
        COLORED_OUTLINE = b.comment(
                        "Color spotted outlines by threat level when target has no scoreboard team / 按威胁等级为无队伍目标的发光轮廓着色")
                .define("colored_outline", true);
        TACTICAL_PING = b.comment(
                        "Play a subtle tactical chime on spot confirmation and cooldown / 索敌成功与冷却时播放轻微战术提示音")
                .define("tactical_ping", true);
        SWING_HAND = b.comment(
                        "Swing main hand when pressing the spot key / 按索敌键时挥动主手")
                .define("swing_hand", true);
        b.pop();

        SPEC = b.build();
    }
}
