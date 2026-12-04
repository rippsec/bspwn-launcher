package dev.intuitile.launcher;

import java.text.Collator;
import java.util.Comparator;

/** The orders offered for the app list. Ties always fall back to the name. */
enum Sort {
    NAME_AZ("a-z", "Name A-Z"),
    NAME_ZA("z-a", "Name Z-A"),
    DATE("new", "Newest installed"),
    USAGE("used", "Most used");

    /** What a comparison needs to know about an app. */
    interface Item {
        String label();
        long installed();
        int launches();
    }

    final String tag, title;

    Sort(String tag, String title) {
        this.tag = tag;
        this.title = title;
    }

    Comparator<Item> order() {
        Collator collator = Collator.getInstance();
        Comparator<Item> name = (a, b) -> collator.compare(a.label(), b.label());
        switch (this) {
            case NAME_ZA: return (a, b) -> name.compare(b, a);
            case DATE: return (a, b) -> {
                int c = Long.compare(b.installed(), a.installed());
                return c != 0 ? c : name.compare(a, b);
            };
            case USAGE: return (a, b) -> {
                int c = Integer.compare(b.launches(), a.launches());
                return c != 0 ? c : name.compare(a, b);
            };
            default: return name;
        }
    }
}
