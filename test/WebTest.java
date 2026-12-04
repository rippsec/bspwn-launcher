package dev.intuitile.launcher;

public class WebTest {
    static void check(String typed, String want) {
        String got = Web.address("duckduckgo", typed);
        if (!got.equals(want)) throw new AssertionError(typed + " -> " + got);
    }

    public static void main(String[] args) {
        check("two words & more", "https://duckduckgo.com/?q=two+words+%26+more");
        check(" example.org/a?b=1 ", "https://example.org/a?b=1");
        check("http://example.org", "http://example.org");
        check("version 2.5", "https://duckduckgo.com/?q=version+2.5");
        check("3.14", "https://duckduckgo.com/?q=3.14");
        if (!Web.address("nope", "x").startsWith("https://duckduckgo")) throw new AssertionError("fallback");
        if (!Web.address("google", "x").equals("https://www.google.com/search?q=x")) throw new AssertionError("google");
        System.out.println("WebTest ok");
    }
}
