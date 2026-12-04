package dev.intuitile.launcher;

import java.util.Arrays;

public class PagesTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        check(Pages.nextName(Arrays.asList()).equals("sketch_1"), "first");
        check(Pages.nextName(Arrays.asList("sketch_1", "net")).equals("sketch_2"), "next");
        check(Pages.refusal("red de oficina v1.2") == null, "ordinary name");
        check(Pages.refusal("../x") != null && Pages.refusal("a/b") != null, "paths");
        check(Pages.refusal("") != null && Pages.refusal(".hidden") != null, "empty and hidden");
        System.out.println("PagesTest ok");
    }
}
