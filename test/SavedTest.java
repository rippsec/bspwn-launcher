package dev.intuitile.launcher;

import java.util.Arrays;

public class SavedTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        Saved s = new Saved("");
        check(s.nextName().equals("custom_theme_1"), "first name");
        int[] mine = {0xff000000, 0xffffffff, 0xff808080, 0xff00ff00};
        s.put("custom_theme_1", mine);
        check(s.nextName().equals("custom_theme_2"), "next name");
        check(Arrays.equals(new Saved(s.text()).colours("custom_theme_1"), mine), "round trip");
        check(s.refusal("") != null && s.refusal("Nord") != null, "empty and built in");
        check(s.refusal("CUSTOM_theme_1") != null && s.refusal("dusk") == null, "duplicates");
        check(Arrays.equals(s.colours("nord"), Palette.preset("nord")), "built in colours");
        s.remove("custom_theme_1");
        check(s.names().isEmpty() && s.nextName().equals("custom_theme_1"), "remove");
        check(new Saved("broken\nx\t#fff").names().isEmpty(), "bad lines skipped");
        check(Palette.title("[x] clock").equals("[x] Clock"), "checkbox");
        check(Palette.title("( ) turbo c").equals("( ) Turbo c"), "radio");
        check(Palette.title("[ close ]").equals("[ Close ]"), "button");
        check(Palette.title("< back").equals("< Back"), "back");
        check(Palette.title("2. weather").equals("2. Weather"), "numbered");
        check(Palette.title("[^] move up").equals("[^] Move up"), "command");
        System.out.println("SavedTest ok");
    }
}
