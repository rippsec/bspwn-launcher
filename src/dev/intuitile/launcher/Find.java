package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Searching the settings: every typed word must occur in a setting's words. */
final class Find {
    private Find() {}

    /** Indexes of the entries that match, in their own order. An empty search matches all. */
    static List<Integer> matches(List<String> entries, String typed) {
        String[] wanted = typed.toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            String words = entries.get(i).toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String w : wanted) all &= words.contains(w);
            if (all) found.add(i);
        }
        return found;
    }
}
