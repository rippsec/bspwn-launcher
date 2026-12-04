package dev.intuitile.launcher;

import java.util.Arrays;
import java.util.List;

public class FindTest {
    static void check(String typed, Object... want) {
        List<String> entries = Arrays.asList("Theme colours look", "Wallpaper picture shade", "App icons apps");
        List<Integer> got = Find.matches(entries, typed);
        if (!got.equals(Arrays.asList(want))) throw new AssertionError(typed + " -> " + got);
    }

    public static void main(String[] args) {
        check("", 0, 1, 2);
        check("  SHADE ", 1);
        check("app", 2);
        check("pa", 1);
        check("look col", 0);
        check("nothing");
        System.out.println("FindTest ok");
    }
}
