package dev.spotting;

public class RulesTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    @org.junit.Test public void distances() {
        check(Rules.within(300 * 300 + 400 * 400, 500));
        check(!Rules.within(300 * 300 + 400 * 400 + 1, 500));
        check(Rules.within(48 * 48, 48));
        check(!Rules.within(48.01 * 48.01, 48));
    }

    @org.junit.Test public void languages() {
        for (String zh : new String[]{"zh_cn", "zh_tw", "zh_hk", "zh-CN", "lzh_cn"})
            check("zh".equals(Rules.voiceLanguage(zh)));
        check("en".equals(Rules.voiceLanguage("en_gb")));
        check("en".equals(Rules.voiceLanguage("fr_fr")));
        check("en".equals(Rules.voiceLanguage("ko_kr")));
        check("en".equals(Rules.voiceLanguage("")));
        check("en".equals(Rules.voiceLanguage(null)));
        check("ja".equals(Rules.voiceLanguage("ja_jp")));
    }

    @org.junit.Test public void configuredVoiceLanguage() {
        check("zh".equals(Rules.resolveVoiceLanguage("AUTO", "zh_cn")));
        check("ja".equals(Rules.resolveVoiceLanguage("AUTO", "ja_jp")));
        check("en".equals(Rules.resolveVoiceLanguage("AUTO", "de_de")));
        check("en".equals(Rules.resolveVoiceLanguage("AUTO", "ko_kr")));
        check("zh".equals(Rules.resolveVoiceLanguage("ZH", "en_us")));
        check("en".equals(Rules.resolveVoiceLanguage("EN", "zh_cn")));
        check("ja".equals(Rules.resolveVoiceLanguage("JA", "zh_cn")));
        check(Rules.resolveVoiceLanguage("OFF", "zh_cn") == null);
        check("ja".equals(Rules.resolveVoiceLanguage(null, "ja_jp")));
    }

    @org.junit.Test public void bilingualCallouts() {
        for (String zh : new String[]{"zh", "zh_cn", "zh_tw", "zh_hk", "ZH-CN", "lzh_cn"})
            check("zh".equals(Rules.voiceLanguage(zh, false)));
        for (String other : new String[]{"en_us", "en_gb", "ja", "ja_jp", "JA-JP", "ko_kr", "fr_fr", "de_de", ""})
            check("en".equals(Rules.voiceLanguage(other, false)));
    }

    @org.junit.Test public void entities() {
        check("creeper".equals(Rules.voiceName("minecraft", "creeper")));
        check("monster".equals(Rules.voiceName("example", "creeper")));
        check("monster".equals(Rules.voiceName("example", "animals/goose")));
    }

    @org.junit.Test public void compassDirections() {
        check("n".equals(Rules.compassDirection(0, -10)));
        check("ne".equals(Rules.compassDirection(10, -10)));
        check("e".equals(Rules.compassDirection(10, 0)));
        check("se".equals(Rules.compassDirection(10, 10)));
        check("s".equals(Rules.compassDirection(0, 10)));
        check("sw".equals(Rules.compassDirection(-10, 10)));
        check("w".equals(Rules.compassDirection(-10, 0)));
        check("nw".equals(Rules.compassDirection(-10, -10)));
    }

    @org.junit.Test public void threatAndCooldown() {
        check(Rules.threatColor(Rules.THREAT_BOSS) == 0xD966FF);
        check(Rules.threatColor(Rules.THREAT_HOSTILE) == 0xFF5555);
        check(Rules.threatColor(Rules.THREAT_NEUTRAL) == 0xFFDD55);
        check(Rules.threatColor(Rules.THREAT_FRIENDLY) == 0x55FF88);
        check(Rules.threatColor(Rules.THREAT_PLAYER) == 0x55EEFF);
        check("2.0".equals(Rules.formatCooldownSeconds(40)));
        check("0.5".equals(Rules.formatCooldownSeconds(9)));
        check("0.1".equals(Rules.formatCooldownSeconds(1)));
    }

    @org.junit.Test public void voiceVolumeCalibration() {
        float selfDefault = Rules.selfVoiceVolume(1.0);
        check(Math.abs(selfDefault - Rules.VOICE_BASE_GAIN) < 0.001f);
        check(Rules.selfVoiceVolume(2.0) <= 1.0f);
        check(Rules.selfVoiceVolume(0.1) >= 0.05f);
        check(Rules.selfVoiceVolume(0.0) == 0.0f);

        // Close range (0m .. 4m) holds steady comfortable gain without blasting or sudden dropoff
        float at0 = Rules.teammateVoiceVolume(0.0, 48, 1.0);
        float at4 = Rules.teammateVoiceVolume(4.0, 48, 1.0);
        float at24 = Rules.teammateVoiceVolume(24.0, 48, 1.0);
        float at47 = Rules.teammateVoiceVolume(47.0, 48, 1.0);
        float at48 = Rules.teammateVoiceVolume(48.0, 48, 1.0);
        check(Math.abs(at0 - selfDefault) < 0.001f);
        check(Math.abs(at4 - at0) < 0.001f);
        check(at24 < at4 && at24 > at47);
        check(at47 > 0.0f && at48 == 0.0f);
        check(Rules.teammateVoiceVolume(10.0, 0, 1.0) == 0.0f);
    }
}
