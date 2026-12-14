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
        check("ja".equals(Rules.voiceLanguage("ja_jp")));
    }

    @org.junit.Test public void entities() {
        check("creeper".equals(Rules.voiceName("minecraft", "creeper")));
        check("monster".equals(Rules.voiceName("example", "creeper")));
        check("monster".equals(Rules.voiceName("example", "animals/goose")));
    }
}
