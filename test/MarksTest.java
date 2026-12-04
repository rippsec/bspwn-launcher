package dev.intuitile.launcher;

import java.util.Arrays;
import java.util.Map;

public class MarksTest {
    static void check(Object got, Object want) {
        if (!got.equals(want)) throw new AssertionError(got + " != " + want);
    }

    public static void main(String[] args) {
        Map<String, Integer> c = Marks.tally(Arrays.asList(
                new Marks.Note("a", true), new Marks.Note("a", false),
                new Marks.Note("a", false), new Marks.Note("b", true)));
        check(c.get("a"), 2);
        check(c.get("b"), 1);
        check(Marks.after("star", 3), " *");
        check(Marks.after("count", 20), " [20]");
        check(Marks.after("count", 500), " [99+]");
        check(Marks.before("bang", 1) + Marks.after("bang", 1), "[!] ");
        check(Marks.before("bang count", 2) + "x" + Marks.after("bang count", 2), "[!] x [2]");
        check(Marks.before("bang", 0) + Marks.after("star", 0) + Marks.after("off", 4), "");
        System.out.println("MarksTest ok");
    }
}
