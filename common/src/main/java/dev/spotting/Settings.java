package dev.spotting;

import net.neoforged.neoforge.common.ModConfigSpec;

final class Settings {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.DoubleValue TRACE;
    static final ModConfigSpec.IntValue COOLDOWN, DURATION, RADIUS, VOICE_RADIUS;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("general");
        TRACE = b.comment("Maximum sight line in blocks / 索敌距离（格）")
                .defineInRange("tracing_range", 120.0, 1.0, 500.0);
        COOLDOWN = b.comment("Seconds after a successful spot / 成功后冷却（秒）")
                .defineInRange("spotting_cd", 2, 0, 3600);
        DURATION = b.comment("Outline duration in seconds / 发光时长（秒）")
                .defineInRange("glowing_time", 15, 1, 3600);
        RADIUS = b.comment("Viewer radius around the target / 以目标为中心的可见半径（格）")
                .defineInRange("glowing_radius", 500, 1, 500);
        VOICE_RADIUS = b.comment("Voice radius around the spotter, 0 disables / 按键者周围语音范围，0 关闭")
                .defineInRange("voice_radius", 48, 0, 500);
        b.pop();
        SPEC = b.build();
    }
}
