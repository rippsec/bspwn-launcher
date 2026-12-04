package dev.intuitile.launcher;

import java.util.Arrays;

public class NamesTest {
    static void check(Object got, Object want) {
        if (!got.equals(want)) throw new AssertionError(got + " != " + want);
    }

    public static void main(String[] args) {
        check(Names.maker("com.azure.tool"), "microsoft");
        check(Names.maker("com.google.android.apps.tool2"), "google");
        check(Names.maker("org.acme.gallery"), "acme");
        check(Names.maker("de.example.notes"), "example");
        check(Names.maker("com.gallery"), "gallery");
        check(Names.distinct(Arrays.asList(
                new Names.Entry("Gallery", "com.google.android.apps.gallery"),
                new Names.Entry("gallery", "org.acme.gallery"),
                new Names.Entry("Maps", "com.google.maps"),
                new Names.Entry("Tool", "com.acme.one"),
                new Names.Entry("Tool", "com.acme.two"))),
                Arrays.asList("Gallery (google)", "gallery (acme)", "Maps",
                        "Tool (com.acme.one)", "Tool (com.acme.two)"));
        System.out.println("NamesTest ok");
    }
}
