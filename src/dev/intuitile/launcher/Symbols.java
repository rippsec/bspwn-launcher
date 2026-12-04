package dev.intuitile.launcher;

import java.util.Locale;

/**
 * Picks a Nerd Font symbol for any app: by well-known words in its package or
 * name, else by the category it declares, else a generic one. New apps are covered.
 */
final class Symbols {
    private static final Object[][] WORDS = {
            {"whatsapp", 0xF05A3},
            {"instagram", 0xF02FE},
            {"snapchat", 0xF04B6},
            {"discord", 0xF066F},
            {"linkedin", 0xF033B},
            {"reddit", 0xF044D},
            {"twitch", 0xF0543},
            {"netflix", 0xF0746},
            {"github", 0xF02A4},
            {"spotify", 0xF04C7},
            {"youtube", 0xF05C3},
            {"firefox", 0xF0239},
            {"chrome", 0xF02AF},
            {"facebook", 0xF020C},
            {"twitter", 0xF0544},
            {"telegram", 0xF048A},
            {"vending", 0xF02BC},
            {"playstore", 0xF02BC},
            {"authenticator", 0xF0498},
            {"vpn", 0xF0498},
            {"password", 0xF0306},
            {"keepass", 0xF0306},
            {"wallet", 0xF0584},
            {"bank", 0xF0070},
            {"termux", 0xF018D},
            {"termius", 0xF018D},
            {"terminal", 0xF018D},
            {"calculator", 0xF00EC},
            {"calendar", 0xF00ED},
            {"clock", 0xF0150},
            {"contacts", 0xF0006},
            {"dialer", 0xF03F2},
            {"phone", 0xF03F2},
            {"messag", 0xF0369},
            {"sms", 0xF0369},
            {"chat", 0xF0B79},
            {"teams", 0xF0B79},
            {"outlook", 0xF01EE},
            {"mail", 0xF01EE},
            {"camera", 0xF0100},
            {"gallery", 0xF02E9},
            {"photos", 0xF02E9},
            {"maps", 0xF034E},
            {"weather", 0xF0595},
            {"music", 0xF075A},
            {"player", 0xF075A},
            {"vlc", 0xF0381},
            {"video", 0xF0567},
            {"settings", 0xF0493},
            {"files", 0xF024B},
            {"filemanager", 0xF024B},
            {"explorer", 0xF024B},
            {"drive", 0xF015F},
            {"cloud", 0xF015F},
            {"word", 0xF0219},
            {"excel", 0xF0219},
            {"office", 0xF0219},
            {"docs", 0xF0219},
            {"note", 0xF039A},
            {"keep", 0xF039A},
            {"book", 0xF00BA},
            {"reader", 0xF00BA},
            {"news", 0xF0395},
            {"translat", 0xF05CA},
            {"download", 0xF01DA},
            {"store", 0xF04DC},
            {"shop", 0xF049A},
            {"brave", 0xF059F},
            {"browser", 0xF059F},
            {"edge", 0xF059F},
            {"uber", 0xF010B},
            {"game", 0xF0296},
            {"health", 0xF02D1},
            {"food", 0xF025A},
            {"school", 0xF0474},
            {"work", 0xF00D6},
            {"portal", 0xF00D6},
    };

    private Symbols() {}

    /** category is ApplicationInfo.category: 0 game ... 7 productivity, -1 unknown. */
    static int pick(String app, String label, int category) {
        String name = (app + " " + label).toLowerCase(Locale.ROOT);
        for (Object[] rule : WORDS) {
            if (name.contains((String) rule[0])) return (Integer) rule[1];
        }
        int[] byCategory = {0xF0296, 0xF075A, 0xF0381, 0xF02E9, 0xF0006, 0xF0395, 0xF034E, 0xF00D6};
        return category >= 0 && category < byCategory.length ? byCategory[category] : 0xF08C6;
    }
}
