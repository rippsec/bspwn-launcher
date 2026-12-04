package dev.intuitile.launcher;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** Turns what was typed into an address for the browser. Free of Android classes. */
final class Web {
    static final String[] ENGINES = {"duckduckgo", "google", "brave", "startpage", "bing"};
    private static final String[] SEARCH = {
            "https://duckduckgo.com/?q=", "https://www.google.com/search?q=",
            "https://search.brave.com/search?q=", "https://www.startpage.com/do/search?q=",
            "https://www.bing.com/search?q="};

    private Web() {}

    /** An address is opened as it is; anything else is searched for. */
    static String address(String engine, String typed) {
        String text = typed.trim();
        if (text.matches("(?i)https?://\\S+")) return text;
        // "example.org/page": dots, no spaces, and a name for an ending
        if (text.matches("(?i)([a-z0-9-]+\\.)+[a-z]{2,}(:\\d+)?([/?#]\\S*)?")) return "https://" + text;
        int at = 0;
        for (int i = 0; i < ENGINES.length; i++) if (ENGINES[i].equals(engine)) at = i;
        try {
            return SEARCH[at] + URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
