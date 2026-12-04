package dev.intuitile.launcher;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** How apps with notifications are counted and marked. Free of Android classes. */
final class Marks {
    static final String[] STYLES = {"star", "count", "bang", "bang count", "off"};

    private Marks() {}

    /** One posted notification: whose it is, and whether it only heads a group. */
    static final class Note {
        final String app;
        final boolean summary;
        Note(String app, boolean summary) {
            this.app = app;
            this.summary = summary;
        }
    }

    /** Notifications per app. A group heading counts only when it stands alone. */
    static Map<String, Integer> tally(List<Note> notes) {
        Map<String, Integer> counts = new HashMap<>();
        for (Note n : notes) {
            if (!n.summary) counts.put(n.app, counts.containsKey(n.app) ? counts.get(n.app) + 1 : 1);
        }
        for (Note n : notes) {
            if (n.summary && !counts.containsKey(n.app)) counts.put(n.app, 1);
        }
        return counts;
    }

    static String before(String style, int count) {
        return count > 0 && style.startsWith("bang") ? "[!] " : "";
    }

    static String after(String style, int count) {
        if (count <= 0) return "";
        if (style.equals("star")) return " *";
        if (style.equals("count") || style.equals("bang count")) {
            return " [" + (count > 99 ? "99+" : count) + "]";
        }
        return "";
    }
}
